package com.icc.majorincident.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Who may call each major incident endpoint (D50). It reads the @PreAuthorize of every method, so an endpoint without a rule,
 * or a rule that gives too much, fails here. The ADMIN in these rules is removed in step R5; this test is then changed too.
 */
class MajorIncidentControllerSecurityTest {

    private static Set<String> rolesOf(Class<?> type, String methodName) {
        Method method = Arrays.stream(type.getDeclaredMethods())
                .filter(m -> m.getName().equals(methodName)).findFirst().orElseThrow();
        PreAuthorize rule = method.getAnnotation(PreAuthorize.class);
        assertNotNull(rule, methodName + " has no @PreAuthorize");
        Set<String> roles = new TreeSet<>();
        Matcher matcher = Pattern.compile("'([A-Z_]+)'").matcher(rule.value());
        while (matcher.find()) {
            roles.add(matcher.group(1));
        }
        return roles;
    }

    @Test
    void everyEndpointHasItsOwnRule() {
        for (Class<?> type : new Class<?>[] {MajorIncidentController.class, InternalMajorIncidentController.class}) {
            for (Method method : type.getDeclaredMethods()) {
                if (Modifier.isPublic(method.getModifiers())) {
                    assertNotNull(method.getAnnotation(PreAuthorize.class), type.getSimpleName() + "." + method.getName() + " has no @PreAuthorize");
                }
            }
        }
    }

    @Test
    void theManager_runsTheMajorIncident_engineersDoNotChangeItsStatus() {
        assertEquals(Set.of("ADMIN", "MAJOR_INCIDENT_MANAGER"), rolesOf(MajorIncidentController.class, "changeStatus"));
    }

    @Test
    void engineersAndManagers_mayDeclareAndPostUpdates() {
        Set<String> both = Set.of("ADMIN", "MAJOR_INCIDENT_MANAGER", "SUPPORT_ENGINEER");
        assertEquals(both, rolesOf(MajorIncidentController.class, "declare"));
        assertEquals(both, rolesOf(MajorIncidentController.class, "addTimelineEntry"));
    }

    @Test
    void reading_includesTheProblemManager_butNotEmployees() {
        Set<String> read = Set.of("ADMIN", "MAJOR_INCIDENT_MANAGER", "PROBLEM_MANAGER", "SUPPORT_ENGINEER");
        assertEquals(read, rolesOf(MajorIncidentController.class, "list"));
        assertEquals(read, rolesOf(MajorIncidentController.class, "get"));
    }

    @Test
    void theAuditList_isForTheAdminOnly() {
        assertEquals(Set.of("ADMIN"), rolesOf(MajorIncidentController.class, "audit"));
    }

    @Test
    void theInternalRead_letsTheProblemService_askOnBehalfOfAProblemManager() {
        assertEquals(Set.of("ADMIN", "MAJOR_INCIDENT_MANAGER", "PROBLEM_MANAGER", "SUPPORT_ENGINEER"),
                rolesOf(InternalMajorIncidentController.class, "get"));
        assertEquals(Set.of("ADMIN", "MAJOR_INCIDENT_MANAGER", "PROBLEM_MANAGER"), rolesOf(InternalMajorIncidentController.class, "stats"));   // the dashboard
    }
}
