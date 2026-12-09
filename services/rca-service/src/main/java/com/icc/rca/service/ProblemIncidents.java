package com.icc.rca.service;

import com.icc.common.error.NotFoundException;
import com.icc.rca.client.IncidentClient;
import com.icc.rca.client.IncidentClient.ProblemClosedBody;
import com.icc.rca.client.MajorIncidentClient;
import com.icc.rca.dao.ProblemIncidentDao;
import com.icc.rca.entity.ProblemIncident;
import com.icc.rca.entity.ProblemRef;
import com.icc.rca.entity.ResolutionCode;
import com.icc.rca.itsm.ProblemRecord;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The incidents a problem covers. They are kept in this service's own link table (problem_incident): this ServiceNow instance has
 * no field or table that joins an incident to a problem (found live on 2026-11-28), so it is ICC's own business data.
 * When a problem ends, this class tells each covered incident (D32).
 */
@Service
public class ProblemIncidents {

    private static final Logger log = LoggerFactory.getLogger(ProblemIncidents.class);

    private final ProblemIncidentDao linkDao;
    private final IncidentClient incidentClient;
    private final MajorIncidentClient majorIncidentClient;

    public ProblemIncidents(ProblemIncidentDao linkDao, IncidentClient incidentClient, MajorIncidentClient majorIncidentClient) {
        this.linkDao = linkDao;
        this.incidentClient = incidentClient;
        this.majorIncidentClient = majorIncidentClient;
    }

    /** Fails with a 404 when the incident does not exist. */
    public void requireIncident(Long incidentId) {
        try {
            incidentClient.get(incidentId);
        } catch (FeignException.NotFound e) {
            throw new NotFoundException("Incident", incidentId);
        }
    }

    /** Fails with a 404 when the major incident does not exist. */
    public void requireMajorIncident(Long majorIncidentId) {
        try {
            majorIncidentClient.get(majorIncidentId);
        } catch (FeignException.NotFound e) {
            throw new NotFoundException("Major incident", majorIncidentId);
        }
    }

    public void link(Long problemId, List<Long> incidentIds) {
        incidentIds.forEach(incidentId -> linkDao.save(new ProblemIncident(problemId, incidentId)));
    }

    /** The ICC ids of the incidents the problem covers, in order. */
    public List<Long> incidentIdsOf(Long problemId) {
        return linkDao.findByKeyProblemId(problemId).stream()
                .map(link -> link.getKey().incidentId())
                .sorted()
                .toList();
    }

    /** The incidents linked to one problem are linked to the other too (the ones it has already are not added twice). */
    public void copyLinks(Long fromProblemId, Long toProblemId) {
        Set<Long> already = new HashSet<>();
        linkDao.findByKeyProblemId(toProblemId).forEach(link -> already.add(link.getKey().incidentId()));
        for (ProblemIncident link : linkDao.findByKeyProblemId(fromProblemId)) {
            if (!already.contains(link.getKey().incidentId())) {
                linkDao.save(new ProblemIncident(toProblemId, link.getKey().incidentId()));
            }
        }
    }

    /**
     * Tells every incident the problem covers that it was closed, so an incident waiting on hold goes back to work (D32). A duplicate does
     * not tell: its incidents now wait on the original, which is still open. A failed call never stops the closing: the problem is already
     * decided, so the failure is written to the log and the audit line, and the others are still told.
     * Returns the text for the audit line.
     */
    public String tellClosed(ProblemRef ref, ProblemRecord record) {
        if (record.resolutionCode() == ResolutionCode.DUPLICATE) {
            return "";
        }
        String notes = record.closeNotes() != null ? record.closeNotes() : record.fixNotes();
        ProblemClosedBody body = new ProblemClosedBody(record.number(), notes);
        int told = 0;
        int failed = 0;
        for (ProblemIncident link : linkDao.findByKeyProblemId(ref.getId())) {
            try {
                incidentClient.problemClosed(link.getKey().incidentId(), body);
                told++;
            } catch (RuntimeException e) {
                failed++;
                log.warn("Could not tell incident {} that problem {} was closed: {}", link.getKey().incidentId(), record.number(), e.getMessage());
            }
        }
        return ". " + told + " incident(s) told" + (failed == 0 ? "" : ", " + failed + " failed");
    }
}
