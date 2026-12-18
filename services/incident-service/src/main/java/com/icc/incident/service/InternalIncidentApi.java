package com.icc.incident.service;

import com.icc.common.jwt.JwtClaims;
import com.icc.incident.dto.InternalIncidentResponse;
import com.icc.incident.dto.MajorIncidentMoveRequest;
import com.icc.incident.dto.ProblemClosedRequest;

/**
 * What the other services (Major Incident, RCA, Dashboard) need from the incidents, through the /internal endpoints (D44).
 * Like IncidentApi it has two implementations, chosen by icc.incident.store: IncidentService and ServiceNowInternalIncidentService.
 */
public interface InternalIncidentApi {

    InternalIncidentResponse getInternal(Long id);

    InternalIncidentResponse problemClosed(Long id, ProblemClosedRequest request, JwtClaims caller);

    void linkMajorIncident(Long id, Long majorIncidentId, JwtClaims caller);

    /** The incident follows its major incident (D48): New to In Progress, then Resolved, then Closed. Only when the incidents live in ServiceNow. */
    InternalIncidentResponse moveForMajorIncident(Long id, MajorIncidentMoveRequest request, JwtClaims caller);
}
