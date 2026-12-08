package com.icc.rca.dao.impl;

import com.icc.rca.dao.CorrectiveActionDao;
import com.icc.rca.entity.ActionStatus;
import com.icc.rca.entity.CorrectiveAction;
import com.icc.rca.repository.CorrectiveActionRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class CorrectiveActionDaoImpl implements CorrectiveActionDao {

    private final CorrectiveActionRepository repository;

    public CorrectiveActionDaoImpl(CorrectiveActionRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<CorrectiveAction> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public List<CorrectiveAction> findByProblemIdOrderByIdAsc(Long problemId) {
        return repository.findByProblemIdOrderByIdAsc(problemId);
    }

    @Override
    public long countByStatus(ActionStatus status) {
        return repository.countByStatus(status);
    }

    @Override
    public CorrectiveAction save(CorrectiveAction action) {
        return repository.save(action);
    }
}
