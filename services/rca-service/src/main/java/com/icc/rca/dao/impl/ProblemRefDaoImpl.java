package com.icc.rca.dao.impl;

import com.icc.rca.dao.ProblemRefDao;
import com.icc.rca.entity.ProblemRef;
import com.icc.rca.repository.ProblemRefRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class ProblemRefDaoImpl implements ProblemRefDao {

    private final ProblemRefRepository repository;

    public ProblemRefDaoImpl(ProblemRefRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<ProblemRef> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public Optional<ProblemRef> findBySysId(String sysId) {
        return repository.findBySysId(sysId);
    }

    @Override
    public List<ProblemRef> findBySysIdIn(Collection<String> sysIds) {
        return repository.findBySysIdIn(sysIds);
    }

    @Override
    public ProblemRef save(ProblemRef ref) {
        return repository.save(ref);
    }
}
