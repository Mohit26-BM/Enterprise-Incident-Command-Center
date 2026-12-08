package com.icc.assignment.service;

import com.icc.assignment.entity.AppUser;
import com.icc.common.jwt.JwtClaims;
import com.icc.common.jwt.JwtVerifier;
import com.icc.common.jwt.Role;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TokenServiceTest {

    private static final String SECRET = "assignment-test-secret-assignment-test-12345";

    private final TokenService tokenService = new TokenService(SECRET, 60);
    private final JwtVerifier verifier = new JwtVerifier(SECRET);

    @Test
    void token_canBeVerifiedWithTheSameSecret_andCarriesTheUser() {
        AppUser engineer = new AppUser(2L, "sd.engineer", "hash", "Sam", "s@icc.local",
                Role.SUPPORT_ENGINEER, 1L, true);

        JwtClaims claims = verifier.verify(tokenService.createToken(engineer));

        assertEquals(new JwtClaims(2L, "sd.engineer", Role.SUPPORT_ENGINEER, 1L), claims);
    }

    @Test
    void aPersonKnownToServiceNow_getsTheirServiceNowIdInTheToken() {
        AppUser engineer = new AppUser("sai@icc.com", "Sai Vivek", "sai@icc.com", Role.SUPPORT_ENGINEER, 2L, "abc123");
        org.springframework.test.util.ReflectionTestUtils.setField(engineer, "id", 3L);

        JwtClaims claims = verifier.verify(tokenService.createToken(engineer));

        assertEquals("abc123", claims.sn());
        assertEquals(3L, claims.userId());
    }

    @Test
    void aPersonNotKnownToServiceNow_hasNoSnClaim() {
        AppUser engineer = new AppUser(2L, "sd.engineer", "hash", "Sam", "s@icc.local", Role.SUPPORT_ENGINEER, 1L, true);

        assertNull(verifier.verify(tokenService.createToken(engineer)).sn());
    }

    @Test
    void employeeToken_hasNoTeam() {
        AppUser employee = new AppUser(6L, "employee1", "hash", "Eli", "e@icc.local",
                Role.EMPLOYEE, null, true);

        JwtClaims claims = verifier.verify(tokenService.createToken(employee));

        assertEquals(Role.EMPLOYEE, claims.role());
        assertNull(claims.teamId());
    }

    @Test
    void theTokenCarriesTheFullListOfRoles_andTheMainRole() {   // D50
        AppUser manager = new AppUser(8L, "kavya@icc.com", "hash", "Kavya", "k@icc.com", Role.MAJOR_INCIDENT_MANAGER, 1L, true);

        JwtClaims claims = verifier.verify(tokenService.createToken(manager, List.of(Role.MAJOR_INCIDENT_MANAGER, Role.SUPPORT_ENGINEER)));

        assertEquals(Role.MAJOR_INCIDENT_MANAGER, claims.role());
        assertEquals(List.of(Role.MAJOR_INCIDENT_MANAGER, Role.SUPPORT_ENGINEER), claims.roles());
        assertEquals(true, claims.has(Role.SUPPORT_ENGINEER));
        assertEquals(false, claims.has(Role.ADMIN));
    }

    @Test
    void aTokenFromTheOneRoleVersion_hasAListOfThatOneRole() {   // D50
        AppUser engineer = new AppUser(2L, "sd.engineer", "hash", "Sam", "s@icc.local", Role.SUPPORT_ENGINEER, 1L, true);

        assertEquals(List.of(Role.SUPPORT_ENGINEER), verifier.verify(tokenService.createToken(engineer)).roles());
    }

    @Test
    void expiry_isInSeconds() {
        assertEquals(3600, tokenService.expirySeconds());
    }
}
