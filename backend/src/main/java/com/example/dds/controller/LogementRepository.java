package com.example.dds.controller;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LogementRepository extends JpaRepository<Logement, Long> {
    
    boolean existsByAdresse(Adresse adresse);

}