package com.example.dds.controller;

import java.time.LocalDate;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "locataire_id", nullable = false)
    private Adherent locataire;

    @ManyToOne
    @JoinColumn(name = "logement_id", nullable = false)
    private Logement logement;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @Column(name = "nombre_voyageurs", nullable = false)
    private Integer nombreVoyageurs;

    @Column(name = "montant_par_nuit", nullable = false)
    private Integer montantParNuit;

    public Reservation() {}
}