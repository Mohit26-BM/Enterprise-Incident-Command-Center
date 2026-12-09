package com.icc.rca.dao;

import com.icc.rca.entity.ProblemRef;
import com.icc.common.ref.RefDao;

/** Data access for the ICC key of problem (the record itself lives in ServiceNow): findById, findBySysId, findBySysIdIn, save. */
public interface ProblemRefDao extends RefDao<ProblemRef> {
}
