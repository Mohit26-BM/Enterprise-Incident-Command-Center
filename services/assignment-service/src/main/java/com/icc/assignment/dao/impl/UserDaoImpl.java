package com.icc.assignment.dao.impl;

import com.icc.assignment.dao.UserDao;
import com.icc.assignment.entity.AppUser;
import com.icc.assignment.repository.AppUserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** The MySQL version of UserDao. It hands each question to the Spring Data repository. */
@Repository
public class UserDaoImpl implements UserDao {

    private final AppUserRepository repository;

    public UserDaoImpl(AppUserRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<AppUser> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public Optional<AppUser> findByUsername(String username) {
        return repository.findByUsername(username);
    }

    @Override
    public List<AppUser> findByExternalIds(Collection<String> externalIds) {
        return repository.findByExternalIdIn(externalIds);
    }

    @Override
    public List<AppUser> findByIds(Iterable<Long> ids) {
        return repository.findAllById(ids);
    }

    @Override
    public List<AppUser> findAllOrderedById() {
        return repository.findAll(Sort.by("id"));
    }

    @Override
    public AppUser save(AppUser user) {
        return repository.save(user);
    }
}
