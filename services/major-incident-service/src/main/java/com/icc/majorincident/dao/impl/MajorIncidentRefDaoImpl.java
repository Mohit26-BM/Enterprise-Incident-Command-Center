package com.icc.majorincident.dao.impl;

import com.icc.majorincident.dao.MajorIncidentRefDao;
import com.icc.majorincident.entity.MajorIncidentRef;
import com.icc.majorincident.repository.MajorIncidentRefRepository;
import com.icc.common.ref.RefDaoSupport;
import org.springframework.stereotype.Repository;

@Repository
public class MajorIncidentRefDaoImpl extends RefDaoSupport<MajorIncidentRef> implements MajorIncidentRefDao {

    public MajorIncidentRefDaoImpl(MajorIncidentRefRepository repository) {
        super(repository);
    }
}
