package com.icc.rca.service;

import com.icc.common.error.NotFoundException;
import com.icc.rca.dto.ProblemResponse;
import com.icc.rca.entity.ProblemAction;
import com.icc.rca.entity.ProblemRef;
import com.icc.rca.itsm.ProblemRecord;
import com.icc.rca.itsm.ProblemStore;
import com.icc.rca.mapper.ProblemMapper;
import com.icc.servicenow.ServiceNowCalls;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/** Finds a problem as it is now in ServiceNow, with ICC's key for it, and builds the answer for the screens from it. */
@Service
public class ProblemLookup {

    private static final Logger log = LoggerFactory.getLogger(ProblemLookup.class);

    /** A problem as it is now in ServiceNow, with ICC's key for it. */
    public record Held(ProblemRef ref, ProblemRecord record) {
    }

    private final ProblemStore store;
    private final ProblemRefService refs;
    private final ProblemPeople people;
    private final ProblemMapper mapper;

    public ProblemLookup(ProblemStore store, ProblemRefService refs, ProblemPeople people, ProblemMapper mapper) {
        this.store = store;
        this.refs = refs;
        this.people = people;
        this.mapper = mapper;
    }

    /** The problem with this ICC id, as it is in ServiceNow now. A key without a problem (deleted in ServiceNow) is a 404 too. */
    public Held current(Long id) {
        ProblemRef ref = refs.byId(id);
        ProblemRecord record = ServiceNowCalls.run(() -> store.find(ref.getSysId()), log)
                .orElseThrow(() -> new NotFoundException("Problem", id));
        return new Held(ref, record);
    }

    /** The answer for the screens: the problem with the buttons ServiceNow allows now. */
    public ProblemResponse respond(Held held) {
        ProblemRecord r = held.record();
        List<ProblemAction> actions = ServiceNowCalls.run(() -> store.availableActions(r.sysId()), log);
        return mapper.fromRecord(r, held.ref(), actions, people.idOf(r.assignedToSn()), duplicateId(r), people.idOf(r.openedBySn()));
    }

    /** ICC's id of the original problem of a duplicate, or null. */
    public Long duplicateId(ProblemRecord record) {
        if (record.duplicateOfSn() == null) {
            return null;
        }
        return ServiceNowCalls.run(() -> store.find(record.duplicateOfSn()), log)
                .map(original -> refs.forRecord(original).getId()).orElse(null);
    }
}
