package com.example.dds.service;

import java.io.InputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import java.io.ByteArrayOutputStream;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import java.io.ByteArrayOutputStream;
import org.jsoup.Jsoup;
import org.jsoup.helper.W3CDom;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.xml.sax.InputSource;

import com.example.dds.controller.Adherent;
import com.example.dds.controller.Adresse;
import com.example.dds.controller.Logement;
import com.example.dds.controller.Reservation;
import com.example.dds.controller.ReservationRepository;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

@Service
public class FactureService {

    private final ReservationRepository reservationRepo;

    public FactureService(ReservationRepository reservationRepo) {
        this.reservationRepo = reservationRepo;
    }

    // Générer le XML d'une réservation
    @Transactional(readOnly = true)
    public String genererXml(Long reservationId) {
        Reservation reservation = reservationRepo.findById(reservationId)
            .orElseThrow(() -> new IllegalArgumentException("Réservation introuvable : " + reservationId));

        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.newDocument();

            // Racine
            Element facture = document.createElement("facture");
            facture.setAttribute("id", "facture-" + reservation.getId());
            document.appendChild(facture);

            // Date d'émission
            ajouterDate(document, facture, "dateEmission", LocalDate.now());

            // Personnes
            Element personnes = ajouterElement(document, facture, "personnes");
            Logement logement = reservation.getLogement();
            ajouterPersonne(document, personnes, "proprietaire", logement.getProprietaire());
            ajouterPersonne(document, personnes, "locataire", reservation.getLocataire());

            // Location
            Element location = ajouterElement(document, facture, "location");
            location.setAttribute("id", "location-" + reservation.getId());

            // Dates
            Element dates = ajouterElement(document, location, "dates");
            ajouterDate(document, dates, "dateDebut", reservation.getDateDebut());
            ajouterDate(document, dates, "dateFin", reservation.getDateFin());

            // Logement
            Element logementXml = ajouterElement(document, location, "logement");
            logementXml.setAttribute("id", "logement-" + logement.getId());
            ajouterAdresse(document, logementXml, logement.getAdresse());

            // Chambres
            Element chambres = ajouterElement(document, logementXml, "chambres");
            ajouterTexte(document, chambres, "litsSimples", logement.getNbLitSimple());
            ajouterTexte(document, chambres, "litsDoubles", logement.getNbLitDouble());

            // Garage
            if (Boolean.TRUE.equals(logement.getGarage())) {
                ajouterElement(document, logementXml, "garage");
            }

            // Piscine
            if (Boolean.TRUE.equals(logement.getPiscine())) {
                Element piscine = ajouterElement(document, logementXml, "piscine");
                piscine.setAttribute("couverte", Boolean.TRUE.equals(logement.getPiscineCouverte()) ? "oui" : "non");
                piscine.setAttribute("type", logement.getPiscineType());
                piscine.setAttribute("nettoyage", logement.getPiscineNettoyage());
            }

            // Climatisation
            if (logement.getClimatisation() != null && !logement.getClimatisation().isBlank()) {
                Element climatisation = ajouterElement(document, logementXml, "climatisation");
                climatisation.setAttribute("type", logement.getClimatisation());
            }

            // Chauffage
            if (logement.getChauffage() != null && !logement.getChauffage().isBlank()) {
                Element chauffage = ajouterElement(document, logementXml, "chauffage");
                String typeChauffage = logement.getChauffage().trim().toLowerCase().replace(" ", "-");
                chauffage.setAttribute("type", typeChauffage);
            }

            // Nombre de voyageurs
            ajouterTexte(document, location, "nombreVoyageurs", reservation.getNombreVoyageurs());

            // Prix par nuit
            Element prix = ajouterTexte(document, location, "montantParNuit", reservation.getMontantParNuit());
            prix.setAttribute("devise", "EUR");

            // Nombre de nuits
            long nombreNuits = ChronoUnit.DAYS.between(reservation.getDateDebut(), reservation.getDateFin());
            ajouterTexte(document, location, "nombreNuits", nombreNuits);

            // Montant total
            long montantTotal = nombreNuits * reservation.getMontantParNuit();
            Element total = ajouterTexte(document, location, "montantTotal", montantTotal);
            total.setAttribute("devise", "EUR");

            // Transformer le document DOM en chaîne XML
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty(OutputKeys.DOCTYPE_SYSTEM, "facture.dtd");

            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(document), new StreamResult(writer));
            String xml = writer.toString();

