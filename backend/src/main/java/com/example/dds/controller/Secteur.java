package com.example.dds.controller;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Secteur {

    @Id
    Integer id;

    String nom;

    public Secteur() {}

    public Secteur(String nom) {
        this.nom = nom;
    }
}