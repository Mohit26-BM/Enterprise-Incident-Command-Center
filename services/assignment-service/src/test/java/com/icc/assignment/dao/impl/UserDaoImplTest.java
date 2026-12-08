package com.icc.assignment.dao.impl;

import com.icc.assignment.entity.AppUser;
import com.icc.assignment.repository.AppUserRepository;
import com.icc.common.jwt.Role;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The DAO hands each question to the Spring Data repository, unchanged (D52). */
@ExtendWith(MockitoExtension.class)
class UserDaoImplTest {

    @Mock
    private AppUserRepository repository;
    @InjectMocks
    private UserDaoImpl dao;

    private final AppUser sai = new AppUser(3L, "sai@icc.com", "hash", "Sai", "sai@icc.com", Role.SUPPORT_ENGINEER, 2L, true);

    @Test
    void findByUsername_asksTheRepository() {
        when(repository.findByUsername("sai@icc.com")).thenReturn(Optional.of(sai));

        assertSame(sai, dao.findByUsername("sai@icc.com").orElseThrow());
    }

    @Test
    void findById_asksTheRepository() {
        when(repository.findById(3L)).thenReturn(Optional.of(sai));

        assertSame(sai, dao.findById(3L).orElseThrow());
    }

    @Test
    void findByExternalIds_usesTheExternalIdQuery() {
        when(repository.findByExternalIdIn(List.of("abc"))).thenReturn(List.of(sai));

        assertEquals(List.of(sai), dao.findByExternalIds(List.of("abc")));
    }

    @Test
    void findByIds_usesFindAllById() {
        when(repository.findAllById(List.of(3L))).thenReturn(List.of(sai));

        assertEquals(List.of(sai), dao.findByIds(List.of(3L)));
    }

    @Test
    void findAllOrderedById_sortsById() {
        when(repository.findAll(Sort.by("id"))).thenReturn(List.of(sai));

        assertEquals(List.of(sai), dao.findAllOrderedById());
    }

    @Test
    void save_savesThroughTheRepository() {
        when(repository.save(sai)).thenReturn(sai);

        assertSame(sai, dao.save(sai));
        verify(repository).save(sai);
    }
}
