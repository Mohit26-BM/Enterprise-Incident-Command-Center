package com.icc.rca.dao;

import com.icc.rca.entity.ProblemIncident;

import java.util.List;

/** Data access for the links between problems and incidents. */
public interface ProblemIncidentDao {

    List<ProblemIncident> findByKeyProblemId(Long problemId);

    ProblemIncident save(ProblemIncident link);
}
