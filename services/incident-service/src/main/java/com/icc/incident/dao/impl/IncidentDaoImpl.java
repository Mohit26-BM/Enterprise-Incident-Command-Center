package com.icc.incident.dao.impl;

import com.icc.incident.dao.IncidentDao;
import com.icc.incident.entity.Incident;
import com.icc.incident.entity.IncidentState;
import com.icc.incident.repository.IncidentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class IncidentDaoImpl implements IncidentDao {

    private final IncidentRepository repository;

    public IncidentDaoImpl(IncidentRepository repository) {
        this.repository = repository;
    }

    @Override
    public Incident save(Incident incident) {
        return repository.save(incident);
    }

    @Override
    public Optional<Incident> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public Page<Incident> findAll(Specification<Incident> specification, Pageable pageable) {
        return repository.findAll(specification, pageable);
    }

    @Override
    public long count() {
        return repository.count();
    }

    @Override
    public long countByStateIn(Collection<IncidentState> states) {
        return repository.countByStateIn(states);
    }

    @Override
    public long countByPriorityAndStateIn(int priority, Collection<IncidentState> states) {
        return repository.countByPriorityAndStateIn(priority, states);
    }

    @Override
    public long countByResolvedAtGreaterThanEqual(LocalDateTime from) {
        return repository.countByResolvedAtGreaterThanEqual(from);
    }

    @Override
    public List<Incident> findByCreatedAtGreaterThanEqual(LocalDateTime from) {
        return repository.findByCreatedAtGreaterThanEqual(from);
    }

    @Override
    public List<Incident> findByResolvedAtGreaterThanEqual(LocalDateTime from) {
        return repository.findByResolvedAtGreaterThanEqual(from);
    }

    @Override
    public List<Object[]> countGroupedByState() {
        return repository.countGroupedByState();
    }

    @Override
    public List<Object[]> countGroupedByPriority() {
        return repository.countGroupedByPriority();
    }

    @Override
    public List<Incident> findTop20BySyncStatusOrderByIdAsc(String syncStatus) {
        return repository.findTop20BySyncStatusOrderByIdAsc(syncStatus);
    }

    @Override
    public int saveExternalIds(Long id, String externalId, String externalNumber, String correlationId) {
        return repository.saveExternalIds(id, externalId, externalNumber, correlationId);
    }

    @Override
    public int markSynced(Long id, LocalDateTime readAt, LocalDateTime now) {
        return repository.markSynced(id, readAt, now);
    }

    @Override
    public int markSyncResult(Long id, LocalDateTime readAt, String status, String error) {
        return repository.markSyncResult(id, readAt, status, error);
    }
}
