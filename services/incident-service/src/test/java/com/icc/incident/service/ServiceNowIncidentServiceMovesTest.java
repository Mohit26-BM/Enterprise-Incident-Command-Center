package com.icc.incident.service;

import com.icc.common.error.BadRequestException;
import com.icc.common.error.ConflictException;
import com.icc.common.error.ForbiddenException;
import com.icc.common.error.NotFoundException;
import com.icc.incident.client.AssignmentClient.TeamDto;
import com.icc.incident.dto.HoldRequest;
import com.icc.incident.dto.IncidentResponse;
import com.icc.incident.dto.ReopenRequest;
import com.icc.incident.dto.ResolveRequest;
import com.icc.incident.entity.HoldReason;
import com.icc.incident.entity.IncidentState;
import com.icc.incident.itsm.IncidentStore.Transition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The moves of an incident that lives in ServiceNow. The setup is in ServiceNowIncidentServiceFixture. */
@ExtendWith(MockitoExtension.class)
class ServiceNowIncidentServiceMovesTest extends ServiceNowIncidentServiceFixture {

    // ------------------------------------------------------------------ the moves

    @Test
    void accept_putsTheEngineerOnIt_andMovesItToInProgress() {
        given(incident(IncidentState.NEW, null));

        IncidentResponse response = service.accept(5L, engineer);

        Transition move = moveSent();
        assertEquals(IncidentState.IN_PROGRESS, move.target());
        assertEquals("sn-sai", move.assigneeSn());
        assertEquals(IncidentState.IN_PROGRESS, response.state());
        verify(auditService).record(eq(3L), eq("INCIDENT_ACCEPTED"), eq("INCIDENT"), eq(5L), isNull());
    }

    @Test
    void aChangeMadeInIcc_isAnnouncedAtOnce_toTheOpenScreens() {
        given(incident(IncidentState.NEW, null));

        service.accept(5L, engineer);

        ArgumentCaptor<com.icc.incident.dto.IncidentChangedEvent> event = ArgumentCaptor.forClass(com.icc.incident.dto.IncidentChangedEvent.class);
        verify(events).publish(event.capture(), eq("sn-ananya"));
        assertEquals(5L, event.getValue().id());
        assertEquals("INC0010007", event.getValue().number());
        assertEquals("IN_PROGRESS", event.getValue().state());
    }

    @Test
    void accept_byAnEngineerOfAnotherTeam_isForbidden() {
        given(incident(IncidentState.NEW, null));

        assertThrows(ForbiddenException.class, () -> service.accept(5L, otherTeamEngineer));

        verify(store, never()).transition(anyString(), any());
    }

