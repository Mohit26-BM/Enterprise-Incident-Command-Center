package com.icc.rca.dao.impl;

import com.icc.rca.entity.ProblemIncident;
import com.icc.rca.repository.ProblemIncidentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProblemIncidentDaoImplTest {

    @Mock
    private ProblemIncidentRepository repository;
    @InjectMocks
    private ProblemIncidentDaoImpl dao;

    @Test
    void findByKeyProblemIdForwardsToTheRepository() {
        ProblemIncident link = new ProblemIncident(7L, 9L);
        when(repository.findByKeyProblemId(7L)).thenReturn(List.of(link));
        assertThat(dao.findByKeyProblemId(7L)).containsExactly(link);
    }

    @Test
    void saveForwardsToTheRepository() {
        ProblemIncident link = new ProblemIncident(7L, 9L);
        when(repository.save(link)).thenReturn(link);
        assertThat(dao.save(link)).isSameAs(link);
        verify(repository).save(link);
    }
}
