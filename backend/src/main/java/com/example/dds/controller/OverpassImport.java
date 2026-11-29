package com.example.dds.controller;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * V2 — Au démarrage de l'application, récupère les activités de Boulogne-sur-Mer
 * via l'API Overpass (OpenStreetMap) et les insère en base.
 */
@Component
public class OverpassImport implements CommandLineRunner {

    private static final int SECTEUR_ID = 4;

    private static final String QUERY = """
        [out:json][timeout:30];
        area["name"="Boulogne-sur-Mer"]["boundary"="administrative"]["admin_level"="8"]->.ville;
        (
          nwr["leisure"~"^(park|garden)$"]["name"](area.ville);
          nwr["sport"]["name"](area.ville);
          nwr["leisure"~"^(sports_centre|pitch|marina|swimming_pool)$"]["name"](area.ville);
          nwr["shop"]["name"](area.ville);
        );
        out center tags;
        """;

    private static final Map<String, String> TYPES_FR = Map.ofEntries(
        Map.entry("bakery", "Boulangerie"), Map.entry("pastry", "Pâtisserie"),
        Map.entry("butcher", "Boucherie"), Map.entry("cheese", "Fromagerie"),
        Map.entry("seafood", "Poissonnerie"), Map.entry("greengrocer", "Primeur"),
        Map.entry("convenience", "Supérette"), Map.entry("supermarket", "Supermarché"),
        Map.entry("deli", "Épicerie fine"), Map.entry("grocery", "Épicerie"),
        Map.entry("confectionery", "Confiserie"), Map.entry("chocolate", "Chocolaterie"),
        Map.entry("alcohol", "Cave"), Map.entry("wine", "Cave"),
        Map.entry("clothes", "Vêtements"), Map.entry("shoes", "Chaussures"),
        Map.entry("jewelry", "Bijouterie"), Map.entry("hairdresser", "Coiffeur"),
        Map.entry("beauty", "Institut de beauté"), Map.entry("cosmetics", "Parfumerie"),
        Map.entry("optician", "Opticien"), Map.entry("hearing_aids", "Audioprothésiste"),
        Map.entry("florist", "Fleuriste"), Map.entry("books", "Librairie"),
        Map.entry("newsagent", "Presse"), Map.entry("tobacco", "Tabac"),
        Map.entry("gift", "Cadeaux"), Map.entry("toys", "Jouets"),
        Map.entry("mobile_phone", "Téléphonie"), Map.entry("computer", "Informatique"),
        Map.entry("furniture", "Meubles"), Map.entry("interior_decoration", "Décoration"),
        Map.entry("laundry", "Laverie"), Map.entry("pet", "Animalerie"),
        Map.entry("sports", "Sport"), Map.entry("bicycle", "Vélos"),
        Map.entry("car_repair", "Garage"), Map.entry("tattoo", "Tatouage"),
        Map.entry("variety_store", "Bazar"), Map.entry("wholesale", "Grossiste"));

    @Autowired
    JdbcTemplate jdbc;

    @Override
    public void run(String... args) {
        System.out.println("[Overpass] Démarrage de l'import");
        Integer dejaImporte = jdbc.queryForObject(
                "SELECT COUNT(*) FROM activite WHERE id_secteur = ?", Integer.class, SECTEUR_ID);
        if (dejaImporte != null && dejaImporte > 0) {
            System.out.println("[Overpass] Déjà importé (" + dejaImporte
                    + " activités dans le secteur " + SECTEUR_ID + "), rien à faire");
            return;
        }
        try {
            System.out.println("[Overpass] Appel de l'API…");
            JsonNode elements = appelerOverpass().path("elements");
            System.out.println("[Overpass] " + elements.size() + " éléments reçus");
            int n = inserer(elements);
            System.out.println("[Overpass] " + n + " activités importées");
        } catch (Exception e) {
            // L'application démarre quand même si l'API ne répond pas
            System.err.println("[Overpass] Import impossible : " + e.getMessage());
        }
    }

