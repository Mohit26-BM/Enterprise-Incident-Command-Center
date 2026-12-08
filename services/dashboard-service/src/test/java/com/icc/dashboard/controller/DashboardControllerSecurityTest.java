package com.icc.dashboard.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Who may open the dashboard (D50): the admin and the two managers, not the engineers or the employees.
 * The dashboard asks the three services for their counts with the caller's token, so the same three roles are allowed
 * on the three internal stats endpoints (tested in each service).
 */
class DashboardControllerSecurityTest {

    @Test
    void theDashboard_isForTheAdminAndTheTwoManagers() {
        PreAuthorize rule = DashboardController.class.getAnnotation(PreAuthorize.class);
        assertNotNull(rule, "the dashboard has no @PreAuthorize");
        Set<String> roles = new TreeSet<>();
        Matcher matcher = Pattern.compile("'([A-Z_]+)'").matcher(rule.value());
        while (matcher.find()) {
            roles.add(matcher.group(1));
        }

        assertEquals(Set.of("ADMIN", "MAJOR_INCIDENT_MANAGER", "PROBLEM_MANAGER"), roles);
    }
}
