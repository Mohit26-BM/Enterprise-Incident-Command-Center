package com.icc.rca.service;

import com.icc.common.error.BadRequestException;
import com.icc.common.error.ConflictException;
import com.icc.common.error.NotFoundException;
import com.icc.common.page.PageResponse;
import com.icc.rca.dto.CreateProblemRequest;
import com.icc.rca.dto.ProblemDetailResponse;
import com.icc.rca.dto.ProblemResponse;
import com.icc.rca.entity.CorrectiveAction;
import com.icc.rca.entity.ProblemAction;
import com.icc.rca.entity.ProblemIncident;
import com.icc.rca.entity.ProblemRef;
import com.icc.rca.entity.ProblemStatus;
import com.icc.common.error.ServiceNowUnavailableException;
import com.icc.rca.itsm.ProblemStore;
import com.icc.rca.itsm.ProblemStore.NewProblem;
import com.icc.servicenow.ServiceNowException;
import com.icc.servicenow.ServiceNowException.Kind;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Creating, listing and reading problems, and what ServiceNow says. The setup is in ProblemServiceFixture. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProblemServiceCreateAndReadTest extends ProblemServiceFixture {

    // ------------------------------------------------------------------ create, list, get

    @Test
    void create_sendsTheCallerAsOpener_andKeepsICCsOwnDataOnTheKey() {
        ProblemRef newKey = ref(9L, "p9", "PRB0040030");
        when(store.create(any())).thenReturn(record("p9", ProblemStatus.ASSESS));
        org.mockito.Mockito.doReturn(newKey).when(refs).forRecord(any());
        when(store.availableActions("p9")).thenReturn(List.of(ProblemAction.CONFIRM));

        ProblemResponse response = service.create(new CreateProblemRequest("Database out of memory", " It was down ", List.of(4L, 4L, 5L), 24L, 1, 2, 3L), admin);

        ArgumentCaptor<NewProblem> sent = ArgumentCaptor.forClass(NewProblem.class);
        verify(store).create(sent.capture());
        assertEquals("sn-sai", sent.getValue().assignedToSn());
        assertEquals("sn-vinod", sent.getValue().openedBySn());
        assertEquals("It was down", sent.getValue().description());
        assertEquals(24L, newKey.getMajorIncidentId());
        verify(refs).save(newKey);
        verify(linkDao, org.mockito.Mockito.times(2)).save(any(ProblemIncident.class));
        verify(auditService).record(eq(1L), eq("PROBLEM_CREATED"), eq("PROBLEM"), eq(9L), any());
        assertEquals(9L, response.id());
        assertEquals(List.of(ProblemAction.CONFIRM), response.availableActions());
    }

    @Test
    void create_withAnIncidentThatDoesNotExist_isNotFound_andNothingIsCreatedInServiceNow() {
        when(incidentClient.get(99L)).thenThrow(mock(FeignException.NotFound.class));

        assertThrows(NotFoundException.class,
                () -> service.create(new CreateProblemRequest("t", "d", List.of(99L), null, null, null, null), admin));
        verify(store, never()).create(any());
    }

    @Test
    void list_answersWithICCIds_andWithoutTheButtonsOfEachProblem() {
        when(store.list(any(), eq(0), eq(20))).thenReturn(new ProblemStore.PageResult(List.of(record("p7", ProblemStatus.NEW)), 41));
        when(refs.forRecords(any())).thenReturn(Map.of("p7", ref(7L, "p7", "PRB0040020")));
        when(people.idsOf(anyList())).thenReturn(Map.of("sn-sai", 3L, "sn-vinod", 1L));

        PageResponse<ProblemResponse> page = service.list("new", 0, 20);

        assertEquals(41, page.total());
        ProblemResponse first = page.items().get(0);
        assertEquals(7L, first.id());
        assertEquals(3L, first.assignedToId());
        assertEquals(1L, first.createdById());
        assertEquals(List.of(), first.availableActions());
        verify(store, never()).availableActions(any());
    }

    @Test
    void list_withAnUnknownStatus_isABadRequest() {
        assertThrows(BadRequestException.class, () -> service.list("sleeping", 0, 20));
    }

    @Test
    void get_returnsTheProblemFromServiceNow_withItsIncidentsAndCorrectiveActions() {
        when(linkDao.findByKeyProblemId(7L)).thenReturn(List.of(new ProblemIncident(7L, 9L), new ProblemIncident(7L, 4L)));
        when(actionDao.findByProblemIdOrderByIdAsc(7L))
                .thenReturn(List.of(new CorrectiveAction(7L, "Add memory", 3L, LocalDate.now().plusDays(3))));

        ProblemDetailResponse detail = service.get(7L);

        assertEquals("PRB0040020", detail.problem().number());
        assertEquals("Memory leak", detail.problem().rootCause());
        assertEquals(List.of(4L, 9L), detail.incidentIds());
        assertEquals(1, detail.actions().size());
        assertEquals(List.of(ProblemAction.FIX), detail.problem().availableActions());
    }

    @Test
    void aProblemThatServiceNowNoLongerHas_isNotFound() {
        when(store.find("p7")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(7L));
    }

    // ------------------------------------------------------------------ what ServiceNow says

    @Test
    void whenServiceNowRefusesAButton_theReasonComesBackAsAConflict() {
        when(store.press(eq("p7"), eq(ProblemAction.CONFIRM), any()))
                .thenThrow(new ServiceNowException(Kind.RULE_REFUSED, 400, "CONFIRM is not allowed in New", null));

        ConflictException e = assertThrows(ConflictException.class, () -> service.confirm(7L, admin));

        assertEquals("CONFIRM is not allowed in New", e.getMessage());
        verify(auditService, never()).record(any(), any(), any(), any(), any());
    }

    @Test
    void whenServiceNowDoesNotAnswer_itIsA503() {
        when(store.find("p7")).thenThrow(new ServiceNowException(Kind.UNREACHABLE, 0, "timeout", null));

        assertThrows(ServiceNowUnavailableException.class, () -> service.get(7L));
    }

    @Test
    void aButton_isPressedInServiceNow_andTheAuditLineSaysFromAndTo() {
        when(store.press(eq("p7"), eq(ProblemAction.CONFIRM), any())).thenReturn(record("p7", ProblemStatus.ROOT_CAUSE_ANALYSIS));

        service.confirm(7L, admin);

        verify(auditService).record(eq(1L), eq("PROBLEM_CONFIRM"), eq("PROBLEM"), eq(7L), eq("ROOT_CAUSE_ANALYSIS to ROOT_CAUSE_ANALYSIS"));
    }
}
