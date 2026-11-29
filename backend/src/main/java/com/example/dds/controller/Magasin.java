package com.example.dds.controller;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

@Entity
@Data
public class Magasin {

    @Id
    Integer id;

    String type;

    public Magasin() {}

    public Magasin(Integer id, String type) {
        this.id = id;
        this.type = type;
    }
}