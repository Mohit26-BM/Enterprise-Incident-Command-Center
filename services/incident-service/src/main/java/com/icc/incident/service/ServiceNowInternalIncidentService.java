package com.icc.incident.service;

import com.icc.common.audit.AuditService;
import com.icc.common.error.BadRequestException;
import com.icc.common.error.ConflictException;
import com.icc.common.jwt.JwtClaims;
import com.icc.incident.dto.InternalIncidentResponse;
import com.icc.incident.dto.MajorIncidentMoveRequest;
import com.icc.incident.dto.ProblemClosedRequest;
import com.icc.incident.entity.IncidentRef;
import com.icc.incident.entity.IncidentState;
import com.icc.incident.itsm.IncidentRecord;
import com.icc.incident.itsm.IncidentStore;
import com.icc.incident.itsm.IncidentStore.Transition;
import com.icc.incident.service.IncidentLookup.Held;
import com.icc.servicenow.ServiceNowCalls;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * What the other services ask of an incident when the incidents live in ServiceNow (D44): the short answer, "a problem that covers it
 * was closed" (D32), "follow your major incident" (D48), and the link to the major incident. The moves of the incident by its own
 * team are in ServiceNowIncidentService.
 */
@Service
@ConditionalOnProperty(name = "icc.incident.store", havingValue = "servicenow")
public class ServiceNowInternalIncidentService implements InternalIncidentApi {

    private static final Logger log = LoggerFactory.getLogger(ServiceNowInternalIncidentService.class);

    private final IncidentStore store;
    private final IncidentRefService refs;
    private final PeopleDirectory people;
    private final AuditService auditService;
    private final IncidentLookup lookup;
    private final IncidentAnswers answers;

    public ServiceNowInternalIncidentService(IncidentStore store, IncidentRefService refs, PeopleDirectory people, AuditService auditService,
                                             IncidentLookup lookup, IncidentAnswers answers) {
        this.store = store;
        this.refs = refs;
        this.people = people;
        this.auditService = auditService;
        this.lookup = lookup;
        this.answers = answers;
    }

    @Override
    public InternalIncidentResponse getInternal(Long id) {
        return internal(lookup.load(id));
    }

    /**
     * Called by the RCA service when a problem that covers this incident is closed (D32). An incident that is ON_HOLD goes back to
     * IN_PROGRESS, and the problem's close notes are added as a work note. A finished incident is left alone.
     * (ServiceNow's own rule does not do this for a normal close: it only acts when a problem is marked as a duplicate, D46.)
     */
    @Override
    public InternalIncidentResponse problemClosed(Long id, ProblemClosedRequest request, JwtClaims caller) {
        Held held = lookup.load(id);
        IncidentRecord incident = held.record();
        log.info("Problem {} closed: incident {} is {} in ServiceNow", request.problemNumber(), incident.number(), incident.state());
        if (!incident.state().isOpen()) {
            return internal(held);
        }
        boolean woken = incident.state() == IncidentState.ON_HOLD;
        String notes = request.closeNotes() == null ? "" : request.closeNotes().trim();
        String text = "Related problem " + request.problemNumber() + " closed with the following close notes:\n\n" + notes;
        String author = IncidentRules.authorName(people.nameOf(caller.userId()), caller);
        if (woken) {
            Transition resume = Transition.to(IncidentState.IN_PROGRESS);
            lookup.move(incident, notes.isEmpty() ? resume : resume.withComment(author, text, true));
        } else if (!notes.isEmpty()) {
            ServiceNowCalls.run(() -> {
                store.addComment(incident.sysId(), author, true, text);
                return null;
            });
        }
        auditService.record(caller.userId(), "PROBLEM_CLOSED_NOTICE", "INCIDENT", id,
                "Problem " + request.problemNumber() + (woken ? ", incident resumed" : ""));
        return internal(lookup.load(id));
    }

    /**
     * The incident follows the status of its major incident (D48): DECLARED is New, MITIGATING is In Progress (the commander works on it),
     * RESOLVED is Resolved (code "Solution provided", with notes), CLOSED is Closed. ServiceNow's own rules still decide what is allowed.
     */
    @Override
    public InternalIncidentResponse moveForMajorIncident(Long id, MajorIncidentMoveRequest request, JwtClaims caller) {
        Held held = lookup.load(id);
        IncidentRecord incident = held.record();
        IncidentState target;
        try {
            target = IncidentState.valueOf(request.target().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown target " + request.target());
        }
        String notes = request.notes() == null ? "" : request.notes().trim();
        Transition transition;
        switch (target) {
            case IN_PROGRESS -> {
                if (incident.state() != IncidentState.NEW && incident.state() != IncidentState.ON_HOLD) {
                    throw new ConflictException("Incident " + incident.number() + " is " + incident.state() + ". It can only start from NEW or ON_HOLD");
                }
                transition = Transition.to(IncidentState.IN_PROGRESS);
                if (incident.state() == IncidentState.NEW) {
                    String assignee = request.assigneeSn() != null && !request.assigneeSn().isBlank() ? request.assigneeSn() : caller.sn();
                    transition = transition.withAssignee(assignee);
                }
            }
            case RESOLVED -> {
                if (incident.state() != IncidentState.IN_PROGRESS && incident.state() != IncidentState.ON_HOLD) {
                    throw new ConflictException("Incident " + incident.number() + " is " + incident.state() + ". It can only be resolved from IN_PROGRESS or ON_HOLD");
                }
                transition = Transition.to(IncidentState.RESOLVED)
                        .withResolution(ResolutionCodes.require("Solution provided"), notes.isEmpty() ? "The major incident was resolved" : notes);
            }
            case CLOSED -> {
                IncidentRules.requireState(incident.number(), incident.state(), "closed", IncidentState.RESOLVED);
                transition = Transition.to(IncidentState.CLOSED);
            }
            default -> throw new BadRequestException("A major incident moves its incident to IN_PROGRESS, RESOLVED or CLOSED, not " + target);
        }
        IncidentRecord moved = lookup.move(incident, transition);
        auditService.record(caller.userId(), "INCIDENT_MOVED_BY_MAJOR_INCIDENT", "INCIDENT", id, incident.state() + " to " + target);
        lookup.announce(moved, held.ref());
        return internal(lookup.load(id));
    }

    /** One incident belongs to at most one major incident. This link is ICC's own data, so it is kept in incident_ref. */
    @Override
    public void linkMajorIncident(Long id, Long majorIncidentId, JwtClaims caller) {
        IncidentRef ref = refs.byId(id);
        if (ref.getMajorIncidentId() != null && !ref.getMajorIncidentId().equals(majorIncidentId)) {
            throw new ConflictException("Incident " + ref.getNumber() + " already has a major incident");
        }
        refs.link(ref, majorIncidentId);
        auditService.record(caller.userId(), "MAJOR_INCIDENT_LINKED", "INCIDENT", id, "Major incident " + majorIncidentId);
    }

    private InternalIncidentResponse internal(Held held) {
        return answers.toInternal(held.record(), held.ref());
    }
}
