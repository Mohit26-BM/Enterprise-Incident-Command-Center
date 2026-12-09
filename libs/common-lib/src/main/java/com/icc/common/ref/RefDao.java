package com.icc.common.ref;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Data access for the keys of ServiceNow records; each service extends it with its own entity. */
public interface RefDao<R extends KeyedRef> {

    Optional<R> findById(Long id);

    Optional<R> findBySysId(String sysId);

    List<R> findBySysIdIn(Collection<String> sysIds);

    R save(R ref);
}
