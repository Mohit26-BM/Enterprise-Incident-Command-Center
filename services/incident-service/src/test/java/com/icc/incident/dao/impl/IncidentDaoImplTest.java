package com.icc.incident.dao.impl;

import com.icc.incident.entity.Incident;
import com.icc.incident.entity.IncidentState;
import com.icc.incident.repository.IncidentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentDaoImplTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 8, 10, 0);

    @Mock
    private IncidentRepository repository;
    @InjectMocks
    private IncidentDaoImpl dao;

    @Test
    void saveAndFindByIdForwardToTheRepository() {
        Incident incident = mock(Incident.class);
        when(repository.save(incident)).thenReturn(incident);
        when(repository.findById(1L)).thenReturn(Optional.of(incident));
        assertThat(dao.save(incident)).isSameAs(incident);
        assertThat(dao.findById(1L)).containsSame(incident);
    }

    @Test
    void theListQueryForwardsTheSpecificationAndThePage() {
        Incident incident = mock(Incident.class);
        Specification<Incident> spec = (root, query, cb) -> null;
        PageRequest page = PageRequest.of(0, 10);
        Page<Incident> result = new PageImpl<>(List.of(incident));
        when(repository.findAll(spec, page)).thenReturn(result);
        assertThat(dao.findAll(spec, page)).isSameAs(result);
    }

    @Test
    void theCountsForwardToTheRepository() {
        List<IncidentState> states = List.of(IncidentState.NEW);
        when(repository.count()).thenReturn(10L);
        when(repository.countByStateIn(states)).thenReturn(4L);
        when(repository.countByPriorityAndStateIn(1, states)).thenReturn(2L);
        when(repository.countByResolvedAtGreaterThanEqual(NOW)).thenReturn(3L);
        assertThat(dao.count()).isEqualTo(10L);
        assertThat(dao.countByStateIn(states)).isEqualTo(4L);
        assertThat(dao.countByPriorityAndStateIn(1, states)).isEqualTo(2L);
        assertThat(dao.countByResolvedAtGreaterThanEqual(NOW)).isEqualTo(3L);
    }

    @Test
    void theDateQueriesAndGroupingsForwardToTheRepository() {
        Incident incident = mock(Incident.class);
        List<Object[]> grouped = List.<Object[]>of(new Object[]{IncidentState.NEW, 2L});
        when(repository.findByCreatedAtGreaterThanEqual(NOW)).thenReturn(List.of(incident));
        when(repository.findByResolvedAtGreaterThanEqual(NOW)).thenReturn(List.of(incident));
        when(repository.countGroupedByState()).thenReturn(grouped);
        when(repository.countGroupedByPriority()).thenReturn(grouped);
        assertThat(dao.findByCreatedAtGreaterThanEqual(NOW)).containsExactly(incident);
        assertThat(dao.findByResolvedAtGreaterThanEqual(NOW)).containsExactly(incident);
        assertThat(dao.countGroupedByState()).isSameAs(grouped);
        assertThat(dao.countGroupedByPriority()).isSameAs(grouped);
    }

    @Test
    void theSyncQueriesAndUpdatesForwardToTheRepository() {
        Incident incident = mock(Incident.class);
        when(repository.findTop20BySyncStatusOrderByIdAsc("PENDING")).thenReturn(List.of(incident));
        when(repository.saveExternalIds(1L, "sys", "INC1", "corr")).thenReturn(1);
        when(repository.markSynced(1L, NOW, NOW)).thenReturn(1);
        when(repository.markSyncResult(1L, NOW, "FAILED", "boom")).thenReturn(1);
        assertThat(dao.findTop20BySyncStatusOrderByIdAsc("PENDING")).containsExactly(incident);
        assertThat(dao.saveExternalIds(1L, "sys", "INC1", "corr")).isEqualTo(1);
        assertThat(dao.markSynced(1L, NOW, NOW)).isEqualTo(1);
        assertThat(dao.markSyncResult(1L, NOW, "FAILED", "boom")).isEqualTo(1);
        verify(repository).markSyncResult(1L, NOW, "FAILED", "boom");
    }
}
