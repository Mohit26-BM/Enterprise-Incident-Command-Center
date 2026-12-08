package com.icc.rca.dao;

import com.icc.rca.entity.ActionStatus;
import com.icc.rca.entity.CorrectiveAction;

import java.util.List;
import java.util.Optional;

/** Data access for the corrective actions of problems. */
public interface CorrectiveActionDao {

    Optional<CorrectiveAction> findById(Long id);

    List<CorrectiveAction> findByProblemIdOrderByIdAsc(Long problemId);

    long countByStatus(ActionStatus status);

    CorrectiveAction save(CorrectiveAction action);
}
