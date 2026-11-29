package com.example.dds.controller;

import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.CrudRepository;

public interface AdresseRepository extends CrudRepository<Adresse, Long> {

    @Override 
    List<Adresse> findAll();

    Optional<Adresse> findByNumeroAndVoieIgnoreCaseAndCodePostalAndVilleIgnoreCase(
            Integer numero,
            String voie,
            String codePostal,
            String ville
    );


}