package com.icc.assignment.dao;

import com.icc.assignment.entity.Team;

import java.util.List;

/** The only door to the table team (D52). */
public interface TeamDao {

    List<Team> findAll();

    List<Team> findAllOrderedById();

    boolean existsById(Long id);
}
