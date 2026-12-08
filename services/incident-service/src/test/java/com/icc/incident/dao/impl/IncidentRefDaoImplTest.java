package com.icc.incident.dao.impl;

import com.icc.incident.entity.IncidentRef;
import com.icc.incident.repository.IncidentRefRepository;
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
class IncidentRefDaoImplTest {

    @Mock
    private IncidentRefRepository repository;
    @InjectMocks
    private IncidentRefDaoImpl dao;

    @Test
    void findersForwardToTheRepository() {
        IncidentRef ref = new IncidentRef("i1", "INC1");
        when(repository.findById(7L)).thenReturn(Optional.of(ref));
        when(repository.findBySysId("i1")).thenReturn(Optional.of(ref));
        when(repository.findBySysIdIn(List.of("i1"))).thenReturn(List.of(ref));
        assertThat(dao.findById(7L)).containsSame(ref);
        assertThat(dao.findBySysId("i1")).containsSame(ref);
        assertThat(dao.findBySysIdIn(List.of("i1"))).containsExactly(ref);
    }

    @Test
    void saveForwardsToTheRepository() {
        IncidentRef ref = new IncidentRef("i1", "INC1");
        when(repository.save(ref)).thenReturn(ref);
        assertThat(dao.save(ref)).isSameAs(ref);
        verify(repository).save(ref);
    }
}
