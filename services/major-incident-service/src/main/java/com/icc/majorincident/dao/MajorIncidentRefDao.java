package com.icc.majorincident.dao;

import com.icc.majorincident.entity.MajorIncidentRef;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Data access for the ICC key of a major incident (the major incident itself lives in ServiceNow). */
public interface MajorIncidentRefDao {

    Optional<MajorIncidentRef> findById(Long id);

    Optional<MajorIncidentRef> findBySysId(String sysId);

    List<MajorIncidentRef> findBySysIdIn(Collection<String> sysIds);

    MajorIncidentRef save(MajorIncidentRef ref);
}
