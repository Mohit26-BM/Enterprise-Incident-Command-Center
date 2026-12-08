package com.icc.rca.dao.impl;

import com.icc.rca.entity.ProblemRef;
import com.icc.rca.repository.ProblemRefRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProblemRefDaoImplTest {

    @Mock
    private ProblemRefRepository repository;
    @InjectMocks
    private ProblemRefDaoImpl dao;

    @Test
    void findByIdAndSysIdForwardToTheRepository() {
        ProblemRef ref = new ProblemRef("p1", "PRB1");
        when(repository.findById(7L)).thenReturn(Optional.of(ref));
        when(repository.findBySysId("p1")).thenReturn(Optional.of(ref));
        assertThat(dao.findById(7L)).containsSame(ref);
        assertThat(dao.findBySysId("p1")).containsSame(ref);
    }

    @Test
    void findBySysIdInForwardsTheKeys() {
        ProblemRef ref = new ProblemRef("p1", "PRB1");
        when(repository.findBySysIdIn(List.of("p1"))).thenReturn(List.of(ref));
        assertThat(dao.findBySysIdIn(List.of("p1"))).containsExactly(ref);
    }

    @Test
    void saveReturnsWhatTheRepositorySaved() {
        ProblemRef ref = new ProblemRef("p1", "PRB1");
        when(repository.save(ref)).thenReturn(ref);
        assertThat(dao.save(ref)).isSameAs(ref);
        verify(repository).save(ref);
    }
}
