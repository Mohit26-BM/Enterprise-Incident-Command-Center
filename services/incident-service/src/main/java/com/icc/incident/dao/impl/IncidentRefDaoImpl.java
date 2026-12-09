package com.icc.incident.dao.impl;

import com.icc.incident.dao.IncidentRefDao;
import com.icc.incident.entity.IncidentRef;
import com.icc.incident.repository.IncidentRefRepository;
import com.icc.common.ref.RefDaoSupport;
import org.springframework.stereotype.Repository;

@Repository
public class IncidentRefDaoImpl extends RefDaoSupport<IncidentRef> implements IncidentRefDao {

    public IncidentRefDaoImpl(IncidentRefRepository repository) {
        super(repository);
    }
}