            // Vérifier que le XML respecte la DTD
            validerXml(xml);

            return xml;

        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération de la facture XML.", e);
        }
    }

    // Transformer un XML en HTML avec la feuille XSLT
    public String genererHtml(String xml) {
        try {
            // Lire et valider le XML
            Document document = lireDocumentValide(xml);

            // Charger la feuille XSLT
            ClassPathResource xsltResource = new ClassPathResource("xslt/feuilleDeStyle.xsl");
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer;

            try (InputStream xsltStream = xsltResource.getInputStream()) {
                transformer = transformerFactory.newTransformer(new StreamSource(xsltStream));
            }

            // Transformation XML -> HTML
            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(document), new StreamResult(writer));

            return writer.toString();

        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la transformation de la facture en HTML.", e);
        }
    }

    // Valider le XML avec la DTD
    private void validerXml(String xml) throws Exception {
        lireDocumentValide(xml);
    }

    private Document lireDocumentValide(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setValidating(true);

        DocumentBuilder builder = factory.newDocumentBuilder();

        // Charger la DTD depuis les ressources du projet
        builder.setEntityResolver((publicId, systemId) -> {
            if (systemId != null && systemId.endsWith("facture.dtd")) {
                InputStream dtdStream = new ClassPathResource("static/facture.dtd").getInputStream();
                InputSource source = new InputSource(dtdStream);
                source.setSystemId(systemId);
                return source;
            }
            throw new org.xml.sax.SAXException("Ressource XML externe non autorisée : " + systemId);
        });

        builder.setErrorHandler(new org.xml.sax.helpers.DefaultHandler() {
            @Override
            public void error(org.xml.sax.SAXParseException e) throws org.xml.sax.SAXException {
                throw e;
            }

            @Override
            public void fatalError(org.xml.sax.SAXParseException e) throws org.xml.sax.SAXException {
                throw e;
            }
        });

        InputSource input = new InputSource(new StringReader(xml));

        return builder.parse(input);
    }

    // Ajouter une personne (propriétaire ou locataire)
    private void ajouterPersonne(Document document, Element parent, String nomElement, Adherent adherent) {
        Element personne = ajouterElement(document, parent, nomElement);
        ajouterTexte(document, personne, "prenom", adherent.getPrenom());
        ajouterTexte(document, personne, "nom", adherent.getNom());
        ajouterAdresse(document, personne, adherent.getAdresse());
        ajouterTexte(document, personne, "telephone", adherent.getTelephone());
    }

    // Ajouter une adresse
    private void ajouterAdresse(Document document, Element parent, Adresse adresse) {
        Element adresseXml = ajouterElement(document, parent, "adresse");
        ajouterTexte(document, adresseXml, "numero", adresse.getNumero());
        ajouterTexte(document, adresseXml, "voie", adresse.getVoie());
        ajouterTexte(document, adresseXml, "codePostal", adresse.getCodePostal());
        ajouterTexte(document, adresseXml, "ville", adresse.getVille());
    }

    // Ajouter une date au format jour/mois/année
    private void ajouterDate(Document document, Element parent, String nomElement, LocalDate date) {
        Element dateXml = ajouterElement(document, parent, nomElement);
        ajouterTexte(document, dateXml, "jour", date.getDayOfMonth());
        ajouterTexte(document, dateXml, "mois", date.getMonthValue());
        ajouterTexte(document, dateXml, "annee", date.getYear());
    }

    // Ajouter un élément XML
    private Element ajouterElement(Document document, Element parent, String nom) {
        Element element = document.createElement(nom);
        parent.appendChild(element);
        return element;
    }

    // Ajouter un élément XML contenant du texte
    private Element ajouterTexte(Document document, Element parent, String nom, Object valeur) {
        Element element = ajouterElement(document, parent, nom);
        element.setTextContent(valeur == null ? "" : valeur.toString());
        return element;
    }

    // Convertir le HTML de la facture en PDF
    public byte[] genererPdf(String html) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(html);
            org.w3c.dom.Document w3cDoc = new W3CDom().fromJsoup(jsoupDoc);

            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withW3cDocument(w3cDoc, null);
            builder.toStream(outputStream);
            builder.run();
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération de la facture PDF.", e);
        }
    }

}