    private JsonNode appelerOverpass() throws Exception {
        HttpRequest requete = HttpRequest.newBuilder()
                .uri(URI.create("https://overpass-api.de/api/interpreter"))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "data=" + URLEncoder.encode(QUERY, StandardCharsets.UTF_8)))
                .build();
        HttpResponse<String> reponse = HttpClient.newHttpClient()
                .send(requete, HttpResponse.BodyHandlers.ofString());
        if (reponse.statusCode() != 200) {
            throw new IllegalStateException("Overpass a répondu " + reponse.statusCode());
        }
        return new ObjectMapper().readTree(reponse.body());
    }

    private int inserer(JsonNode elements) {
        jdbc.update("INSERT IGNORE INTO secteur (id, nom) VALUES (?, ?)", SECTEUR_ID, "Boulogne-sur-Mer");

        int idAdresse = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) FROM adresse", Integer.class);
        int idActivite = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) FROM activite", Integer.class);
        Set<String> telephonesVus = new HashSet<>(jdbc.queryForList(
                "SELECT telephone FROM activite WHERE telephone IS NOT NULL", String.class));
        List<double[]> positions = new ArrayList<>();
        List<String> noms = new ArrayList<>();
        int compteur = 0;

        for (JsonNode el : elements) {
            JsonNode t = el.path("tags");
            String nom = texte(t, "name");
            String shop = texte(t, "shop");
            if (shop != null) shop = shop.split(";")[0];
            String leisure = texte(t, "leisure");

            // Classement (un magasin de sport a aussi un tag "sport" : on teste shop d'abord)
            String categorie;
            if ("vacant".equals(shop)) continue;                 // commerce fermé
            else if (shop != null) categorie = "magasin";
            else if ("park".equals(leisure) || "garden".equals(leisure)) categorie = "parc";
            else if ("bar".equals(texte(t, "amenity"))) continue; // bar avec billard
            else categorie = "sport";

            // Doublons : même nom à moins de 50 m
            JsonNode c = el.has("center") ? el.get("center") : el;
            double[] pos = { c.path("lat").asDouble(), c.path("lon").asDouble() };
            if (estDoublon(nom, pos, noms, positions)) continue;
            noms.add(normaliser(nom));
            positions.add(pos);

            // Adresse (numero NOT NULL : 0 si absent, "24bis" -> 24)
            String num = premier(t, "addr:housenumber", "contact:housenumber");
            String voie = premier(t, "addr:street", "contact:street");
            String cp = premier(t, "addr:postcode", "contact:postcode");
            String ville = premier(t, "addr:city", "contact:city");
            String full = texte(t, "addr:full");
            if (full != null && voie == null) {
                Matcher m = Pattern.compile("\\s*(\\d+\\S*)?\\s*([^,]+),\\s*(\\d{5})\\s+(.+)").matcher(full);
                if (m.matches()) { num = m.group(1); voie = m.group(2).trim(); cp = m.group(3); ville = m.group(4).trim(); }
            }
            Matcher chiffres = Pattern.compile("^\\s*(\\d+)").matcher(num == null ? "" : num);
            int numero = chiffres.find() ? Integer.parseInt(chiffres.group(1)) : 0;

            idAdresse++;
            jdbc.update("INSERT INTO adresse (id, numero, voie, code_postal, ville) VALUES (?, ?, ?, ?, ?)",
                    idAdresse, numero,
                    voie == null ? "" : couper(voie, 255),
                    cp == null ? "62200" : couper(cp, 10),
                    ville == null ? "Boulogne-sur-Mer" : couper(ville, 255));

            // Téléphone UNIQUE : gardé seulement la première fois
            String tel = premier(t, "phone", "contact:phone");
            if (tel != null) tel = tel.split(";")[0].trim();
            if (tel == null || tel.length() > 20 || !telephonesVus.add(tel)) tel = null;

            idActivite++;
            jdbc.update("INSERT INTO activite (id, id_secteur, id_adresse, nom, description, telephone, horaires) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                    idActivite, SECTEUR_ID, idAdresse, couper(nom, 255),
                    couper(texte(t, "description"), 255), tel,
                    couper(horairesEnFrancais(texte(t, "opening_hours")), 255));

            switch (categorie) {
                case "magasin" -> jdbc.update("INSERT INTO magasin (id, type) VALUES (?, ?)", idActivite,
                        TYPES_FR.getOrDefault(shop, shop.replace('_', ' ')));
                case "parc" -> jdbc.update("INSERT INTO parc (id, animaux_autorises) VALUES (?, ?)",
                        idActivite, "yes".equals(texte(t, "dog")));
                default -> jdbc.update("INSERT INTO sport (id) VALUES (?)", idActivite);
            }
            compteur++;
        }
        return compteur;
    }

    // ---------- Horaires ----------

    private static final Map<String, String> MOTS_HORAIRES = Map.ofEntries(
        Map.entry("Mo", "Lun"), Map.entry("Tu", "Mar"), Map.entry("We", "Mer"),
        Map.entry("Th", "Jeu"), Map.entry("Fr", "Ven"), Map.entry("Sa", "Sam"),
        Map.entry("Su", "Dim"), Map.entry("PH", "jours fériés"),
        Map.entry("off", "fermé"), Map.entry("closed", "fermé"),
        Map.entry("Jan", "janv."), Map.entry("Feb", "févr."), Map.entry("Mar", "mars"),
        Map.entry("Apr", "avr."), Map.entry("May", "mai"), Map.entry("Jun", "juin"),
        Map.entry("Jul", "juil."), Map.entry("Aug", "août"), Map.entry("Sep", "sept."),
        Map.entry("Oct", "oct."), Map.entry("Nov", "nov."), Map.entry("Dec", "déc."));

    private static final Pattern MOT_HORAIRE = Pattern.compile(
        "\\b(Mo|Tu|We|Th|Fr|Sa|Su|PH|off|closed|Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\\b");

    /** Traduit le format OSM opening_hours en français lisible. */
    static String horairesEnFrancais(String osm) {
        if (osm == null) return null;
        String s = osm.trim();
        if (s.equals("24/7")) return "24h/24, 7j/7";

        s = s.replaceAll("\\bMo-Su\\b", "Tous les jours");
        // Une seule passe : "Mar" (mars) n'est jamais retraduit
        Matcher m = MOT_HORAIRE.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement(MOTS_HORAIRES.get(m.group(1))));
        }
        m.appendTail(sb);
        s = sb.toString();

        s = s.replaceAll("\\s*;\\s*", " ; ")     // séparateur de blocs
             .replaceAll("\\s*,\\s*", ", ")      // listes de jours ou de plages
             .replaceAll("\\s+", " ")
             .trim();
        // Horaires sans jour ("06:00-20:00") = tous les jours
        if (Character.isDigit(s.charAt(0)) && s.matches("^\\d{1,2}:\\d{2}.*")) {
            s = "Tous les jours " + s;
        }
        return s;
    }

    // ---------- Utilitaires ----------

    private static String texte(JsonNode t, String cle) {
        String v = t.path(cle).asText(null);
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    private static String premier(JsonNode t, String cle1, String cle2) {
        String v = texte(t, cle1);
        return v != null ? v : texte(t, cle2);
    }

    private static String couper(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String normaliser(String s) {
        return Normalizer.normalize(s.toLowerCase(), Normalizer.Form.NFD).replaceAll("[^\\p{Alnum}]", "");
    }

    private static boolean estDoublon(String nom, double[] pos, List<String> noms, List<double[]> positions) {
        String n = normaliser(nom);
        for (int i = 0; i < noms.size(); i++) {
            if (!noms.get(i).equals(n)) continue;
            double dLat = (pos[0] - positions.get(i)[0]) * 111_000;
            double dLon = (pos[1] - positions.get(i)[1]) * 111_000 * Math.cos(Math.toRadians(pos[0]));
            if (Math.hypot(dLat, dLon) < 50) return true;
        }
        return false;
    }
}