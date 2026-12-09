package com.icc.common.ref;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** The queries every "ref" table has; each service extends it for its own entity. */
@NoRepositoryBean
public interface RefRepository<R extends KeyedRef> extends JpaRepository<R, Long> {

    Optional<R> findBySysId(String sysId);

    List<R> findBySysIdIn(Collection<String> sysIds);
}
