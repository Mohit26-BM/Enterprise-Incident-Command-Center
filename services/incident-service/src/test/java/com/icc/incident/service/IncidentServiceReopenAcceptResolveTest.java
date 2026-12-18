package com.icc.incident.service;

import com.icc.common.error.BadRequestException;
import com.icc.common.error.ConflictException;
import com.icc.common.error.ForbiddenException;
import com.icc.common.error.NotFoundException;
import com.icc.common.jwt.JwtClaims;
import com.icc.common.jwt.Role;
import com.icc.incident.dto.IncidentResponse;
import com.icc.incident.dto.ReopenRequest;
import com.icc.incident.dto.ResolveRequest;
import com.icc.incident.entity.CommentType;
import com.icc.incident.entity.Incident;
import com.icc.incident.entity.IncidentState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Reopen, accept and resolve (local store). The setup is in IncidentServiceFixture. */
@ExtendWith(MockitoExtension.class)
class IncidentServiceReopenAcceptResolveTest extends IncidentServiceFixture {

    // ---------------------------------------------------------------- reopen

    @Test
    void reopen_aResolvedIncident_goesBackInProgress_toTheEngineerWhoHadIt() {
        Incident incident = incident(5L, IncidentState.RESOLVED);
        incident.setAssignedToId(3L);
        incident.setResolvedAt(java.time.LocalDateTime.now());
        incident.setClosedAt(java.time.LocalDateTime.now());
        given(incident);

        IncidentResponse response = service.reopen(5L, new ReopenRequest(" Still failing "), engineer);

        assertEquals(IncidentState.IN_PROGRESS, response.state());
        assertEquals(3L, incident.getAssignedToId());
        assertNull(incident.getResolvedAt());
        assertNull(incident.getClosedAt());
        // The reason is saved as a comment the reporter can see.
        verify(commentDao).save(argThat(c -> c.getType() == CommentType.COMMENT && c.getBody().equals("Reopened: Still failing")));
        verify(auditService).record(eq(3L), eq("INCIDENT_REOPENED"), eq("INCIDENT"), eq(5L), eq("From RESOLVED"));
    }

    @Test
    void reopen_aResolvedIncidentThatNobodyHad_goesBackToNew() {
        given(incident(5L, IncidentState.RESOLVED));

        IncidentResponse response = service.reopen(5L, new ReopenRequest("Wrong fix"), engineer);

        assertEquals(IncidentState.NEW, response.state());
    }

    @Test
    void reopen_byTheReporter_isAllowed() {
        given(incident(5L, IncidentState.RESOLVED));

        assertEquals(IncidentState.NEW, service.reopen(5L, new ReopenRequest("It came back"), employee).state());
    }

    @Test
    void reopen_byAnotherEmployee_isNotFound_theIncidentIsNotTheirs() {
        given(incident(5L, IncidentState.RESOLVED));
        JwtClaims otherEmployee = new JwtClaims(7L, "employee2", Role.EMPLOYEE, null);

        assertThrows(NotFoundException.class, () -> service.reopen(5L, new ReopenRequest("x"), otherEmployee));
    }

    @Test
    void reopen_byAnEngineerOfAnotherTeam_isForbidden() {
        given(incident(5L, IncidentState.RESOLVED));

        assertThrows(ForbiddenException.class, () -> service.reopen(5L, new ReopenRequest("x"), otherTeamEngineer));
    }

    @Test
    void reopen_byAMajorIncidentManagerOfAnotherTeam_isForbidden_likeAnEngineer() {   // D50: the main role is not SUPPORT_ENGINEER, the list has it
        given(incident(5L, IncidentState.RESOLVED));
        JwtClaims manager = new JwtClaims(9L, "kavya@icc.com", Role.MAJOR_INCIDENT_MANAGER, 3L, null,
                java.util.List.of(Role.MAJOR_INCIDENT_MANAGER, Role.SUPPORT_ENGINEER));

        assertThrows(ForbiddenException.class, () -> service.reopen(5L, new ReopenRequest("x"), manager));
    }

