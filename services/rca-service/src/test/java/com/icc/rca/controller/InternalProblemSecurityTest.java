package com.icc.rca.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** The problem counts for the dashboard (D50): the admin and the two managers, because the dashboard calls with the viewer's token. */
class InternalProblemSecurityTest {

    @Test
    void theStats_areForTheDashboardRoles() throws Exception {
        PreAuthorize rule = InternalProblemController.class.getMethod("stats").getAnnotation(PreAuthorize.class);
        assertNotNull(rule);
        Set<String> roles = new TreeSet<>();
        Matcher matcher = Pattern.compile("'([A-Z_]+)'").matcher(rule.value());
        while (matcher.find()) {
            roles.add(matcher.group(1));
        }

        assertEquals(Set.of("ADMIN", "MAJOR_INCIDENT_MANAGER", "PROBLEM_MANAGER"), roles);
    }
}
