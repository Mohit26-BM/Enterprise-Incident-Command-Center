package com.icc.incident.dao.impl;

import com.icc.incident.dao.IncidentRefDao;
import com.icc.incident.entity.IncidentRef;
import com.icc.incident.repository.IncidentRefRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class IncidentRefDaoImpl implements IncidentRefDao {

    private final IncidentRefRepository repository;

    public IncidentRefDaoImpl(IncidentRefRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<IncidentRef> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public Optional<IncidentRef> findBySysId(String sysId) {
        return repository.findBySysId(sysId);
    }

    @Override
    public List<IncidentRef> findBySysIdIn(Collection<String> sysIds) {
        return repository.findBySysIdIn(sysIds);
    }

    @Override
    public IncidentRef save(IncidentRef ref) {
        return repository.save(ref);
    }
}
