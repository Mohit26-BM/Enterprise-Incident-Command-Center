package com.icc.incident.service;

import com.icc.common.error.ConflictException;
import com.icc.common.error.ForbiddenException;
import com.icc.incident.dto.AddCommentRequest;
import com.icc.incident.dto.IncidentResponse;
import com.icc.incident.dto.UpdateIncidentRequest;
import com.icc.incident.entity.CommentType;
import com.icc.incident.entity.IncidentState;
import com.icc.common.error.ServiceNowUnavailableException;
import com.icc.incident.itsm.IncidentStore.CommentRecord;
import com.icc.incident.itsm.IncidentStore.IncidentEdit;
import com.icc.servicenow.ServiceNowException;
import com.icc.servicenow.ServiceNowException.Kind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Editing, commenting, and what happens when ServiceNow says no or does not answer. The setup is in ServiceNowIncidentServiceFixture. */
@ExtendWith(MockitoExtension.class)
class ServiceNowIncidentServiceEditAndErrorsTest extends ServiceNowIncidentServiceFixture {

    // ------------------------------------------------------------------ edit and comment

    @Test
    void update_ofAnIncidentThatIsNotOpen_isRefused() {
        given(incident(IncidentState.RESOLVED, "sn-sai"));

        assertThrows(ConflictException.class, () -> service.update(5L, new UpdateIncidentRequest(null, null, 1, null, null), engineer));

        verify(store, never()).edit(anyString(), any());
    }

    @Test
    void update_sendsOnlyWhatChanged_andAnOldSubcategoryThatNoLongerFitsIsCleared() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));
        when(store.edit(eq("s1"), any(IncidentEdit.class))).thenReturn(incident(IncidentState.IN_PROGRESS, "sn-sai"));

        service.update(5L, new UpdateIncidentRequest("Hardware", null, 1, null, " New text "), engineer);

        ArgumentCaptor<IncidentEdit> edit = ArgumentCaptor.forClass(IncidentEdit.class);
        verify(store).edit(eq("s1"), edit.capture());
        assertEquals("Hardware", edit.getValue().category());
        assertEquals("", edit.getValue().subcategory(), "VPN does not belong to Hardware, so it is cleared");
        assertEquals(1, edit.getValue().impact());
        assertNull(edit.getValue().urgency());
        assertEquals("New text", edit.getValue().description());
    }

    @Test
    void addComment_onAClosedIncident_isRejected_closedIsFinal() {
        given(incident(IncidentState.CLOSED, "sn-sai"));

        assertThrows(ConflictException.class, () -> service.addComment(5L, new AddCommentRequest(CommentType.COMMENT, "late"), engineer));

        verify(store, never()).addComment(anyString(), any(), anyBoolean(), anyString());
    }

    private static boolean anyBoolean() {
        return org.mockito.ArgumentMatchers.anyBoolean();
    }

    @Test
    void addComment_byAnEmployee_asAWorkNote_isForbidden() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));

        assertThrows(ForbiddenException.class, () -> service.addComment(5L, new AddCommentRequest(CommentType.WORK_NOTE, "x"), employee));
    }

    @Test
    void addComment_isWrittenWithTheNameOfThePerson() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));
        when(store.comments("s1")).thenReturn(List.of(new CommentRecord(LocalDateTime.now(), "Sai Vivek", true, "Replacing the cable")));

        var response = service.addComment(5L, new AddCommentRequest(CommentType.WORK_NOTE, " Replacing the cable "), engineer);

        verify(store).addComment("s1", "Sai Vivek", true, "Replacing the cable");
        assertEquals("Replacing the cable", response.body());
        assertEquals(3L, response.authorId());
    }

    // ------------------------------------------------------------------ when ServiceNow says no, or does not answer

    @Test
    void aRefusalOfServiceNow_isAConflict_withTheReasonOfTheRule() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));
        when(store.transition(eq("s1"), any())).thenThrow(new ServiceNowException(Kind.RULE_REFUSED, 403, "Only a New, In Progress or On Hold incident can be cancelled.", null));

        ConflictException e = assertThrows(ConflictException.class, () -> service.cancel(5L, engineer));

        assertEquals("Only a New, In Progress or On Hold incident can be cancelled.", e.getMessage());
    }

    @Test
    void whenServiceNowDoesNotAnswer_theAnswerIsServiceUnavailable() {
        when(store.find("s1")).thenThrow(new ServiceNowException(Kind.UNREACHABLE, 0, "asleep", null));

        assertThrows(ServiceNowUnavailableException.class, () -> service.get(5L, admin));
    }

    @Test
    void whenTheIntegrationUserIsRefused_itIsServiceUnavailable_notAWrongPasswordOfThePerson() {
        when(store.find("s1")).thenThrow(new ServiceNowException(Kind.UNAUTHORIZED, 401, "refused", null));

        assertThrows(ServiceNowUnavailableException.class, () -> service.get(5L, admin));
    }

    @Test
    void usingAMapForTheIds_isNotNeededWhenNobodyIsAssigned() {
        given(incident(IncidentState.NEW, null));
        when(people.userIds(any())).thenReturn(new HashMap<>(Map.of("sn-ananya", 6L)));

        IncidentResponse response = service.get(5L, admin).incident();

        assertNull(response.assignedToId());
        assertEquals(6L, response.reporterId());
    }
}
