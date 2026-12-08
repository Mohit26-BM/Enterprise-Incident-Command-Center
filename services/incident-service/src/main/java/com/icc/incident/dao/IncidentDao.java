package com.icc.incident.dao;

import com.icc.incident.entity.Incident;
import com.icc.incident.entity.IncidentState;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Data access for incidents: reads, the list query, the counts of the dashboard and the sync columns. */
public interface IncidentDao {

    Incident save(Incident incident);

    Optional<Incident> findById(Long id);

    Page<Incident> findAll(Specification<Incident> specification, Pageable pageable);

    long count();

    long countByStateIn(Collection<IncidentState> states);

    long countByPriorityAndStateIn(int priority, Collection<IncidentState> states);

    long countByResolvedAtGreaterThanEqual(LocalDateTime from);

    List<Incident> findByCreatedAtGreaterThanEqual(LocalDateTime from);

    List<Incident> findByResolvedAtGreaterThanEqual(LocalDateTime from);

    List<Object[]> countGroupedByState();

    List<Object[]> countGroupedByPriority();

    /** The next incidents that wait for ServiceNow, oldest first. */
    List<Incident> findTop20BySyncStatusOrderByIdAsc(String syncStatus);

    /** The sync writes name only the sync columns, so they never overwrite a change the user made meanwhile. */
    int saveExternalIds(Long id, String externalId, String externalNumber, String correlationId);

    int markSynced(Long id, LocalDateTime readAt, LocalDateTime now);

    int markSyncResult(Long id, LocalDateTime readAt, String status, String error);
}
