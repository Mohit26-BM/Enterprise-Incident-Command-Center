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
import com.icc.incident.entity.IncidentState;
import com.icc.incident.itsm.IncidentRecord;
import com.icc.incident.itsm.IncidentStore.CommentRecord;
import com.icc.incident.itsm.IncidentStore.Filter;
import com.icc.incident.itsm.IncidentStore.NewIncident;
import com.icc.incident.itsm.IncidentStore.PageResult;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reporting, listing and reading an incident that lives in ServiceNow. The setup is in ServiceNowIncidentServiceFixture. */
@ExtendWith(MockitoExtension.class)
class ServiceNowIncidentServiceReadTest extends ServiceNowIncidentServiceFixture {

    // ------------------------------------------------------------------ report

    @Test
    void create_routesTheReportToTheTeamOfItsCategory_andWritesItToServiceNow() {
        when(assignmentClient.resolve("Network")).thenReturn(new ResolveResponse(2L));
        IncidentRecord created = incident(IncidentState.NEW, null);
        when(store.create(any(NewIncident.class))).thenReturn(created);
        when(refs.forRecord(created)).thenReturn(ref(5L, "s1", "INC0010007"));

        IncidentResponse response = service.create(new CreateIncidentRequest(" VPN keeps dropping ", " It drops ", "Network", "VPN", 3, 3), employee);

        ArgumentCaptor<NewIncident> sent = ArgumentCaptor.forClass(NewIncident.class);
        verify(store).create(sent.capture());
        assertEquals("VPN keeps dropping", sent.getValue().shortDescription());
        assertEquals("sn-ananya", sent.getValue().callerSn());
        assertEquals("Network", sent.getValue().teamName());
        assertEquals(5L, response.id());
        assertEquals("INC0010007", response.number(), "the number is ServiceNow's");
        assertEquals(4, response.priority(), "the priority is ServiceNow's");
        assertEquals(6L, response.reporterId());
        assertEquals(2L, response.assignedTeamId());
        verify(auditService).record(eq(6L), eq("INCIDENT_CREATED"), eq("INCIDENT"), eq(5L), anyString());
    }

    @Test
    void create_withALoginNotLinkedToServiceNow_isForbidden_andNothingIsWritten() {
        JwtClaims noSn = new JwtClaims(6L, "ananya@icc.com", Role.EMPLOYEE, null);

        assertThrows(ForbiddenException.class, () -> service.create(new CreateIncidentRequest("a", "b", "Network", "VPN", 3, 3), noSn));

        verify(store, never()).create(any());
    }

    @Test
    void create_withAnUnknownCategory_isRejected() {
        assertThrows(BadRequestException.class, () -> service.create(new CreateIncidentRequest("a", "b", "Cafeteria", null, 3, 3), employee));

        verify(store, never()).create(any());
    }

    @Test
    void create_whenNoTeamHandlesTheCategory_isRejected() {
        FeignException.NotFound notFound = new FeignException.NotFound("no", Request.create(Request.HttpMethod.GET, "/x", Map.of(), null, StandardCharsets.UTF_8, null), null, null);
        when(assignmentClient.resolve("Network")).thenThrow(notFound);

        assertThrows(BadRequestException.class, () -> service.create(new CreateIncidentRequest("a", "b", "Network", "VPN", 3, 3), employee));
    }

    // ------------------------------------------------------------------ lists and reading

    @Test
    void list_anEmployeeMayOnlyListTheirOwn() {
        assertThrows(ForbiddenException.class, () -> service.list("all", null, null, 0, 20, employee));
        assertThrows(ForbiddenException.class, () -> service.list("assigned", null, null, 0, 20, employee));
    }

    @Test
    void list_mine_asksServiceNowForTheCallersIncidents_andKeepsTheTotal() {
        IncidentRecord one = incident(IncidentState.NEW, null);
        when(store.list(any(Filter.class), eq(0), eq(20))).thenReturn(new PageResult(List.of(one), 41));
        when(refs.forRecords(List.of(one))).thenReturn(Map.of("s1", ref(5L, "s1", "INC0010007")));

        PageResponse<IncidentResponse> page = service.list("mine", "new", "vpn", 0, 20, employee);

        ArgumentCaptor<Filter> filter = ArgumentCaptor.forClass(Filter.class);
        verify(store).list(filter.capture(), eq(0), eq(20));
        assertEquals("sn-ananya", filter.getValue().callerSn());
        assertEquals(IncidentState.NEW, filter.getValue().state());
        assertEquals("vpn", filter.getValue().text());
        assertEquals(41L, page.total());
        assertEquals(5L, page.items().get(0).id());
    }

    @Test
    void list_assigned_usesMyServiceNowIdAndMyTeam() {
        when(store.list(any(Filter.class), eq(0), eq(20))).thenReturn(new PageResult(List.of(), 0));

        service.list("assigned", null, null, 0, 20, engineer);

        ArgumentCaptor<Filter> filter = ArgumentCaptor.forClass(Filter.class);
        verify(store).list(filter.capture(), eq(0), eq(20));
        assertEquals("sn-sai", filter.getValue().assigneeSn());
        assertEquals("Network", filter.getValue().teamName());
    }

    @Test
    void list_withAnUnknownState_isRejected() {
        assertThrows(BadRequestException.class, () -> service.list("mine", "sleeping", null, 0, 20, employee));
    }

    @Test
    void get_anEmployeeSeesTheirOwnIncident_withoutTheWorkNotes() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));
        when(store.comments("s1")).thenReturn(List.of(
                new CommentRecord(LocalDateTime.now().minusHours(2), "Sai Vivek", false, "Please send a screenshot"),
                new CommentRecord(LocalDateTime.now().minusHours(1), "Sai Vivek", true, "Checking the uplink")));

        IncidentDetailResponse detail = service.get(5L, employee);

        assertEquals(1, detail.comments().size());
        assertEquals(CommentType.COMMENT, detail.comments().get(0).type());
    }

    @Test
    void get_anEngineerSeesTheWorkNotesToo() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));
        when(store.comments("s1")).thenReturn(List.of(
                new CommentRecord(LocalDateTime.now().minusHours(2), "Sai Vivek", false, "a"),
                new CommentRecord(LocalDateTime.now().minusHours(1), "Sai Vivek", true, "b")));

        assertEquals(2, service.get(5L, engineer).comments().size());
    }

    @Test
    void get_anotherEmployeesIncident_isNotFound() {
        given(incident(IncidentState.NEW, null));

        assertThrows(NotFoundException.class, () -> service.get(5L, otherEmployee));
    }

    @Test
    void get_anIncidentServiceNowDoesNotHaveAnyMore_isNotFound() {
        when(store.find("s1")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(5L, admin));
    }
}
