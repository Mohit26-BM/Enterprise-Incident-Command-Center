package com.icc.rca.controller;

import com.icc.rca.dto.ProblemStatsResponse;
import com.icc.rca.service.ProblemStatsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Service-to-service endpoint. The gateway has no route for /internal. */
@RestController
@RequestMapping("/internal/problems")
public class InternalProblemController {

    private final ProblemStatsService service;

    public InternalProblemController(ProblemStatsService service) {
        this.service = service;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'MAJOR_INCIDENT_MANAGER', 'PROBLEM_MANAGER')")
    public ProblemStatsResponse stats() {
        return service.stats();
    }
}
