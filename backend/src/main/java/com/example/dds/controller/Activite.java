package com.example.dds.controller;

import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import lombok.Data;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;

@Entity
@Data
public class Activite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Integer id;

    @ManyToOne
    @JoinColumn(name = "id_secteur")
    Secteur secteur;

    @ManyToOne
    @JoinColumn(name = "id_adresse")
    Adresse adresse;

    String nom;
    String description;
    String telephone;
    String horaires;

    // --- Type d'activité (un seul des quatre est rempli) ---
    @OneToOne
    @JoinColumn(name = "id", insertable = false, updatable = false)
    @NotFound(action = NotFoundAction.IGNORE)
    Sport sport;

    @OneToOne
    @JoinColumn(name = "id", insertable = false, updatable = false)
    @NotFound(action = NotFoundAction.IGNORE)
    Parc parc;

    @OneToOne
    @JoinColumn(name = "id", insertable = false, updatable = false)
    @NotFound(action = NotFoundAction.IGNORE)
    Magasin magasin;

    @OneToOne
    @JoinColumn(name = "id", insertable = false, updatable = false)
    @NotFound(action = NotFoundAction.IGNORE)
    Evenement evenement;

    public Activite() {}

    public Activite(Secteur secteur, Adresse adresse, String nom, String description,
                    String telephone, String horaires) {
        this.secteur = secteur;
        this.adresse = adresse;
        this.nom = nom;
        this.description = description;
        this.telephone = telephone;
        this.horaires = horaires;
    }
}