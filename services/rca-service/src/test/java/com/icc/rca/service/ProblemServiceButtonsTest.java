package com.icc.rca.service;

import com.icc.common.error.BadRequestException;
import com.icc.common.error.ConflictException;
import com.icc.rca.client.IncidentClient;
import com.icc.rca.dto.AcceptRiskRequest;
import com.icc.rca.dto.AssessRequest;
import com.icc.rca.dto.CancelRequest;
import com.icc.rca.dto.FixRequest;
import com.icc.rca.dto.MarkDuplicateRequest;
import com.icc.rca.dto.ProblemResponse;
import com.icc.rca.entity.ActionStatus;
import com.icc.rca.entity.CorrectiveAction;
import com.icc.rca.entity.ProblemAction;
import com.icc.rca.entity.ProblemIncident;
import com.icc.rca.entity.ProblemRef;
import com.icc.rca.entity.ProblemStatus;
import com.icc.rca.entity.ResolutionCode;
import com.icc.rca.itsm.ProblemRecord;
import com.icc.rca.itsm.ProblemStore.ActionData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The nine buttons of a problem. The setup is in ProblemServiceFixture. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProblemServiceButtonsTest extends ProblemServiceFixture {

    // ------------------------------------------------------------------ the buttons with something to send

    @Test
    void assess_withoutAnAssigneeAnywhere_isRefusedBeforeServiceNowIsAsked() {
        ProblemRecord unassigned = new ProblemRecord("p7", "PRB0040020", "t", "d", ProblemStatus.NEW, 3, 3, 5, null, null, null, null, false, null, null,
                null, 0, LocalDateTime.now(), LocalDateTime.now(), null, null, null);
        when(store.find("p7")).thenReturn(Optional.of(unassigned));

        assertThrows(ConflictException.class, () -> service.assess(7L, new AssessRequest(null), admin));
        verify(store, never()).press(any(), any(), any());
    }

    @Test
    void assess_sendsTheServiceNowIdOfTheAssignee() {
        when(store.press(eq("p7"), eq(ProblemAction.ASSESS), any())).thenReturn(record("p7", ProblemStatus.ASSESS));

        service.assess(7L, new AssessRequest(3L), admin);

        ArgumentCaptor<ActionData> data = ArgumentCaptor.forClass(ActionData.class);
        verify(store).press(eq("p7"), eq(ProblemAction.ASSESS), data.capture());
        assertEquals("sn-sai", data.getValue().assignedToSn());
    }

    @Test
    void fix_needsBothNotes_andKeepsTheCategoryOnTheKey() {
        assertThrows(BadRequestException.class, () -> service.fix(7L, new FixRequest(" ", "Add memory", null, null), admin));
        verify(store, never()).press(any(), any(), any());

        when(store.press(eq("p7"), eq(ProblemAction.FIX), any())).thenReturn(record("p7", ProblemStatus.FIX_IN_PROGRESS));
        ProblemResponse response = service.fix(7L, new FixRequest("Memory leak", "Add memory", "Capacity", "Restart"), admin);

        assertEquals("Capacity", response.rootCauseCategory());
        verify(refs).save(any(ProblemRef.class));
    }

    @Test
    void cancel_needsAReason_andSendsIt() {
        assertThrows(BadRequestException.class, () -> service.cancel(7L, new CancelRequest("  "), admin));
        assertThrows(BadRequestException.class, () -> service.cancel(7L, null, admin));
        verify(store, never()).press(any(), any(), any());

        when(store.press(eq("p7"), eq(ProblemAction.CANCEL), any())).thenReturn(closed(ResolutionCode.CANCELED));
        service.cancel(7L, new CancelRequest("Raised by mistake"), admin);

        ArgumentCaptor<ActionData> data = ArgumentCaptor.forClass(ActionData.class);
        verify(store).press(eq("p7"), eq(ProblemAction.CANCEL), data.capture());
        assertEquals("Raised by mistake", data.getValue().reason());
    }

    @Test
    void whenAProblemEnds_theIncidentsItCoversAreTold_andAFailureDoesNotStopTheClosing() {
        when(linkDao.findByKeyProblemId(7L)).thenReturn(List.of(new ProblemIncident(7L, 4L), new ProblemIncident(7L, 5L)));
        when(incidentClient.problemClosed(eq(4L), any())).thenReturn(null);
        when(incidentClient.problemClosed(eq(5L), any())).thenThrow(new RuntimeException("incident service is down"));
        when(store.press(eq("p7"), eq(ProblemAction.CANCEL), any())).thenReturn(closed(ResolutionCode.CANCELED));

        service.cancel(7L, new CancelRequest("Raised by mistake"), admin);

        ArgumentCaptor<IncidentClient.ProblemClosedBody> body = ArgumentCaptor.forClass(IncidentClient.ProblemClosedBody.class);
        verify(incidentClient).problemClosed(eq(4L), body.capture());
        assertEquals("PRB0040020", body.getValue().problemNumber());
        assertEquals("why", body.getValue().closeNotes());
        verify(auditService).record(eq(1L), eq("PROBLEM_CANCEL"), eq("PROBLEM"), eq(7L), org.mockito.ArgumentMatchers.contains("1 incident(s) told, 1 failed"));
    }

    @Test
    void aDuplicate_doesNotTellItsIncidents() {
        ProblemRef originalKey = ref(8L, "p8", "PRB0040021");
        when(refs.byId(8L)).thenReturn(originalKey);
        when(store.find("p8")).thenReturn(Optional.of(record("p8", ProblemStatus.ASSESS)));
        when(linkDao.findByKeyProblemId(7L)).thenReturn(List.of(new ProblemIncident(7L, 4L)));
        when(store.press(eq("p7"), eq(ProblemAction.MARK_DUPLICATE), any())).thenReturn(closed(ResolutionCode.DUPLICATE));

        service.markDuplicate(7L, new MarkDuplicateRequest(8L), admin);

        verify(incidentClient, never()).problemClosed(any(), any());
    }

    @Test
    void whenAProblemEnds_itsOpenCorrectiveActionsAreMarkedDone() {
        CorrectiveAction open = new CorrectiveAction(7L, "Add memory", 3L, LocalDate.now().plusDays(3));
        when(actionDao.findByProblemIdOrderByIdAsc(7L)).thenReturn(List.of(open));
        when(store.press(eq("p7"), eq(ProblemAction.CANCEL), any())).thenReturn(closed(ResolutionCode.CANCELED));

        service.cancel(7L, new CancelRequest("Raised by mistake"), admin);

        assertEquals(ActionStatus.DONE, open.getStatus());
        verify(actionDao).save(open);
    }

    @Test
    void acceptRisk_needsAReason_andTheWorkaroundWhenItWasApplied() {
        assertThrows(BadRequestException.class, () -> service.acceptRisk(7L, new AcceptRiskRequest(false, null, " "), admin));
        verify(store, never()).press(any(), any(), any());

        ProblemRecord noWorkaround = new ProblemRecord("p7", "PRB0040020", "t", "d", ProblemStatus.ROOT_CAUSE_ANALYSIS, 3, 3, 5, "sn-sai", "c", null,
                null, false, null, null, null, 0, LocalDateTime.now(), LocalDateTime.now(), null, null, null);
        when(store.find("p7")).thenReturn(Optional.of(noWorkaround));
        assertThrows(ConflictException.class, () -> service.acceptRisk(7L, new AcceptRiskRequest(true, null, "Too costly"), admin));

        when(store.press(eq("p7"), eq(ProblemAction.ACCEPT_RISK), any())).thenReturn(closed(ResolutionCode.RISK_ACCEPTED));
        service.acceptRisk(7L, new AcceptRiskRequest(true, "Reboot weekly", "Too costly"), admin);

        ArgumentCaptor<ActionData> data = ArgumentCaptor.forClass(ActionData.class);
        verify(store).press(eq("p7"), eq(ProblemAction.ACCEPT_RISK), data.capture());
        assertEquals("Too costly", data.getValue().reason());
        assertEquals("Reboot weekly", data.getValue().workaround());
        assertEquals(Boolean.TRUE, data.getValue().workaroundApplied());
    }

    @Test
    void markDuplicate_checksTheOriginal_thenLinksTheIncidentsToIt() {
        assertThrows(BadRequestException.class, () -> service.markDuplicate(7L, new MarkDuplicateRequest(7L), admin));

        ProblemRef originalKey = ref(8L, "p8", "PRB0040021");
        when(refs.byId(8L)).thenReturn(originalKey);
        when(store.find("p8")).thenReturn(Optional.of(closed(ResolutionCode.DUPLICATE)));
        assertThrows(ConflictException.class, () -> service.markDuplicate(7L, new MarkDuplicateRequest(8L), admin));
        verify(store, never()).press(any(), any(), any());

        when(store.find("p8")).thenReturn(Optional.of(record("p8", ProblemStatus.ASSESS)));
        when(store.press(eq("p7"), eq(ProblemAction.MARK_DUPLICATE), any())).thenReturn(closed(ResolutionCode.DUPLICATE));

        when(linkDao.findByKeyProblemId(8L)).thenReturn(List.of(new ProblemIncident(8L, 4L)));
        when(linkDao.findByKeyProblemId(7L)).thenReturn(List.of(new ProblemIncident(7L, 4L), new ProblemIncident(7L, 9L)));

        service.markDuplicate(7L, new MarkDuplicateRequest(8L), admin);

        ArgumentCaptor<ActionData> data = ArgumentCaptor.forClass(ActionData.class);
        verify(store).press(eq("p7"), eq(ProblemAction.MARK_DUPLICATE), data.capture());
        assertEquals("p8", data.getValue().duplicateOfSn());
        ArgumentCaptor<ProblemIncident> linked = ArgumentCaptor.forClass(ProblemIncident.class);
        verify(linkDao).save(linked.capture());
        assertEquals(9L, linked.getValue().getKey().incidentId());
        assertEquals(8L, linked.getValue().getKey().problemId());
    }
}
