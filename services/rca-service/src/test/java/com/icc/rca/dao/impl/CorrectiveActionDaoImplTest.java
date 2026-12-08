package com.icc.rca.dao.impl;

import com.icc.rca.entity.ActionStatus;
import com.icc.rca.entity.CorrectiveAction;
import com.icc.rca.repository.CorrectiveActionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CorrectiveActionDaoImplTest {

    @Mock
    private CorrectiveActionRepository repository;
    @InjectMocks
    private CorrectiveActionDaoImpl dao;

    @Test
    void findersForwardToTheRepository() {
        CorrectiveAction action = mock(CorrectiveAction.class);
        when(repository.findById(3L)).thenReturn(Optional.of(action));
        when(repository.findByProblemIdOrderByIdAsc(7L)).thenReturn(List.of(action));
        assertThat(dao.findById(3L)).containsSame(action);
        assertThat(dao.findByProblemIdOrderByIdAsc(7L)).containsExactly(action);
    }

    @Test
    void countByStatusForwardsToTheRepository() {
        when(repository.countByStatus(ActionStatus.OPEN)).thenReturn(4L);
        assertThat(dao.countByStatus(ActionStatus.OPEN)).isEqualTo(4L);
    }

    @Test
    void saveForwardsToTheRepository() {
        CorrectiveAction action = mock(CorrectiveAction.class);
        when(repository.save(action)).thenReturn(action);
        assertThat(dao.save(action)).isSameAs(action);
        verify(repository).save(action);
    }
}
