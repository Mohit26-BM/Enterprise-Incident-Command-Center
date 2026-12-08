package com.icc.rca.dao.impl;

import com.icc.rca.dao.ProblemIncidentDao;
import com.icc.rca.entity.ProblemIncident;
import com.icc.rca.repository.ProblemIncidentRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ProblemIncidentDaoImpl implements ProblemIncidentDao {

    private final ProblemIncidentRepository repository;

    public ProblemIncidentDaoImpl(ProblemIncidentRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<ProblemIncident> findByKeyProblemId(Long problemId) {
        return repository.findByKeyProblemId(problemId);
    }

    @Override
    public ProblemIncident save(ProblemIncident link) {
        return repository.save(link);
    }
}
