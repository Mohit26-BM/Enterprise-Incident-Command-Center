package com.icc.majorincident.dao;

import com.icc.majorincident.entity.MajorIncidentRef;
import com.icc.common.ref.RefDao;

/** Data access for the ICC key of major incident (the record itself lives in ServiceNow): findById, findBySysId, findBySysIdIn, save. */
public interface MajorIncidentRefDao extends RefDao<MajorIncidentRef> {
}
