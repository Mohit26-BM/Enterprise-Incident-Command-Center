package com.icc.incident.service;

import com.icc.common.error.NotFoundException;
import com.icc.incident.dto.IncidentChangedEvent;
import com.icc.incident.entity.IncidentRef;
import com.icc.incident.itsm.IncidentRecord;
import com.icc.incident.itsm.IncidentStore;
import com.icc.incident.itsm.IncidentStore.Transition;
import com.icc.servicenow.ServiceNowCalls;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** Finds an incident as it is now in ServiceNow, with ICC's key for it, moves it, and tells the open screens. Shared by the two ServiceNow incident services. */
@Service
@ConditionalOnProperty(name = "icc.incident.store", havingValue = "servicenow")
public class IncidentLookup {

    /** An incident as it is now in ServiceNow, with ICC's key for it. */
    public record Held(IncidentRecord record, IncidentRef ref) {
    }

    private final IncidentStore store;
    private final IncidentRefService refs;
    private final IncidentEventBroadcaster events;

    public IncidentLookup(IncidentStore store, IncidentRefService refs, IncidentEventBroadcaster events) {
        this.store = store;
        this.refs = refs;
        this.events = events;
    }

    /** The incident with this ICC id. A key without an incident (deleted in ServiceNow) is a 404 too. */
    public Held load(Long id) {
        IncidentRef ref = refs.byId(id);
        IncidentRecord record = ServiceNowCalls.run(() -> store.find(ref.getSysId()))
                .orElseThrow(() -> new NotFoundException("Incident", id));
        return new Held(record, ref);
    }

    /** Asks ServiceNow to make the move; its refusal comes back as the usual error. */
    public IncidentRecord move(IncidentRecord incident, Transition transition) {
        return ServiceNowCalls.run(() -> store.transition(incident.sysId(), transition));
    }

    /** Tells the open screens at once that this incident changed (the live feed would find it a few seconds later). */
    public void announce(IncidentRecord record, IncidentRef ref) {
        events.publish(new IncidentChangedEvent(ref.getId(), record.number(), record.state().name(), LocalDateTime.now()), record.callerSn());
    }
}
