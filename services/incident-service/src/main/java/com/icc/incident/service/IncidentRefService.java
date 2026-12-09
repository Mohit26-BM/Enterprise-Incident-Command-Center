package com.icc.incident.service;

import com.icc.common.ref.RefService;
import com.icc.incident.dao.IncidentRefDao;
import com.icc.incident.entity.IncidentRef;
import com.icc.incident.itsm.IncidentRecord;
import org.springframework.stereotype.Service;

/**
 * Gives every incident of ServiceNow a numeric ICC id the first time ICC sees it (D44). The id is only a key; the link to ICC's major incident is kept here too.
 * The shared logic (find or make a key, a page of keys, by id) is in RefService of common-lib.
 */
@Service
public class IncidentRefService extends RefService<IncidentRef, IncidentRecord> {

    public IncidentRefService(IncidentRefDao dao) {
        super(dao, "Incident", IncidentRef::new);
    }

    /** Links the incident to ICC's major incident that covers it (one incident belongs to at most one). */
    public IncidentRef link(IncidentRef ref, Long majorIncidentId) {
        ref.setMajorIncidentId(majorIncidentId);
        return saveRef(ref);
    }
}
