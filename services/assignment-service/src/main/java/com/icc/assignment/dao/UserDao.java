package com.icc.assignment.dao;

import com.icc.assignment.entity.AppUser;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * The only door to the table app_user (D52). The services ask this interface and never know that Spring Data is behind it.
 * The table keeps one row per person who logged in; the people themselves live in ServiceNow (D43).
 */
public interface UserDao {

    Optional<AppUser> findById(Long id);

    Optional<AppUser> findByUsername(String username);

    /** The people with these ServiceNow ids. An id nobody has is left out. */
    List<AppUser> findByExternalIds(Collection<String> externalIds);

    /** The people with these ICC ids. An id nobody has is left out. */
    List<AppUser> findByIds(Iterable<Long> ids);

    List<AppUser> findAllOrderedById();

    AppUser save(AppUser user);
}
