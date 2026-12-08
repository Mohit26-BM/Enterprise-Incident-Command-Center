package com.icc.incident.controller;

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
 * Who may call the internal incident endpoints (D50). The Major Incident and RCA services call them with the user's own token,
 * so a manager must be allowed here or their screen fails with 403. It reads the @PreAuthorize of every method.
 * The ADMIN in these rules is removed in step R5; this test is then changed too.
 */
class InternalIncidentSecurityTest {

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
    void everyInternalEndpointHasARule() {
        for (Class<?> type : new Class<?>[] {InternalIncidentController.class, InternalIncidentKeyController.class}) {
            for (Method method : type.getDeclaredMethods()) {
                if (Modifier.isPublic(method.getModifiers())) {
                    assertNotNull(method.getAnnotation(PreAuthorize.class), type.getSimpleName() + "." + method.getName() + " has no rule");
                }
            }
        }
    }

    @Test
    void readingAnIncident_isOpenToBothManagers_becauseTheirServicesAskOnTheirBehalf() {
        Set<String> read = Set.of("ADMIN", "MAJOR_INCIDENT_MANAGER", "PROBLEM_MANAGER", "SUPPORT_ENGINEER");
        assertEquals(read, rolesOf(InternalIncidentController.class, "get"));
        assertEquals(read, rolesOf(InternalIncidentKeyController.class, "ids"));
    }

    @Test
    void tellingIncidentsThatAProblemEnded_isForTheProblemSide() {
        assertEquals(Set.of("ADMIN", "PROBLEM_MANAGER", "SUPPORT_ENGINEER"), rolesOf(InternalIncidentController.class, "problemClosed"));
    }

    @Test
    void movingAnIncidentWithItsMajorIncident_isForTheMajorIncidentSide() {
        Set<String> major = Set.of("ADMIN", "MAJOR_INCIDENT_MANAGER", "SUPPORT_ENGINEER");
        assertEquals(major, rolesOf(InternalIncidentController.class, "majorMove"));
        assertEquals(major, rolesOf(InternalIncidentController.class, "linkMajorIncident"));
    }

    @Test
    void theStats_areForTheDashboardRoles() {   // D50: the dashboard is open to the two managers too
        assertEquals(Set.of("ADMIN", "MAJOR_INCIDENT_MANAGER", "PROBLEM_MANAGER"), rolesOf(InternalIncidentController.class, "stats"));
    }
}
