package com.example.dds.controller;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Graphe de connaissance JSON-LD de l'environnement des secteurs
 * (loisirs, sports, parcs, commerces, événements, logements).
 *
 *   GET /api/graphe.jsonld              -> tout le graphe
 *   GET /api/graphe.jsonld?secteur=3    -> un seul secteur
 *
 * Vocabulaire : schema.org quand une propriété existe, sinon notre ontologie "dds:".
 * Chaque ressource ET chaque propriété/classe porte un rdfs:label (fr + en) :
 * c'est ce que QAnswer utilise pour relier les mots de la question aux URI.
 */
@RestController
public class GrapheConnaissanceController {

    /** Racine des URI : à remplacer par l'URL réelle du site. */
    private static final String BASE = "https://dds.example.org/";
    private static final String ONTO = BASE + "ontologie#";

    @Autowired private ActiviteRepository activiteRepo;
    @Autowired private LogementRepository logementRepo;
    @Autowired private SecteurRepository secteurRepo;

    @GetMapping(value = "/api/graphe.jsonld", produces = "application/ld+json")
    public ResponseEntity<Map<String, Object>> graphe(@RequestParam(required = false) String secteur) {

        List<Object> graph = new ArrayList<>();
        // Nœuds partagés (catégories, équipements, villes) : créés une seule fois
        Map<String, Map<String, Object>> partages = new LinkedHashMap<>();
        // Pour relier chaque logement aux activités de son secteur
        Map<String, List<Map<String, Object>>> activitesParSecteur = new HashMap<>();

        // ---------- 1. Secteurs ----------
        for (Secteur s : secteurRepo.findAll()) {
            String id = String.valueOf(s.getId());
            if (secteur != null && !secteur.equals(id)) continue;
            graph.add(noeud(BASE + "secteur/" + id, "Place", s.getNom()));   // adapter si le champ ne s'appelle pas "nom"
        }

        // ---------- 2. Activités (sport, parc, commerce, événement) ----------
        for (Activite a : activiteRepo.findAll()) {
            String secId = a.getSecteur() != null ? String.valueOf(a.getSecteur().getId()) : null;
            if (secteur != null && !secteur.equals(secId)) continue;

            Map<String, Object> n = noeud(BASE + "activite/" + a.getId(), typeActivite(a), a.getNom());
            put(n, "description", a.getDescription());
            put(n, "telephone", a.getTelephone());
            put(n, "openingHours", a.getHoraires());
            ajouterAdresseEtSecteur(n, a.getAdresse(), secId, partages);

            if (a.getMagasin() != null) {
                put(n, "dds:categorie", noeudPartage(partages, "categorie", a.getMagasin().getType(), null));
            } else if (a.getEvenement() != null) {
                Evenement e = a.getEvenement();
                put(n, "dds:categorie", noeudPartage(partages, "categorie", e.getType(), null));
                put(n, "startDate", date(e.getDateDebut()));
                put(n, "endDate", date(e.getDateFin()));
                put(n, "dds:prix", e.getPrix());
            } else if (a.getParc() != null) {
                Parc p = a.getParc();
                // Si les champs de Parc sont des boolean primitifs, remplacer getXxx() par isXxx()
                List<Object> eq = new ArrayList<>();
                if (Boolean.TRUE.equals(p.getParcEnfant()))
                    eq.add(noeudPartage(partages, "equipement", "aire de jeux pour enfants", "children's playground"));
                if (Boolean.TRUE.equals(p.getDispositifSportif()))
                    eq.add(noeudPartage(partages, "equipement", "équipement sportif", "fitness equipment"));
                if (Boolean.TRUE.equals(p.getPointDEau()))
                    eq.add(noeudPartage(partages, "equipement", "point d'eau", "water point"));
                if (!eq.isEmpty()) n.put("dds:equipement", eq);
                put(n, "petsAllowed", p.getAnimauxAutorises());
            }

            graph.add(n);
            if (secId != null) {
                activitesParSecteur.computeIfAbsent(secId, k -> new ArrayList<>()).add(ref((String) n.get("@id")));
            }
        }

        // ---------- 3. Logements ----------
        for (Logement l : logementRepo.findAll()) {
            String secId = l.getSecteurId() != null ? String.valueOf(l.getSecteurId()) : null;
            if (secteur != null && !secteur.equals(secId)) continue;

            String nom = l.getNom() != null ? l.getNom() : "Logement " + l.getId();
            Map<String, Object> n = noeud(BASE + "logement/" + l.getId(), "Accommodation", nom);
            put(n, "description", l.getDescription());
            put(n, "dds:categorie", noeudPartage(partages, "categorie", l.getType(), null));
            put(n, "dds:prixParNuit", l.getMontantParNuit());

            int simples = l.getNbLitSimple() != null ? l.getNbLitSimple() : 0;
            int doubles = l.getNbLitDouble() != null ? l.getNbLitDouble() : 0;
            n.put("dds:capacite", simples + 2 * doubles);
            n.put("dds:nbLitsSimples", simples);
            n.put("dds:nbLitsDoubles", doubles);
            put(n, "dds:surfaceHabitable", l.getSurfaceHabitable());
            put(n, "dds:distanceRoute", l.getDistanceRoute());
            put(n, "petsAllowed", l.getAnimauxAutorises());

            // Les booléens deviennent des liens vers des ressources nommées :
            // "Quels logements ont une piscine ?" -> ?x dds:equipement <.../equipement/piscine>
            List<Object> eq = new ArrayList<>();
            if (Boolean.TRUE.equals(l.getPiscine())) {
                eq.add(noeudPartage(partages, "equipement", "piscine", "swimming pool"));
                if (Boolean.TRUE.equals(l.getPiscineCouverte()))
                    eq.add(noeudPartage(partages, "equipement", "piscine couverte", "indoor pool"));
            }
            if (Boolean.TRUE.equals(l.getGarage()))  eq.add(noeudPartage(partages, "equipement", "garage", "garage"));
            if (Boolean.TRUE.equals(l.getWifi()))    eq.add(noeudPartage(partages, "equipement", "wifi", "wifi"));
            if (Boolean.TRUE.equals(l.getTelevision())) eq.add(noeudPartage(partages, "equipement", "télévision", "television"));
            if (Boolean.TRUE.equals(l.getBalcon()))  eq.add(noeudPartage(partages, "equipement", "balcon", "balcony"));
            if (Boolean.TRUE.equals(l.getAmenagementPersonneAMobiliteReduite()))
                eq.add(noeudPartage(partages, "equipement", "accès personne à mobilité réduite", "wheelchair access"));
            if (l.getClimatisation() != null)
                eq.add(noeudPartage(partages, "equipement", "climatisation " + l.getClimatisation(), "air conditioning"));
            if (l.getChauffage() != null)
                eq.add(noeudPartage(partages, "equipement", "chauffage " + l.getChauffage(), "heating"));
            if (!eq.isEmpty()) n.put("dds:equipement", eq);

            ajouterAdresseEtSecteur(n, l.getAdresse(), secId, partages);

            // Lien direct logement -> activités du même secteur
            List<Map<String, Object>> proches = activitesParSecteur.get(secId);
            if (proches != null && !proches.isEmpty()) n.put("dds:aProximite", proches);

            // Volontairement absent : le propriétaire (données personnelles / RGPD)
            graph.add(n);
        }

        graph.addAll(partages.values());
        graph.addAll(vocabulaire());

        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("@context", contexte());
        doc.put("@graph", graph);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"graphe-secteurs.jsonld\"")
                .body(doc);
    }

    // =====================================================================
    //  Contexte et vocabulaire
    // =====================================================================

    private Map<String, Object> contexte() {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("@vocab", "https://schema.org/");
        c.put("schema", "https://schema.org/");
        c.put("rdf", "http://www.w3.org/1999/02/22-rdf-syntax-ns#");
        c.put("rdfs", "http://www.w3.org/2000/01/rdf-schema#");
        c.put("xsd", "http://www.w3.org/2001/XMLSchema#");
        c.put("dds", ONTO);
        return c;
    }

    /** Labels des classes et propriétés : sans eux, QAnswer ne comprend pas "parc", "prix", "près de"… */
    private List<Object> vocabulaire() {
        List<Object> v = new ArrayList<>();
        // Classes
        v.add(terme("schema:Place", "rdfs:Class", "sector", "secteur", "quartier", "zone"));
        v.add(terme("schema:SportsActivityLocation", "rdfs:Class", "sports facility", "activité sportive", "lieu de sport", "sport"));
        v.add(terme("schema:Park", "rdfs:Class", "park", "parc", "jardin", "espace vert"));
        v.add(terme("schema:Store", "rdfs:Class", "shop", "commerce", "magasin", "boutique"));
        v.add(terme("schema:Event", "rdfs:Class", "event", "événement", "manifestation", "sortie"));
        v.add(terme("schema:Accommodation", "rdfs:Class", "accommodation", "logement", "location", "hébergement"));
        v.add(terme("schema:PostalAddress", "rdfs:Class", "address", "adresse"));
        // Propriétés schema.org
        v.add(terme("schema:name", "rdf:Property", "name", "nom"));
        v.add(terme("schema:description", "rdf:Property", "description", "description"));
        v.add(terme("schema:telephone", "rdf:Property", "phone", "téléphone", "numéro de téléphone"));
        v.add(terme("schema:openingHours", "rdf:Property", "opening hours", "horaires", "heures d'ouverture"));
        v.add(terme("schema:address", "rdf:Property", "address", "adresse"));
        v.add(terme("schema:containedInPlace", "rdf:Property", "located in", "situé dans", "dans le secteur", "se trouve dans"));
        v.add(terme("schema:startDate", "rdf:Property", "start date", "date de début", "commence le"));
        v.add(terme("schema:endDate", "rdf:Property", "end date", "date de fin", "se termine le"));
        v.add(terme("schema:petsAllowed", "rdf:Property", "pets allowed", "animaux autorisés", "accepte les animaux"));
        v.add(terme("schema:streetAddress", "rdf:Property", "street", "rue", "voie"));
        v.add(terme("schema:postalCode", "rdf:Property", "postal code", "code postal"));
        v.add(terme("schema:addressLocality", "rdf:Property", "city", "ville"));
        // Propriétés de notre ontologie
        v.add(terme("dds:categorie", "rdf:Property", "category", "catégorie", "type", "genre"));
        v.add(terme("dds:prix", "rdf:Property", "price", "prix", "tarif", "coût"));
        v.add(terme("dds:prixParNuit", "rdf:Property", "price per night", "prix par nuit", "tarif par nuit", "prix"));
        v.add(terme("dds:capacite", "rdf:Property", "capacity", "capacité", "nombre de voyageurs", "nombre de personnes"));
        v.add(terme("dds:nbLitsSimples", "rdf:Property", "single beds", "lits simples", "nombre de lits simples"));
        v.add(terme("dds:nbLitsDoubles", "rdf:Property", "double beds", "lits doubles", "nombre de lits doubles"));
        v.add(terme("dds:surfaceHabitable", "rdf:Property", "living area", "surface", "surface habitable", "superficie"));
        v.add(terme("dds:distanceRoute", "rdf:Property", "distance to road", "distance de la route"));
        v.add(terme("dds:equipement", "rdf:Property", "amenity", "équipement", "possède", "dispose de", "avec"));
        v.add(terme("dds:aProximite", "rdf:Property", "near", "à proximité de", "près de", "proche de", "autour de"));
        v.add(terme("dds:ville", "rdf:Property", "city", "ville", "commune", "situé à"));
        return v;
    }

    // =====================================================================
    //  Utilitaires
    // =====================================================================

    private String typeActivite(Activite a) {
        if (a.getSport() != null) return "SportsActivityLocation";
        if (a.getParc() != null) return "Park";
        if (a.getMagasin() != null) return "Store";
        if (a.getEvenement() != null) return "Event";
        return "Place";
    }

    /** Nœud de base : @id, @type, name et rdfs:label. */
    private Map<String, Object> noeud(String id, String type, String nom) {
        Map<String, Object> n = new LinkedHashMap<>();
        n.put("@id", id);
        n.put("@type", type);
        if (nom != null && !nom.isBlank()) {
            n.put("name", nom);
            n.put("rdfs:label", libelle(nom, "fr"));
        }
        return n;
    }

    private void ajouterAdresseEtSecteur(Map<String, Object> n, Adresse ad, String secId,
                                         Map<String, Map<String, Object>> partages) {
        if (secId != null) n.put("containedInPlace", ref(BASE + "secteur/" + secId));
        if (ad == null) return;

        String rue = ((ad.getNumero() != null && ad.getNumero() > 0) ? ad.getNumero() + " " : "")
                + (ad.getVoie() != null ? ad.getVoie() : "");
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("@id", BASE + "adresse/" + ad.getId());
        a.put("@type", "PostalAddress");
        put(a, "streetAddress", rue.isBlank() ? null : rue.trim());
        put(a, "postalCode", ad.getCodePostal());
        put(a, "addressLocality", ad.getVille());
        a.put("rdfs:label", libelle(rue.trim() + ", " + ad.getCodePostal() + " " + ad.getVille(), "fr"));
        n.put("address", a);

        // Ville en tant que ressource : "Quels parcs à Antibes ?" en un seul saut
        put(n, "dds:ville", noeudPartage(partages, "ville", ad.getVille(), null));
    }

    /** Crée (une seule fois) un nœud nommé partagé, et renvoie une référence vers lui. */
    private Map<String, Object> noeudPartage(Map<String, Map<String, Object>> partages,
                                             String espace, String labelFr, String labelEn) {
        if (labelFr == null || labelFr.isBlank()) return null;
        String id = BASE + espace + "/" + slug(labelFr);
        partages.computeIfAbsent(id, k -> {
            Map<String, Object> n = new LinkedHashMap<>();
            n.put("@id", k);
            n.put("@type", "DefinedTerm");
            List<Object> labels = new ArrayList<>(libelle(labelFr, "fr"));
            if (labelEn != null) labels.addAll(libelle(labelEn, "en"));
            n.put("rdfs:label", labels);
            n.put("name", labelFr);
            return n;
        });
        return ref(id);
    }

    /** Déclaration d'une classe / propriété avec un label anglais et des labels français. */
    private Map<String, Object> terme(String id, String type, String en, String... fr) {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("@id", id);
        t.put("@type", type);
        List<Object> labels = new ArrayList<>(libelle(en, "en"));
        for (String f : fr) labels.addAll(libelle(f, "fr"));
        t.put("rdfs:label", labels);
        return t;
    }

    private List<Object> libelle(String texte, String langue) {
        Map<String, Object> l = new LinkedHashMap<>();
        l.put("@value", texte);
        l.put("@language", langue);
        return List.of(l);
    }

    private Map<String, Object> ref(String id) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("@id", id);
        return r;
    }

    private Map<String, Object> date(LocalDate d) {
        if (d == null) return null;
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("@value", d.toString());
        v.put("@type", "xsd:date");
        return v;
    }

    /** N'ajoute la clé que si la valeur est non nulle et non vide. */
    private void put(Map<String, Object> n, String cle, Object valeur) {
        if (valeur == null) return;
        if (valeur instanceof String s && s.isBlank()) return;
        n.put(cle, valeur);
    }

    private String slug(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}
