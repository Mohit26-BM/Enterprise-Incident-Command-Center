package com.icc.incident.service;

import com.icc.common.error.BadRequestException;
import com.icc.common.error.ConflictException;
import com.icc.incident.client.AssignmentClient.TeamDto;
import com.icc.incident.dto.IncidentResponse;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Close, reassign and the link to a major incident (local store). The setup is in IncidentServiceFixture. */
@ExtendWith(MockitoExtension.class)
class IncidentServiceCloseReassignLinkTest extends IncidentServiceFixture {

    // ----------------------------------------------------------------- close

    @Test
    void close_onlyFromResolved() {
        Incident resolved = incident(5L, IncidentState.RESOLVED);
        given(resolved);

        IncidentResponse response = service.close(5L, engineer);

        assertEquals(IncidentState.CLOSED, response.state());
        assertNotNull(response.closedAt());
    }

    @Test
    void close_anInProgressIncidentCannotBeClosed() {
        given(incident(5L, IncidentState.IN_PROGRESS));

        assertThrows(ConflictException.class, () -> service.close(5L, engineer));
    }

    // -------------------------------------------------------------- reassign

    @Test
    void reassign_goesBackToNew_withNobodyAssigned() {
        Incident incident = incident(5L, IncidentState.IN_PROGRESS);
        incident.setAssignedToId(3L);
        given(incident);
        when(assignmentClient.teams()).thenReturn(List.of(new TeamDto(2L, "Network", "n"), new TeamDto(3L, "Database", "d")));

        IncidentResponse response = service.reassign(5L, 3L, engineer);

        assertEquals(3L, response.assignedTeamId());
        assertNull(response.assignedToId());
        assertEquals(IncidentState.NEW, response.state());
        verify(auditService).record(eq(3L), eq("INCIDENT_REASSIGNED"), eq("INCIDENT"), eq(5L), eq("Team 2 to team 3"));
    }

    @Test
    void reassign_aResolvedIncidentCannotBeMoved() {
        given(incident(5L, IncidentState.RESOLVED));

        assertThrows(ConflictException.class, () -> service.reassign(5L, 3L, engineer));
    }

    @Test
    void reassign_toAnUnknownTeamIsRejected() {
        given(incident(5L, IncidentState.NEW));
        when(assignmentClient.teams()).thenReturn(List.of(new TeamDto(2L, "Network", "n")));

        assertThrows(BadRequestException.class, () -> service.reassign(5L, 99L, engineer));
    }

    // ---------------------------------------------------- major incident link

    @Test
    void linkMajorIncident_storesTheLink() {
        Incident incident = incident(5L, IncidentState.IN_PROGRESS);
        given(incident);

        service.linkMajorIncident(5L, 40L, engineer);

        assertEquals(40L, incident.getMajorIncidentId());
        verify(auditService).record(eq(3L), eq("MAJOR_INCIDENT_LINKED"), eq("INCIDENT"), eq(5L), anyString());
    }

    @Test
    void linkMajorIncident_anIncidentHasAtMostOne() {
        Incident incident = incident(5L, IncidentState.IN_PROGRESS);
        incident.setMajorIncidentId(40L);
        given(incident);

        assertThrows(ConflictException.class, () -> service.linkMajorIncident(5L, 41L, engineer));
    }

    @Test
    void getInternal_hidesTheEnumBehindPlainText() {
        given(incident(5L, IncidentState.RESOLVED));

        assertEquals("RESOLVED", service.getInternal(5L).state());
    }
}