    @Test
    void accept_ofAnIncidentSomebodyHasAlreadyAccepted_isAConflict_andDoesNotTakeItOver() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));

        assertThrows(ConflictException.class, () -> service.accept(5L, engineer));

        verify(store, never()).transition(anyString(), any());
    }

    @Test
    void hold_waitingForTheCaller_needsAComment_thatTheCallerCanSee() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));
        assertThrows(BadRequestException.class, () -> service.hold(5L, new HoldRequest(HoldReason.AWAITING_CALLER, " "), engineer));
        verify(store, never()).transition(anyString(), any());

        service.hold(5L, new HoldRequest(HoldReason.AWAITING_CALLER, "Please send a screenshot"), engineer);

        Transition move = moveSent();
        assertEquals(IncidentState.ON_HOLD, move.target());
        assertEquals(HoldReason.AWAITING_CALLER, move.holdReason());
        assertEquals(false, move.commentIsWorkNote());
        assertEquals("Please send a screenshot", move.comment());
    }

    @Test
    void hold_forAnotherReason_keepsTheNoteInternal() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));

        service.hold(5L, new HoldRequest(HoldReason.AWAITING_VENDOR, "Waiting for the vendor ticket"), engineer);

        assertEquals(true, moveSent().commentIsWorkNote());
    }

    @Test
    void hold_onlyByTheEngineerWhoHasIt() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));

        assertThrows(ForbiddenException.class, () -> service.hold(5L, new HoldRequest(HoldReason.AWAITING_VENDOR, null), otherTeamEngineer));
    }

    @Test
    void resume_movesBackToInProgress() {
        given(incident(IncidentState.ON_HOLD, "sn-sai"));

        service.resume(5L, engineer);

        assertEquals(IncidentState.IN_PROGRESS, moveSent().target());
    }

    @Test
    void resolve_needsOneOfTheFixedCodes_andOnlyTheEngineerWhoAcceptedIt() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));
        assertThrows(ForbiddenException.class, () -> service.resolve(5L, new ResolveRequest("Solution provided", "x"), otherTeamEngineer));
        assertThrows(BadRequestException.class, () -> service.resolve(5L, new ResolveRequest("Fixed", "x"), engineer));
        verify(store, never()).transition(anyString(), any());

        service.resolve(5L, new ResolveRequest("Solution provided", " Replaced the profile "), engineer);

        Transition move = moveSent();
        assertEquals(IncidentState.RESOLVED, move.target());
        assertEquals("Solution provided", move.resolutionCode());
        assertEquals("Replaced the profile", move.resolutionNotes());
    }

    @Test
    void close_byAnEngineerOfTheOwningTeam_fromResolved() {
        given(incident(IncidentState.RESOLVED, "sn-sai"));

        service.close(5L, engineer);

        assertEquals(IncidentState.CLOSED, moveSent().target());
    }

    @Test
    void close_ofAnIncidentThatIsNotResolved_isAConflict() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));

        assertThrows(ConflictException.class, () -> service.close(5L, engineer));
    }

    @Test
    void cancel_byTheOwningTeam_onlyWhileOpen() {
        given(incident(IncidentState.NEW, null));
        service.cancel(5L, engineer);
        assertEquals(IncidentState.CANCELLED, moveSent().target());
    }

    @Test
    void cancel_ofAFinishedIncident_isAConflict_andOfAnotherTeamsIncidentForbidden() {
        given(incident(IncidentState.RESOLVED, "sn-sai"));
        assertThrows(ConflictException.class, () -> service.cancel(5L, engineer));

        given(incident(IncidentState.NEW, null));
        assertThrows(ForbiddenException.class, () -> service.cancel(5L, otherTeamEngineer));
    }

    @Test
    void reopen_goesBackToTheEngineerWhoHadIt_withTheReasonAsAComment() {
        given(incident(IncidentState.RESOLVED, "sn-sai"));

        service.reopen(5L, new ReopenRequest(" It came back "), employee);

        Transition move = moveSent();
        assertEquals(IncidentState.IN_PROGRESS, move.target());
        assertEquals("Reopened: It came back", move.comment());
        assertEquals("Ananya Iyer", move.commentAuthor());
        assertEquals(false, move.commentIsWorkNote());
        assertNull(move.assigneeSn(), "the engineer who had it keeps it");
    }

    @Test
    void reopen_ofAnIncidentNobodyHad_goesBackToNew_withNobodyAssigned() {
        given(incident(IncidentState.RESOLVED, null));

        service.reopen(5L, new ReopenRequest("Wrong fix"), engineer);

        Transition move = moveSent();
        assertEquals(IncidentState.NEW, move.target());
        assertEquals("", move.assigneeSn());
    }

    @Test
    void reopen_ofAClosedIncident_isRefused_closedIsFinal() {
        given(incident(IncidentState.CLOSED, "sn-sai"));

        ConflictException e = assertThrows(ConflictException.class, () -> service.reopen(5L, new ReopenRequest("x"), engineer));

        assertTrue(e.getMessage().contains("final"));
        verify(store, never()).transition(anyString(), any());
    }

    @Test
    void reopen_byAnotherEmployee_isNotFound_andByAnEngineerOfAnotherTeam_isForbidden() {
        given(incident(IncidentState.RESOLVED, "sn-sai"));

        assertThrows(NotFoundException.class, () -> service.reopen(5L, new ReopenRequest("x"), otherEmployee));
        assertThrows(ForbiddenException.class, () -> service.reopen(5L, new ReopenRequest("x"), otherTeamEngineer));
    }

    @Test
    void reassign_sendsTheNewTeam_andTheTeamMustExist() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));
        when(assignmentClient.teams()).thenReturn(List.of(new TeamDto(2L, "Network", "n"), new TeamDto(3L, "Database", "d")));
        when(store.reassign("s1", "Database")).thenReturn(incident(IncidentState.NEW, null));

        IncidentResponse response = service.reassign(5L, 3L, engineer);

        assertEquals(IncidentState.NEW, response.state());
        assertThrows(BadRequestException.class, () -> service.reassign(5L, 99L, engineer));
    }
}
