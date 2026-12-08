package com.icc.majorincident.dao.impl;

import com.icc.majorincident.dao.MajorIncidentRefDao;
import com.icc.majorincident.entity.MajorIncidentRef;
import com.icc.majorincident.repository.MajorIncidentRefRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class MajorIncidentRefDaoImpl implements MajorIncidentRefDao {

    private final MajorIncidentRefRepository repository;

    public MajorIncidentRefDaoImpl(MajorIncidentRefRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<MajorIncidentRef> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public Optional<MajorIncidentRef> findBySysId(String sysId) {
        return repository.findBySysId(sysId);
    }

    @Override
    public List<MajorIncidentRef> findBySysIdIn(Collection<String> sysIds) {
        return repository.findBySysIdIn(sysIds);
    }

    @Override
    public MajorIncidentRef save(MajorIncidentRef ref) {
        return repository.save(ref);
    }
}
