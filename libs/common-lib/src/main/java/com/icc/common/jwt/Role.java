package com.icc.common.jwt;

/**
 * The roles of ICC (D50). A person can have several (see JwtClaims.roles); the groups in ServiceNow decide which.
 * MAJOR_INCIDENT_MANAGER and PROBLEM_MANAGER were added by D50: before that, ADMIN did everything.
 */
public enum Role {
    EMPLOYEE,
    SUPPORT_ENGINEER,
    ADMIN,
    MAJOR_INCIDENT_MANAGER,
    PROBLEM_MANAGER
}
