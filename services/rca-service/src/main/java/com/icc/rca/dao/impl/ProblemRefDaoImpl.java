package com.icc.rca.dao.impl;

import com.icc.rca.dao.ProblemRefDao;
import com.icc.rca.entity.ProblemRef;
import com.icc.rca.repository.ProblemRefRepository;
import com.icc.common.ref.RefDaoSupport;
import org.springframework.stereotype.Repository;

@Repository
public class ProblemRefDaoImpl extends RefDaoSupport<ProblemRef> implements ProblemRefDao {

    public ProblemRefDaoImpl(ProblemRefRepository repository) {
        super(repository);
    }
}
