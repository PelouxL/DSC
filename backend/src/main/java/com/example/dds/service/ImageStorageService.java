package com.example.dds.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImageStorageService {

    private static final Path DOSSIER_LOGEMENTS = Paths.get("uploads", "logements");
    private static final Set<String> EXTENSIONS_AUTORISEES = Set.of(".jpg", ".jpeg", ".png", ".webp", ".gif");

    public String enregistrerImageLogement(MultipartFile fichier) throws IOException {
        if (fichier == null || fichier.isEmpty()) {
            return null;
        }

        String contentType = fichier.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("Le fichier sélectionné doit être une image (JPG, PNG, WEBP, GIF).");
        }

        String nomOriginal = fichier.getOriginalFilename();
        String extension = ".jpg";
        if (nomOriginal != null && nomOriginal.contains(".")) {
            extension = nomOriginal.substring(nomOriginal.lastIndexOf(".")).toLowerCase();
        }
        if (!EXTENSIONS_AUTORISEES.contains(extension)) {
            throw new IllegalArgumentException("Format d'image non supporté. Utilisez JPG, PNG, WEBP ou GIF.");
        }

        Files.createDirectories(DOSSIER_LOGEMENTS);

        String nomUnique = UUID.randomUUID() + extension;
        Path destination = DOSSIER_LOGEMENTS.resolve(nomUnique);

        try (InputStream inputStream = fichier.getInputStream()) {
            Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
        }

        return "/uploads/logements/" + nomUnique;
    }

    public void supprimerImageLogement(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith("/uploads/logements/")) {
            return;
        }
        try {
            String nomFichier = imageUrl.substring("/uploads/logements/".length());
            Path cible = DOSSIER_LOGEMENTS.resolve(nomFichier).normalize();
            if (cible.startsWith(DOSSIER_LOGEMENTS)) {
                Files.deleteIfExists(cible);
            }
        } catch (IOException ignored) {
        }
    }
}