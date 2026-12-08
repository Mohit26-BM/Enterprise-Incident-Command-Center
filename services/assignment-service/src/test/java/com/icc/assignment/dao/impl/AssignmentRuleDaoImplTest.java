package com.icc.assignment.dao.impl;

import com.icc.assignment.entity.AssignmentRule;
import com.icc.assignment.repository.AssignmentRuleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/** The DAO hands each question to the Spring Data repository (D52). */
@ExtendWith(MockitoExtension.class)
class AssignmentRuleDaoImplTest {

    @Mock
    private AssignmentRuleRepository repository;
    @InjectMocks
    private AssignmentRuleDaoImpl dao;

    private final AssignmentRule rule = new AssignmentRule(3L, "Network", 2L, true);

    @Test
    void findActiveByCategory_usesTheActiveRuleQuery() {
        when(repository.findByCategoryAndActiveTrue("Network")).thenReturn(Optional.of(rule));

        assertSame(rule, dao.findActiveByCategory("Network").orElseThrow());
    }

    @Test
    void noRuleForTheCategory_isEmpty() {
        when(repository.findByCategoryAndActiveTrue("Printing")).thenReturn(Optional.empty());

        assertTrue(dao.findActiveByCategory("Printing").isEmpty());
    }

    @Test
    void findById_asksTheRepository() {
        when(repository.findById(3L)).thenReturn(Optional.of(rule));

        assertSame(rule, dao.findById(3L).orElseThrow());
    }

    @Test
    void findAllOrderedById_sortsById() {
        when(repository.findAll(Sort.by("id"))).thenReturn(List.of(rule));

        assertEquals(List.of(rule), dao.findAllOrderedById());
    }
}
