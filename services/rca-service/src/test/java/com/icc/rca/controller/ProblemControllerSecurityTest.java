package com.icc.rca.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Who may call each problem endpoint (D50). It reads the @PreAuthorize of every method, so a new endpoint without a rule,
 * or a rule that gives too much, fails here. The ADMIN in READ, CREATE and MANAGE is removed in step R5; this test is then changed too.
 */
class ProblemControllerSecurityTest {

    private static Set<String> rolesOf(String methodName) {
        Method method = Arrays.stream(ProblemController.class.getDeclaredMethods())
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
    void everyEndpointHasARule() {
        for (Method method : ProblemController.class.getDeclaredMethods()) {
            if (java.lang.reflect.Modifier.isPublic(method.getModifiers())) {
                assertNotNull(method.getAnnotation(PreAuthorize.class), method.getName() + " has no @PreAuthorize");
            }
        }
    }

    @Test
    void theWorkflow_isForTheProblemManager_notForEngineersOrEmployees() {
        for (String name : new String[] {"update", "addAction", "updateAction", "assess", "confirm", "fix", "resolve",
                "complete", "acceptRisk", "markDuplicate", "cancel", "reAnalyze"}) {
            assertEquals(Set.of("ADMIN", "PROBLEM_MANAGER"), rolesOf(name), name);
        }
    }

    @Test
    void reading_isForTheTeams_theManagers_andTheAdmin_notEmployees() {
        Set<String> read = Set.of("ADMIN", "MAJOR_INCIDENT_MANAGER", "PROBLEM_MANAGER", "SUPPORT_ENGINEER");
        assertEquals(read, rolesOf("list"));
        assertEquals(read, rolesOf("get"));
    }

    @Test
    void reporting_aProblem_isForEngineersAndProblemManagers_notForMajorIncidentManagersAlone() {
        assertEquals(Set.of("ADMIN", "PROBLEM_MANAGER", "SUPPORT_ENGINEER"), rolesOf("create"));
    }

    @Test
    void theAuditList_isForTheAdminOnly() {
        assertEquals(Set.of("ADMIN"), rolesOf("audit"));
    }
}
