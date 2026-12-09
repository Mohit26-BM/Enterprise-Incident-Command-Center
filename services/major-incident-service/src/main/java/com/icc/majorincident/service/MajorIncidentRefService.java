package com.icc.majorincident.service;

import com.icc.common.ref.RefService;
import com.icc.majorincident.dao.MajorIncidentRefDao;
import com.icc.majorincident.entity.MajorIncidentRef;
import com.icc.majorincident.itsm.MajorIncidentRecord;
import org.springframework.stereotype.Service;

/**
 * Gives every major incident of ServiceNow a numeric ICC id the first time ICC sees it (D48). The id is only a key.
 * The shared logic (find or make a key, a page of keys, by id) is in RefService of common-lib.
 */
@Service
public class MajorIncidentRefService extends RefService<MajorIncidentRef, MajorIncidentRecord> {

    public MajorIncidentRefService(MajorIncidentRefDao dao) {
        super(dao, "Major incident", MajorIncidentRef::new);
    }
}
