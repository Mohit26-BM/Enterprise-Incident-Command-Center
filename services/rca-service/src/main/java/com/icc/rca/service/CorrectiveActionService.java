package com.icc.rca.service;

import com.icc.common.audit.AuditService;
import com.icc.common.error.ConflictException;
import com.icc.common.error.NotFoundException;
import com.icc.common.jwt.JwtClaims;
import com.icc.rca.dao.CorrectiveActionDao;
import com.icc.rca.dto.ActionResponse;
import com.icc.rca.dto.AddActionRequest;
import com.icc.rca.entity.ActionStatus;
import com.icc.rca.entity.CorrectiveAction;
import com.icc.rca.entity.ProblemStatus;
import com.icc.rca.mapper.ProblemMapper;
import com.icc.rca.service.ProblemLookup.Held;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** The corrective actions of a problem: ICC's own data, ServiceNow has no column for them. */
@Service
public class CorrectiveActionService {

    private final CorrectiveActionDao actionDao;
    private final ProblemRefService refs;
    private final ProblemLookup lookup;
    private final ProblemMapper mapper;
    private final AuditService auditService;

    public CorrectiveActionService(CorrectiveActionDao actionDao, ProblemRefService refs, ProblemLookup lookup,
                                   ProblemMapper mapper, AuditService auditService) {
        this.actionDao = actionDao;
        this.refs = refs;
        this.lookup = lookup;
        this.mapper = mapper;
        this.auditService = auditService;
    }

    public List<ActionResponse> actionsOf(Long problemId) {
        return actionDao.findByProblemIdOrderByIdAsc(problemId).stream().map(mapper::toAction).toList();
    }

    public ActionResponse addAction(Long id, AddActionRequest request, JwtClaims caller) {
        Held held = lookup.current(id);
        if (held.record().status() == ProblemStatus.CLOSED) {
            throw new ConflictException("Problem " + held.record().number() + " is CLOSED. No more actions can be added");
        }
        CorrectiveAction action = actionDao.save(new CorrectiveAction(id,
                request.description().trim(), request.ownerId(), request.dueDate()));

        auditService.record(caller.userId(), "ACTION_ADDED", "PROBLEM", id, "Owner " + request.ownerId() + ", due " + request.dueDate());
        return mapper.toAction(action);
    }

    @Transactional
    public ActionResponse updateAction(Long problemId, Long actionId, ActionStatus status, JwtClaims caller) {
        refs.byId(problemId);
        CorrectiveAction action = actionDao.findById(actionId)
                .filter(found -> found.getProblemId().equals(problemId))
                .orElseThrow(() -> new NotFoundException("Corrective action", actionId));
        action.setStatus(status);

        auditService.record(caller.userId(), "ACTION_STATUS_CHANGED", "PROBLEM", problemId, "Action " + actionId + " is " + status);
        return mapper.toAction(action);
    }

    /** Like ServiceNow's cascade: a closed problem has no open actions left. Returns how many were marked DONE. */
    public int closeOpenActions(Long problemId) {
        int closed = 0;
        for (CorrectiveAction corrective : actionDao.findByProblemIdOrderByIdAsc(problemId)) {
            if (corrective.getStatus() == ActionStatus.OPEN) {
                corrective.setStatus(ActionStatus.DONE);
                actionDao.save(corrective);
                closed++;
            }
        }
        return closed;
    }
}
