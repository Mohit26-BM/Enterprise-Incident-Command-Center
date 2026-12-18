package com.icc.incident.controller;

import com.icc.common.jwt.JwtClaims;
import com.icc.incident.dto.IncidentStatsResponse;
import com.icc.incident.dto.InternalIncidentResponse;
import com.icc.incident.dto.MajorIncidentLinkRequest;
import com.icc.incident.dto.MajorIncidentMoveRequest;
import com.icc.incident.dto.ProblemClosedRequest;
import com.icc.incident.service.InternalIncidentApi;
import com.icc.incident.service.IncidentStatsApi;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Service-to-service endpoints. The gateway has no route for /internal. */
@RestController
@RequestMapping("/internal/incidents")
public class InternalIncidentController {

    // D50: the other services call these with the caller's token, so the roles of the people who start those calls are listed. The admin only reads (R5).
    /** Read an incident: engineers, and the managers whose own service asks (major incident manager, problem manager). */
    private static final String READ = "hasAnyRole('SUPPORT_ENGINEER', 'MAJOR_INCIDENT_MANAGER', 'PROBLEM_MANAGER', 'ADMIN')";
    /** A problem ended (the RCA service tells the incidents on hold). */
    private static final String PROBLEM_ENDED = "hasAnyRole('SUPPORT_ENGINEER', 'PROBLEM_MANAGER')";
    /** The major incident moved (the Major Incident service moves the incident). */
    private static final String MAJOR_MOVED = "hasAnyRole('SUPPORT_ENGINEER', 'MAJOR_INCIDENT_MANAGER')";

    private final InternalIncidentApi incidentService;
    private final IncidentStatsApi statsService;

    public InternalIncidentController(InternalIncidentApi incidentService, IncidentStatsApi statsService) {
        this.incidentService = incidentService;
        this.statsService = statsService;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAJOR_INCIDENT_MANAGER', 'PROBLEM_MANAGER')")
    public IncidentStatsResponse stats(@RequestParam(defaultValue = "7") @Min(1) @Max(90) int days) {
        return statsService.stats(days);
    }

    @GetMapping("/{id}")
    @PreAuthorize(READ)
    public InternalIncidentResponse get(@PathVariable Long id) {
        return incidentService.getInternal(id);
    }

    /** The RCA service calls this for each incident of a problem it has just closed (D32). */
    @PostMapping("/{id}/problem-closed")
    @PreAuthorize(PROBLEM_ENDED)
    public InternalIncidentResponse problemClosed(@PathVariable Long id, @Valid @RequestBody ProblemClosedRequest request,
                                                  @AuthenticationPrincipal JwtClaims caller) {
        return incidentService.problemClosed(id, request, caller);
    }

    /** The Major Incident service asks the incident to follow the status of its major incident (D48). */
    @PostMapping("/{id}/major-move")
    @PreAuthorize(MAJOR_MOVED)
    public InternalIncidentResponse majorMove(@PathVariable Long id, @Valid @RequestBody MajorIncidentMoveRequest request,
                                              @AuthenticationPrincipal JwtClaims caller) {
        return incidentService.moveForMajorIncident(id, request, caller);
    }

    @PutMapping("/{id}/major-incident-link")
    @PreAuthorize(MAJOR_MOVED)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void linkMajorIncident(@PathVariable Long id, @Valid @RequestBody MajorIncidentLinkRequest request,
                                  @AuthenticationPrincipal JwtClaims caller) {
        incidentService.linkMajorIncident(id, request.majorIncidentId(), caller);
    }
}
