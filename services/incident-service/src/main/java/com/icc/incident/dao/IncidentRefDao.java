package com.icc.incident.dao;

import com.icc.incident.entity.IncidentRef;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Data access for the ICC key of an incident. */
public interface IncidentRefDao {

    Optional<IncidentRef> findById(Long id);

    Optional<IncidentRef> findBySysId(String sysId);

    List<IncidentRef> findBySysIdIn(Collection<String> sysIds);

    IncidentRef save(IncidentRef ref);
}
