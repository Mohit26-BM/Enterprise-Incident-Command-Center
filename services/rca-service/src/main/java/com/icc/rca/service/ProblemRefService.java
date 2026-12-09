package com.icc.rca.service;

import com.icc.common.ref.RefService;
import com.icc.rca.dao.ProblemRefDao;
import com.icc.rca.entity.ProblemRef;
import com.icc.rca.itsm.ProblemRecord;
import org.springframework.stereotype.Service;

/**
 * Gives every problem of ServiceNow a numeric ICC id the first time ICC sees it (D44). The id is only a key; ICC's own data on the problem is kept here too.
 * The shared logic (find or make a key, a page of keys, by id) is in RefService of common-lib.
 */
@Service
public class ProblemRefService extends RefService<ProblemRef, ProblemRecord> {

    public ProblemRefService(ProblemRefDao dao) {
        super(dao, "Problem", ProblemRef::new);
    }

    /** Saves ICC's own data on the problem (the root-cause category and the link to a major incident). */
    public ProblemRef save(ProblemRef ref) {
        return saveRef(ref);
    }
}
