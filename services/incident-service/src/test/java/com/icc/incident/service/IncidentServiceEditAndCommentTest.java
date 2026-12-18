package com.icc.incident.service;

import com.icc.common.error.ConflictException;
import com.icc.common.error.ForbiddenException;
import com.icc.common.error.NotFoundException;
import com.icc.common.jwt.JwtClaims;
import com.icc.common.jwt.Role;
import com.icc.incident.dto.AddCommentRequest;
import com.icc.incident.dto.CommentResponse;
import com.icc.incident.dto.IncidentResponse;
import com.icc.incident.dto.UpdateIncidentRequest;
import com.icc.incident.entity.CommentType;
import com.icc.incident.entity.Incident;
import com.icc.incident.entity.IncidentComment;
import com.icc.incident.entity.IncidentState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Editing an incident and commenting on it (local store). The setup is in IncidentServiceFixture. */
@ExtendWith(MockitoExtension.class)
class IncidentServiceEditAndCommentTest extends IncidentServiceFixture {

    // ---------------------------------------------------------------- update

    @Test
    void update_recalculatesThePriority_neverTakesItFromTheClient() {
        Incident incident = incident(5L, IncidentState.NEW);
        given(incident);

        IncidentResponse response = service.update(5L, new UpdateIncidentRequest(null, null, 1, 1, null), engineer);

        assertEquals(1, response.priority());
        assertEquals(1, incident.getImpact());
        verify(auditService).record(eq(3L), eq("INCIDENT_UPDATED"), eq("INCIDENT"), eq(5L), anyString());
    }

    @Test
    void update_onlyChangesTheFieldsThatAreSent() {
        Incident incident = incident(5L, IncidentState.NEW);
        given(incident);

        service.update(5L, new UpdateIncidentRequest("Database", null, null, null, null), admin);

        assertEquals("Database", incident.getCategory());
        assertEquals(2, incident.getImpact());
        assertEquals("The core switch is down", incident.getDescription());
    }

    @Test
    void update_aResolvedIncidentCannotBeEdited() {
        given(incident(5L, IncidentState.RESOLVED));

        assertThrows(ConflictException.class,
                () -> service.update(5L, new UpdateIncidentRequest(null, null, 1, null, null), engineer));
    }

    // --------------------------------------------------------------- comment

    @Test
    void addComment_anEmployeeCannotWriteAWorkNote() {
        given(incident(5L, IncidentState.NEW));

        assertThrows(ForbiddenException.class,
                () -> service.addComment(5L, new AddCommentRequest(CommentType.WORK_NOTE, "secret"), employee));
        verify(commentDao, never()).save(any());
    }

    @Test
    void addComment_anEmployeeCannotCommentOnSomeoneElsesIncident() {
        given(incident(5L, IncidentState.NEW));
        JwtClaims other = new JwtClaims(7L, "employee2", Role.EMPLOYEE, null);

        assertThrows(NotFoundException.class,
                () -> service.addComment(5L, new AddCommentRequest(CommentType.COMMENT, "hi"), other));
    }

    @Test
    void addComment_anEngineerCanWriteAWorkNote() {
        given(incident(5L, IncidentState.IN_PROGRESS));
        when(commentDao.save(any(IncidentComment.class))).thenAnswer(i -> i.getArgument(0));

        CommentResponse response = service.addComment(5L,
                new AddCommentRequest(CommentType.WORK_NOTE, " Replacing the cable "), engineer);

        assertEquals(CommentType.WORK_NOTE, response.type());
        assertEquals("Replacing the cable", response.body());
        assertEquals(3L, response.authorId());
    }

    @Test
    void addComment_onAClosedIncident_isRejected_closedIsFinal() {
        given(incident(5L, IncidentState.CLOSED));

        assertThrows(ConflictException.class,
                () -> service.addComment(5L, new AddCommentRequest(CommentType.COMMENT, "still broken"), engineer));
    }

    @Test
    void addComment_onAResolvedIncident_isAllowed_soItCanBeFollowedUpAndReopened() {
        given(incident(5L, IncidentState.RESOLVED));
        when(commentDao.save(any(IncidentComment.class))).thenAnswer(i -> i.getArgument(0));

        CommentResponse response = service.addComment(5L, new AddCommentRequest(CommentType.COMMENT, "still broken"), engineer);

        assertEquals("still broken", response.body());
    }

    @Test
    void addComment_onACancelledIncident_isRejected() {
        given(incident(5L, IncidentState.CANCELLED));

        assertThrows(ConflictException.class,
                () -> service.addComment(5L, new AddCommentRequest(CommentType.COMMENT, "hi"), engineer));
    }
}
