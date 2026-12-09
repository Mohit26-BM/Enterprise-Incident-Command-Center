package com.icc.rca.service;

import com.icc.common.audit.AuditService;
import com.icc.common.error.BadRequestException;
import com.icc.common.error.ConflictException;
import com.icc.common.jwt.JwtClaims;
import com.icc.common.page.PageResponse;
import com.icc.rca.dto.AcceptRiskRequest;
import com.icc.rca.dto.AssessRequest;
import com.icc.rca.dto.CancelRequest;
import com.icc.rca.dto.CreateProblemRequest;
import com.icc.rca.dto.FixRequest;
import com.icc.rca.dto.MarkDuplicateRequest;
import com.icc.rca.dto.ProblemDetailResponse;
import com.icc.rca.dto.ProblemResponse;
import com.icc.rca.dto.UpdateProblemRequest;
import com.icc.rca.entity.ProblemAction;
import com.icc.rca.entity.ProblemRef;
import com.icc.rca.entity.ProblemStatus;
import com.icc.rca.entity.ResolutionCode;
import com.icc.rca.itsm.ProblemRecord;
import com.icc.rca.itsm.ProblemStore;
import com.icc.rca.itsm.ProblemStore.ActionData;
import com.icc.rca.itsm.ProblemStore.Filter;
import com.icc.rca.itsm.ProblemStore.NewProblem;
import com.icc.rca.itsm.ProblemStore.PageResult;
import com.icc.rca.itsm.ProblemStore.ProblemEdit;
import com.icc.rca.mapper.ProblemMapper;
import com.icc.servicenow.ServiceNowCalls;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.icc.rca.service.ProblemLookup.Held;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Problem management (D44, the teacher's rules 2, 3 and 5): the problems live in ServiceNow, there is no other store since D9.
 * <ul>
 *   <li>The problem itself, its six steps and the rules of the nine buttons are in ServiceNow (the Scripted REST API "ICC Problem Actions").
 *       This class asks the ProblemStore, and passes ServiceNow's refusal on as the usual error.</li>
 *   <li>Spring keeps what ServiceNow has no column for: ICC's numeric key of the problem (ProblemRef), the root-cause category, the link to a
 *       major incident, the corrective actions, and the audit trail. The permission of each button is checked by the controller.</li>
 *   <li>The screens get the same answers as from the local ProblemService.</li>
 * </ul>
 * The pieces that were in this class are now small classes of their own: ProblemLookup (the problem as it is in ServiceNow now),
 * ProblemIncidents (the incidents a problem covers, and telling them when it ends, D32), CorrectiveActionService (ICC's own actions)
 * and ProblemStatsService (the numbers of the dashboard). This class keeps create, list, get, edit and the nine buttons.
 */
@Service
public class ProblemService {

    private static final Logger log = LoggerFactory.getLogger(ProblemService.class);

    private final ProblemStore store;
    private final ProblemRefService refs;
    private final ProblemPeople people;
    private final ProblemLookup lookup;
    private final ProblemIncidents incidents;
    private final CorrectiveActionService actions;
    private final ProblemStatsService stats;
    private final ProblemMapper mapper;
    private final AuditService auditService;

    public ProblemService(ProblemStore store, ProblemRefService refs, ProblemPeople people, ProblemLookup lookup,
                          ProblemIncidents incidents, CorrectiveActionService actions, ProblemStatsService stats,
                          ProblemMapper mapper, AuditService auditService) {
        this.store = store;
        this.refs = refs;
        this.people = people;
        this.lookup = lookup;
        this.incidents = incidents;
        this.actions = actions;
        this.stats = stats;
        this.mapper = mapper;
        this.auditService = auditService;
    }

    // ------------------------------------------------------------ create, list, get

    public ProblemResponse create(CreateProblemRequest request, JwtClaims caller) {
        List<Long> incidentIds = request.incidentIds().stream().distinct().toList();
        // Every referenced record must exist. fetch... fails with a 404 if it does not.
        incidentIds.forEach(incidents::requireIncident);
        if (request.majorIncidentId() != null) {
            incidents.requireMajorIncident(request.majorIncidentId());
        }
        String assignee = people.snOf(request.assignedToId());
        String opener = caller.sn();

        ProblemRecord record = servicenow(() -> store.create(new NewProblem(request.title().trim(), request.description().trim(),
                request.impact() == null ? 3 : request.impact(), request.urgency() == null ? 3 : request.urgency(), assignee, opener)));

        stats.forgetCounts();
        ProblemRef ref = refs.forRecord(record);
        ref.setMajorIncidentId(request.majorIncidentId());
        refs.save(ref);
        incidents.link(ref.getId(), incidentIds);

        auditService.record(caller.userId(), "PROBLEM_CREATED", "PROBLEM", ref.getId(),
                "Covers " + incidentIds.size() + " incident(s), priority " + record.priority());
        return lookup.respond(new Held(ref, record));
    }

    public PageResponse<ProblemResponse> list(String statusText, int page, int size) {
        PageResult result = servicenow(() -> store.list(new Filter(parseStatus(statusText), null), page, size));
        Map<String, ProblemRef> keys = refs.forRecords(result.rows());

        List<String> sns = new ArrayList<>();
        result.rows().forEach(r -> {
            sns.add(r.assignedToSn());
            sns.add(r.openedBySn());
        });
        Map<String, Long> ids = people.idsOf(sns);

        // The buttons are asked of ServiceNow one problem at a time, so a page does not carry them: only the detail page needs them.
        List<ProblemResponse> items = result.rows().stream()
                .map(r -> mapper.fromRecord(r, keys.get(r.sysId()), List.of(), ids.get(r.assignedToSn()), lookup.duplicateId(r), ids.get(r.openedBySn())))
                .toList();
        return new PageResponse<>(items, result.total(), page, size);
    }

    public ProblemDetailResponse get(Long id) {
        Held held = lookup.current(id);
        return new ProblemDetailResponse(lookup.respond(held), incidents.incidentIdsOf(id), actions.actionsOf(id));
    }

    // ------------------------------------------------------------ edit the form

    /** Edits to the form fields. Only the fields that are sent change. A closed problem cannot be edited. */
    public ProblemResponse update(Long id, UpdateProblemRequest request, JwtClaims caller) {
        Held held = lookup.current(id);
        if (held.record().status() == ProblemStatus.CLOSED) {
            throw new ConflictException("Problem " + held.record().number() + " is CLOSED. Use Re-analyze to reopen it");
        }
        String assignee = people.snOf(request.assignedToId());
        ProblemEdit edit = new ProblemEdit(request.impact(), request.urgency(), assignee,
                request.causeNotes() == null ? null : requireText(request.causeNotes(), "Cause notes"),
                request.fixNotes() == null ? null : requireText(request.fixNotes(), "Fix notes"),
                request.workaround() == null ? null : request.workaround().trim());
        ProblemRecord record = servicenow(() -> store.edit(held.ref().getSysId(), edit));

        if (request.rootCauseCategory() != null) {
            held.ref().setRootCauseCategory(emptyToNull(request.rootCauseCategory()));
            refs.save(held.ref());
        }
        auditService.record(caller.userId(), "PROBLEM_UPDATED", "PROBLEM", id, "Priority " + record.priority());
        return lookup.respond(new Held(held.ref(), record));
    }

    // ------------------------------------------------------------ the nine actions

    /** NEW to ASSESS. Needs an assignee: sent now, or already on the problem. */
    public ProblemResponse assess(Long id, AssessRequest request, JwtClaims caller) {
        Held held = lookup.current(id);
        String assignee = request == null ? null : people.snOf(request.assignedToId());
        if (assignee == null && held.record().assignedToSn() == null) {
            throw new ConflictException("Assigned to is required to assess a problem");
        }
        return press(held, ProblemAction.ASSESS, new ActionData(assignee, null, null, null, null, null, null), caller);
    }

    /** ASSESS to ROOT_CAUSE_ANALYSIS. */
    public ProblemResponse confirm(Long id, JwtClaims caller) {
        return press(lookup.current(id), ProblemAction.CONFIRM, ActionData.none(), caller);
    }

    /** ROOT_CAUSE_ANALYSIS to FIX_IN_PROGRESS. Both the cause notes and the fix notes are required. */
    public ProblemResponse fix(Long id, FixRequest request, JwtClaims caller) {
        Held held = lookup.current(id);
        String cause = requireText(request.causeNotes(), "Cause notes");
        String fix = requireText(request.fixNotes(), "Fix notes");
        // The category is set on the key first so the answer shows it; it is saved only when ServiceNow accepted the button.
        if (request.rootCauseCategory() != null) {
            held.ref().setRootCauseCategory(emptyToNull(request.rootCauseCategory()));
        }
        ProblemResponse response = press(held, ProblemAction.FIX,
                new ActionData(null, cause, fix, emptyToNull(request.workaround()), null, null, null), caller);
        if (request.rootCauseCategory() != null) {
            refs.save(held.ref());
        }
        return response;
    }

    /** FIX_IN_PROGRESS to RESOLVED. ServiceNow checks that the fix notes are there. */
    public ProblemResponse resolve(Long id, JwtClaims caller) {
        return press(lookup.current(id), ProblemAction.RESOLVE, ActionData.none(), caller);
    }

    /** RESOLVED to CLOSED. */
    public ProblemResponse complete(Long id, JwtClaims caller) {
        return press(lookup.current(id), ProblemAction.COMPLETE, ActionData.none(), caller);
    }

    /** Closes the problem with RISK_ACCEPTED. The reason is required; so is the workaround text when it was applied. */
    public ProblemResponse acceptRisk(Long id, AcceptRiskRequest request, JwtClaims caller) {
        Held held = lookup.current(id);
        boolean applied = request != null && request.workaroundApplied();
        String workaround = request == null ? null : emptyToNull(request.workaround());
        if (applied && workaround == null && held.record().workaround() == null) {
            throw new ConflictException("Describe the workaround when it has been applied");
        }
        String reason = request == null ? null : emptyToNull(request.reason());
        if (reason == null) {
            throw new BadRequestException("A risk accepted reason is required");
        }
        return press(held, ProblemAction.ACCEPT_RISK, new ActionData(null, null, null, workaround, applied, null, reason), caller);
    }

    /**
     * Closes the problem as a copy of another one. The original must exist, must not be this problem and must not be a duplicate itself.
     */
    public ProblemResponse markDuplicate(Long id, MarkDuplicateRequest request, JwtClaims caller) {
        Held held = lookup.current(id);
        if (request.duplicateOfId().equals(id)) {
            throw new BadRequestException("A problem cannot be a duplicate of itself");
        }
        Held original = lookup.current(request.duplicateOfId());
        if (original.record().resolutionCode() == ResolutionCode.DUPLICATE) {
            throw new ConflictException("Problem " + original.record().number() + " is itself a duplicate. Choose the original");
        }
        ProblemResponse response = press(held, ProblemAction.MARK_DUPLICATE,
                new ActionData(null, null, null, null, null, original.ref().getSysId(), null), caller);

        // The incidents linked here are linked to the original too (a duplicate does not tell its incidents: they now wait on the original).
        incidents.copyLinks(id, original.ref().getId());
        return response;
    }

    /** Closes the problem with CANCELED. The reason is required. */
    public ProblemResponse cancel(Long id, CancelRequest request, JwtClaims caller) {
        Held held = lookup.current(id);
        String reason = request == null ? null : emptyToNull(request.reason());
        if (reason == null) {
            throw new BadRequestException("A canceled reason is required");
        }
        return press(held, ProblemAction.CANCEL, new ActionData(null, null, null, null, null, null, reason), caller);
    }

    /** Back to ROOT_CAUSE_ANALYSIS (from RESOLVED or CLOSED the ending is undone, as ServiceNow does it). */
    public ProblemResponse reAnalyze(Long id, JwtClaims caller) {
        return press(lookup.current(id), ProblemAction.RE_ANALYZE, ActionData.none(), caller);
    }

    // ---- helpers ----

    /** Presses the button in ServiceNow, then does what ICC adds: closes the open corrective actions and writes the audit line. */
    private ProblemResponse press(Held held, ProblemAction action, ActionData data, JwtClaims caller) {
        ProblemStatus from = held.record().status();
        ProblemRecord record = servicenow(() -> store.press(held.ref().getSysId(), action, data));
        stats.forgetCounts();

        String extra = "";
        if (record.status() == ProblemStatus.CLOSED) {
            int closed = actions.closeOpenActions(held.ref().getId());
            extra = ". " + (record.resolutionCode() == null ? "" : "Code " + record.resolutionCode() + ". ") + closed + " open action(s) marked DONE"
                    + incidents.tellClosed(held.ref(), record);
        }
        auditService.record(caller.userId(), "PROBLEM_" + action.name(), "PROBLEM", held.ref().getId(),
                from + " to " + record.status() + extra);
        return lookup.respond(new Held(held.ref(), record));
    }

    private <T> T servicenow(Supplier<T> call) {
        return ServiceNowCalls.run(call, log);
    }

    private String requireText(String text, String field) {
        if (text == null || text.isBlank()) {
            throw new BadRequestException(field + " are required");
        }
        return text.trim();
    }

    private String emptyToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    private ProblemStatus parseStatus(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return ProblemStatus.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown status " + text);
        }
    }
}
