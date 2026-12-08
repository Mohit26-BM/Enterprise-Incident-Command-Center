package com.icc.majorincident.dao.impl;

import com.icc.majorincident.entity.MajorIncidentRef;
import com.icc.majorincident.repository.MajorIncidentRefRepository;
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
class MajorIncidentRefDaoImplTest {

    @Mock
    private MajorIncidentRefRepository repository;
    @InjectMocks
    private MajorIncidentRefDaoImpl dao;

    @Test
    void findByIdAndSysIdForwardToTheRepository() {
        MajorIncidentRef ref = new MajorIncidentRef("m1", "INC1");
        when(repository.findById(7L)).thenReturn(Optional.of(ref));
        when(repository.findBySysId("m1")).thenReturn(Optional.of(ref));
        assertThat(dao.findById(7L)).containsSame(ref);
        assertThat(dao.findBySysId("m1")).containsSame(ref);
    }

    @Test
    void findBySysIdInForwardsTheKeys() {
        MajorIncidentRef ref = new MajorIncidentRef("m1", "INC1");
        when(repository.findBySysIdIn(List.of("m1"))).thenReturn(List.of(ref));
        assertThat(dao.findBySysIdIn(List.of("m1"))).containsExactly(ref);
    }

    @Test
    void saveReturnsWhatTheRepositorySaved() {
        MajorIncidentRef ref = new MajorIncidentRef("m1", "INC1");
        when(repository.save(ref)).thenReturn(ref);
        assertThat(dao.save(ref)).isSameAs(ref);
        verify(repository).save(ref);
    }
}
