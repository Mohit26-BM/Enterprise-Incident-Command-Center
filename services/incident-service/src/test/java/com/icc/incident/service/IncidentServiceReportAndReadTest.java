package com.icc.incident.service;

import com.icc.common.error.BadRequestException;
import com.icc.common.error.ForbiddenException;
import com.icc.common.error.NotFoundException;
import com.icc.common.jwt.JwtClaims;
import com.icc.common.jwt.Role;
import com.icc.common.page.PageResponse;
import com.icc.incident.client.AssignmentClient.ResolveResponse;
import com.icc.incident.dto.CreateIncidentRequest;
import com.icc.incident.dto.IncidentDetailResponse;
import com.icc.incident.dto.IncidentResponse;
import com.icc.incident.entity.CommentType;
import com.icc.incident.entity.Incident;
import com.icc.incident.entity.IncidentComment;
import com.icc.incident.entity.IncidentState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reporting, listing and reading an incident (local store). The setup is in IncidentServiceFixture. */
@ExtendWith(MockitoExtension.class)
class IncidentServiceReportAndReadTest extends IncidentServiceFixture {

    // ---------------------------------------------------------------- create

    @Test
    void create_calculatesPriority_routesToTheTeam_andNumbersTheIncident() {
        when(assignmentClient.resolve("Network")).thenReturn(new ResolveResponse(2L));
        when(incidentDao.save(any(Incident.class))).thenAnswer(invocation -> {
            Incident saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 12L);
            return saved;
        });

        IncidentResponse response = service.create(
                new CreateIncidentRequest("  Switch down ", "Core switch is down", "network", null, 1, 1), employee);

        assertEquals("INC0000012", response.number());
        assertEquals(1, response.priority());
        assertEquals("Network", response.category());
        assertEquals(2L, response.assignedTeamId());
        assertEquals(6L, response.reporterId());
        assertEquals(IncidentState.NEW, response.state());
        assertEquals("Switch down", response.shortDescription());
        verify(auditService).record(eq(6L), eq("INCIDENT_CREATED"), eq("INCIDENT"), eq(12L), anyString());
    }

    @Test
    void create_withAnUnknownCategory_isRejected_andNothingIsSaved() {
        assertThrows(BadRequestException.class, () -> service.create(
                new CreateIncidentRequest("x", "y", "Printing", null, 2, 2), employee));

        verify(incidentDao, never()).save(any());
    }

    @Test
    void create_whenNoTeamHandlesTheCategory_isRejected() {
        when(assignmentClient.resolve("Other")).thenThrow(feignNotFound());

        assertThrows(BadRequestException.class, () -> service.create(
                new CreateIncidentRequest("x", "y", "Other", null, 2, 2), employee));

        verify(incidentDao, never()).save(any());
    }

    // ------------------------------------------------------------------ list

    @Test
    void list_anEmployeeCannotAskForAllIncidents() {
        assertThrows(ForbiddenException.class, () -> service.list("all", null, null, 0, 20, employee));
        assertThrows(ForbiddenException.class, () -> service.list("assigned", null, null, 0, 20, employee));
    }

    @Test
    void list_anUnknownScopeOrStateIsRejected() {
        assertThrows(BadRequestException.class, () -> service.list("everything", null, null, 0, 20, engineer));
        assertThrows(BadRequestException.class, () -> service.list("mine", "BROKEN", null, 0, 20, engineer));
    }

    @Test
    @SuppressWarnings("unchecked")
    void list_returnsAPageOfIncidents() {
        when(incidentDao.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(incident(5L, IncidentState.NEW))));

        PageResponse<IncidentResponse> page = service.list("assigned", "new", "switch", 0, 20, engineer);

        assertEquals(1, page.total());
        assertEquals("INC0000005", page.items().get(0).number());
    }

    // ------------------------------------------------------------------- get

    @Test
    void get_anEmployeeCannotSeeSomeoneElsesIncident() {
        given(incident(5L, IncidentState.NEW));
        JwtClaims other = new JwtClaims(7L, "employee2", Role.EMPLOYEE, null);

        assertThrows(NotFoundException.class, () -> service.get(5L, other));
    }

    @Test
    void get_anEmployeeSeesCommentsButNeverWorkNotes() {
        given(incident(5L, IncidentState.IN_PROGRESS));
        when(commentDao.findByIncidentIdAndTypeOrderByIdAsc(5L, CommentType.COMMENT))
                .thenReturn(List.of(new IncidentComment(5L, CommentType.COMMENT, "Hello", 6L)));

        IncidentDetailResponse detail = service.get(5L, employee);

        assertEquals(1, detail.comments().size());
        verify(commentDao, never()).findByIncidentIdOrderByIdAsc(anyLong());
    }

    @Test
    void get_anEngineerSeesEverything() {
        given(incident(5L, IncidentState.IN_PROGRESS));
        when(commentDao.findByIncidentIdOrderByIdAsc(5L)).thenReturn(List.of(
                new IncidentComment(5L, CommentType.COMMENT, "Hello", 6L),
                new IncidentComment(5L, CommentType.WORK_NOTE, "Checking the cable", 3L)));

        IncidentDetailResponse detail = service.get(5L, engineer);

        assertEquals(2, detail.comments().size());
    }

    @Test
    void get_unknownIncident_isNotFound() {
        when(incidentDao.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(99L, engineer));
    }
}
