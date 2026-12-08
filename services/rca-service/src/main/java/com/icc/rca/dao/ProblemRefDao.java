package com.icc.rca.dao;

import com.icc.rca.entity.ProblemRef;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Data access for the ICC key of a problem (the problem itself lives in ServiceNow). */
public interface ProblemRefDao {

    Optional<ProblemRef> findById(Long id);

    Optional<ProblemRef> findBySysId(String sysId);

    List<ProblemRef> findBySysIdIn(Collection<String> sysIds);

    ProblemRef save(ProblemRef ref);
}
