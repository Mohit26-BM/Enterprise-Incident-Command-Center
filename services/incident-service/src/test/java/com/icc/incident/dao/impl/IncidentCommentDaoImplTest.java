package com.icc.incident.dao.impl;

import com.icc.incident.entity.CommentType;
import com.icc.incident.entity.IncidentComment;
import com.icc.incident.repository.IncidentCommentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentCommentDaoImplTest {

    @Mock
    private IncidentCommentRepository repository;
    @InjectMocks
    private IncidentCommentDaoImpl dao;

    @Test
    void findersForwardToTheRepository() {
        IncidentComment comment = mock(IncidentComment.class);
        when(repository.findByIncidentIdOrderByIdAsc(5L)).thenReturn(List.of(comment));
        when(repository.findByIncidentIdAndTypeOrderByIdAsc(5L, CommentType.COMMENT)).thenReturn(List.of(comment));
        when(repository.findTop50BySyncStatusOrderByIdAsc("PENDING")).thenReturn(List.of(comment));
        assertThat(dao.findByIncidentIdOrderByIdAsc(5L)).containsExactly(comment);
        assertThat(dao.findByIncidentIdAndTypeOrderByIdAsc(5L, CommentType.COMMENT)).containsExactly(comment);
        assertThat(dao.findTop50BySyncStatusOrderByIdAsc("PENDING")).containsExactly(comment);
    }

    @Test
    void saveForwardsToTheRepository() {
        IncidentComment comment = mock(IncidentComment.class);
        when(repository.save(comment)).thenReturn(comment);
        assertThat(dao.save(comment)).isSameAs(comment);
        verify(repository).save(comment);
    }

    @Test
    void theMarkingUpdatesForwardToTheRepository() {
        when(repository.markSynced(3L)).thenReturn(1);
        when(repository.markStatus(3L, "FAILED")).thenReturn(1);
        assertThat(dao.markSynced(3L)).isEqualTo(1);
        assertThat(dao.markStatus(3L, "FAILED")).isEqualTo(1);
    }
}
