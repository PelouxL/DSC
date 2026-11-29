package com.example.dds.controller;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

@Entity
@Data
public class Sport {

    @Id
    Integer id;

    public Sport() {}

    public Sport(Integer id) {
        this.id = id;
    }
}