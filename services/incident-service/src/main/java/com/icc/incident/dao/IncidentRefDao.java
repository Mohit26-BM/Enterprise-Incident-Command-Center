package com.icc.incident.dao;

import com.icc.incident.entity.IncidentRef;
import com.icc.common.ref.RefDao;

/** Data access for the ICC key of incident (the record itself lives in ServiceNow): findById, findBySysId, findBySysIdIn, save. */
public interface IncidentRefDao extends RefDao<IncidentRef> {
}
