package com.icc.common.jwt;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The list of roles (D50). */
class JwtClaimsTest {

    @Test
    void aCallerWithOneRole_hasAListOfThatRole() {
        JwtClaims claims = new JwtClaims(1L, "a", Role.EMPLOYEE, null);

        assertEquals(List.of(Role.EMPLOYEE), claims.roles());
        assertTrue(claims.has(Role.EMPLOYEE));
        assertFalse(claims.has(Role.ADMIN, Role.PROBLEM_MANAGER));
    }

    @Test
    void anEmptyList_isTheSameAsNoList() {
        assertEquals(List.of(Role.ADMIN), new JwtClaims(1L, "a", Role.ADMIN, null, null, List.of()).roles());
    }

    @Test
    void anEngineer_isBoundToTheirTeam() {
        assertTrue(new JwtClaims(1L, "a", Role.SUPPORT_ENGINEER, 2L).isBoundToTeam());
    }

    @Test
    void aManagerInATeam_isBoundToTheirTeam_likeAnEngineer() {
        JwtClaims manager = new JwtClaims(1L, "a", Role.MAJOR_INCIDENT_MANAGER, 2L, null,
                List.of(Role.MAJOR_INCIDENT_MANAGER, Role.SUPPORT_ENGINEER));

        assertTrue(manager.isBoundToTeam());
    }

    @Test
    void anAdmin_isNeverBoundToATeam_evenWithATeamGroup() {
        JwtClaims admin = new JwtClaims(1L, "a", Role.ADMIN, 2L, null, List.of(Role.ADMIN, Role.SUPPORT_ENGINEER));

        assertFalse(admin.isBoundToTeam());
    }

    @Test
    void aManagerWithNoTeamRole_isNotBound() {
        assertFalse(new JwtClaims(1L, "a", Role.PROBLEM_MANAGER, null).isBoundToTeam());
        assertFalse(new JwtClaims(1L, "a", Role.EMPLOYEE, null).isBoundToTeam());
    }
}
