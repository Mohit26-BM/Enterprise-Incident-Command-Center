package com.icc.common.ref;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** The forwarding every ref DAO does: each call goes to the Spring Data repository. A service's Impl only names its types. */
public abstract class RefDaoSupport<R extends KeyedRef> implements RefDao<R> {

    private final RefRepository<R> repository;

    protected RefDaoSupport(RefRepository<R> repository) {
        this.repository = repository;
    }

    @Override
    public Optional<R> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public Optional<R> findBySysId(String sysId) {
        return repository.findBySysId(sysId);
    }

    @Override
    public List<R> findBySysIdIn(Collection<String> sysIds) {
        return repository.findBySysIdIn(sysIds);
    }

    @Override
    public R save(R ref) {
        return repository.save(ref);
    }
}