    @Test
    void reopen_anOpenOrCancelledIncident_isRefused() {
        for (IncidentState state : new IncidentState[]{IncidentState.NEW, IncidentState.IN_PROGRESS, IncidentState.CLOSED, IncidentState.CANCELLED}) {
            given(incident(5L, state));
            assertThrows(ConflictException.class, () -> service.reopen(5L, new ReopenRequest("x"), engineer));
        }
        verify(commentDao, never()).save(any());
    }

    // ---------------------------------------------------------------- accept

    @Test
    void accept_movesToInProgress_andAssignsTheEngineer() {
        Incident incident = incident(5L, IncidentState.NEW);
        given(incident);

        IncidentResponse response = service.accept(5L, engineer);

        assertEquals(IncidentState.IN_PROGRESS, response.state());
        assertEquals(3L, response.assignedToId());
        verify(auditService).record(eq(3L), eq("INCIDENT_ACCEPTED"), eq("INCIDENT"), eq(5L), isNull());
    }

    @Test
    void accept_anEngineerOfAnotherTeamIsRefused() {
        given(incident(5L, IncidentState.NEW));

        assertThrows(ForbiddenException.class, () -> service.accept(5L, otherTeamEngineer));
    }

    @Test
    void accept_onlyFromNew() {
        given(incident(5L, IncidentState.IN_PROGRESS));

        assertThrows(ConflictException.class, () -> service.accept(5L, engineer));
    }

    // --------------------------------------------------------------- resolve

    @Test
    void resolve_needsTheAcceptingEngineer_andStoresTheResolution() {
        Incident incident = incident(5L, IncidentState.IN_PROGRESS);
        incident.setAssignedToId(3L);
        given(incident);

        IncidentResponse response = service.resolve(5L, new ResolveRequest(" solution PROVIDED ", " Cable replaced "), engineer);

        assertEquals(IncidentState.RESOLVED, response.state());
        // The code is stored in the official spelling, whatever the case that was typed.
        assertEquals("Solution provided", response.resolutionCode());
        assertEquals("Cable replaced", response.resolutionNotes());
        assertNotNull(response.resolvedAt());
    }

    @Test
    void resolve_withACodeThatIsNotInTheList_isRejected_andNothingChanges() {
        Incident incident = incident(5L, IncidentState.IN_PROGRESS);
        incident.setAssignedToId(3L);
        given(incident);

        assertThrows(BadRequestException.class, () -> service.resolve(5L, new ResolveRequest("Solved", "done"), engineer));
        assertThrows(BadRequestException.class, () -> service.resolve(5L, new ResolveRequest("anything I like", "done"), engineer));

        assertEquals(IncidentState.IN_PROGRESS, incident.getState());
        assertNull(incident.getResolutionCode());
    }

    @Test
    void resolve_acceptsEveryOneOfTheTenCodes() {
        for (String code : ResolutionCodes.ALL) {
            Incident incident = incident(5L, IncidentState.IN_PROGRESS);
            incident.setAssignedToId(3L);
            given(incident);

            assertEquals(code, service.resolve(5L, new ResolveRequest(code, "done"), engineer).resolutionCode());
        }
        assertEquals(10, ResolutionCodes.ALL.size());
    }

    @Test
    void resolve_anotherEngineerCannotResolveIt() {
        Incident incident = incident(5L, IncidentState.IN_PROGRESS);
        incident.setAssignedToId(3L);
        given(incident);
        JwtClaims colleague = new JwtClaims(8L, "net.engineer2", Role.SUPPORT_ENGINEER, 2L);

        assertThrows(ForbiddenException.class, () -> service.resolve(5L, new ResolveRequest("a", "b"), colleague));
    }

    @Test
    void resolve_aNewIncidentCannotBeResolvedDirectly() {
        given(incident(5L, IncidentState.NEW));

        assertThrows(ConflictException.class, () -> service.resolve(5L, new ResolveRequest("a", "b"), engineer));
    }
}
