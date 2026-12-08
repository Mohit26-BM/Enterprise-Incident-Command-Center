package com.icc.assignment.dao.impl;

import com.icc.assignment.dao.TeamDao;
import com.icc.assignment.entity.Team;
import com.icc.assignment.repository.TeamRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;

/** The MySQL version of TeamDao. */
@Repository
public class TeamDaoImpl implements TeamDao {

    private final TeamRepository repository;

    public TeamDaoImpl(TeamRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Team> findAll() {
        return repository.findAll();
    }

    @Override
    public List<Team> findAllOrderedById() {
        return repository.findAll(Sort.by("id"));
    }

    @Override
    public boolean existsById(Long id) {
        return repository.existsById(id);
    }
}
