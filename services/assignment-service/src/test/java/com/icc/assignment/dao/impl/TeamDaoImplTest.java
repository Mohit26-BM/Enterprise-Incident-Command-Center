package com.icc.assignment.dao.impl;

import com.icc.assignment.entity.Team;
import com.icc.assignment.repository.TeamRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/** The DAO hands each question to the Spring Data repository (D52). */
@ExtendWith(MockitoExtension.class)
class TeamDaoImplTest {

    @Mock
    private TeamRepository repository;
    @InjectMocks
    private TeamDaoImpl dao;

    private final Team network = new Team(2L, "Network", "n");

    @Test
    void findAll_asksTheRepository() {
        when(repository.findAll()).thenReturn(List.of(network));

        assertEquals(List.of(network), dao.findAll());
    }

    @Test
    void findAllOrderedById_sortsById() {
        when(repository.findAll(Sort.by("id"))).thenReturn(List.of(network));

        assertEquals(List.of(network), dao.findAllOrderedById());
    }

    @Test
    void existsById_asksTheRepository() {
        when(repository.existsById(2L)).thenReturn(true);

        assertTrue(dao.existsById(2L));
    }
}
