package com.example.dds.controller;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ActiviteRepository extends JpaRepository<Activite, Integer> {

    @Override
    List<Activite> findAll();

    boolean existsByTelephone(String telephone);

    boolean existsByTelephoneAndIdNot(String telephone, Integer id);

    long countByIdLessThan(Integer id);
}