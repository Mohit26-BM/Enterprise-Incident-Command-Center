package com.icc.incident.dao.impl;

import com.icc.incident.dao.IncidentCommentDao;
import com.icc.incident.entity.CommentType;
import com.icc.incident.entity.IncidentComment;
import com.icc.incident.repository.IncidentCommentRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class IncidentCommentDaoImpl implements IncidentCommentDao {

    private final IncidentCommentRepository repository;

    public IncidentCommentDaoImpl(IncidentCommentRepository repository) {
        this.repository = repository;
    }

    @Override
    public IncidentComment save(IncidentComment comment) {
        return repository.save(comment);
    }

    @Override
    public List<IncidentComment> findByIncidentIdOrderByIdAsc(Long incidentId) {
        return repository.findByIncidentIdOrderByIdAsc(incidentId);
    }

    @Override
    public List<IncidentComment> findByIncidentIdAndTypeOrderByIdAsc(Long incidentId, CommentType type) {
        return repository.findByIncidentIdAndTypeOrderByIdAsc(incidentId, type);
    }

    @Override
    public List<IncidentComment> findTop50BySyncStatusOrderByIdAsc(String syncStatus) {
        return repository.findTop50BySyncStatusOrderByIdAsc(syncStatus);
    }

    @Override
    public int markSynced(Long id) {
        return repository.markSynced(id);
    }

    @Override
    public int markStatus(Long id, String status) {
        return repository.markStatus(id, status);
    }
}
