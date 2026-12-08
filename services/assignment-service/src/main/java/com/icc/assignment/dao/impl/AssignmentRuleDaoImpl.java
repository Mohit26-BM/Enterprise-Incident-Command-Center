package com.icc.assignment.dao.impl;

import com.icc.assignment.dao.AssignmentRuleDao;
import com.icc.assignment.entity.AssignmentRule;
import com.icc.assignment.repository.AssignmentRuleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** The MySQL version of AssignmentRuleDao. */
@Repository
public class AssignmentRuleDaoImpl implements AssignmentRuleDao {

    private final AssignmentRuleRepository repository;

    public AssignmentRuleDaoImpl(AssignmentRuleRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<AssignmentRule> findActiveByCategory(String category) {
        return repository.findByCategoryAndActiveTrue(category);
    }

    @Override
    public Optional<AssignmentRule> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public List<AssignmentRule> findAllOrderedById() {
        return repository.findAll(Sort.by("id"));
    }
}
