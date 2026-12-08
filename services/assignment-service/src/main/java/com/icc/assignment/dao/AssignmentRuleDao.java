package com.icc.assignment.dao;

import com.icc.assignment.entity.AssignmentRule;

import java.util.List;
import java.util.Optional;

/**
 * The only door to the table assignment_rule (D52).
 * A rule found here is attached to the open transaction of the service, so changing it there saves it when the service method ends.
 */
public interface AssignmentRuleDao {

    /** The active rule for a category, if there is one. */
    Optional<AssignmentRule> findActiveByCategory(String category);

    Optional<AssignmentRule> findById(Long id);

    List<AssignmentRule> findAllOrderedById();
}
