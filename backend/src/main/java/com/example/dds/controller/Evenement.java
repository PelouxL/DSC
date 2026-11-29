package com.example.dds.controller;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

@Entity
@Data
public class Evenement {

    @Id
    Integer id;

    String type;

    // --- Dates ---
    @Column(name = "date_debut")
    LocalDate dateDebut;

    @Column(name = "date_fin")
    LocalDate dateFin;

    Integer prix;

    public Evenement() {}

    public Evenement(Integer id, String type, LocalDate dateDebut, LocalDate dateFin, Integer prix) {
        this.id = id;
        this.type = type;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.prix = prix;
    }
}