package com.icc.incident.dao;

import com.icc.incident.entity.CommentType;
import com.icc.incident.entity.IncidentComment;

import java.util.List;

/** Data access for incident comments and work notes. */
public interface IncidentCommentDao {

    IncidentComment save(IncidentComment comment);

    List<IncidentComment> findByIncidentIdOrderByIdAsc(Long incidentId);

    List<IncidentComment> findByIncidentIdAndTypeOrderByIdAsc(Long incidentId, CommentType type);

    /** The comments that wait for ServiceNow, oldest first. */
    List<IncidentComment> findTop50BySyncStatusOrderByIdAsc(String syncStatus);

    int markSynced(Long id);

    int markStatus(Long id, String status);
}
