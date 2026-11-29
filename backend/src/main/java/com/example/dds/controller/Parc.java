package com.example.dds.controller;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

@Entity
@Data
public class Parc {

    @Id
    Integer id;

    // --- Équipements ---
    @Column(name = "parc_enfant")
    Boolean parcEnfant;

    @Column(name = "dispositif_sportif")
    Boolean dispositifSportif;

    @Column(name = "animaux_autorises")
    Boolean animauxAutorises;

    @Column(name = "point_d_eau")
    Boolean pointDEau;

    public Parc() {}

    public Parc(Integer id, Boolean parcEnfant, Boolean dispositifSportif,
                Boolean animauxAutorises, Boolean pointDEau) {
        this.id = id;
        this.parcEnfant = parcEnfant;
        this.dispositifSportif = dispositifSportif;
        this.animauxAutorises = animauxAutorises;
        this.pointDEau = pointDEau;
    }
}