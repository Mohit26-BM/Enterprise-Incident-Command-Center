package com.icc.incident.service;

import com.icc.common.audit.AuditService;
import com.icc.common.error.BadRequestException;
import com.icc.common.error.ConflictException;
import com.icc.common.jwt.JwtClaims;
import com.icc.common.jwt.Role;
import com.icc.incident.dto.MajorIncidentMoveRequest;
import com.icc.incident.dto.ProblemClosedRequest;
import com.icc.incident.entity.IncidentRef;
import com.icc.incident.entity.IncidentState;
import com.icc.incident.itsm.IncidentRecord;
import com.icc.incident.itsm.IncidentStore;
import com.icc.incident.itsm.IncidentStore.Transition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDateTime;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** What the other services ask of an incident when the incidents live in ServiceNow (D32, D48): the short answer, "a problem was closed", "follow the major incident", the link. */
@ExtendWith(MockitoExtension.class)
class ServiceNowInternalIncidentServiceTest {

    @Mock
    private IncidentStore store;
    @Mock
    private IncidentRefService refs;
    @Mock
    private PeopleDirectory people;
    @Mock
    private AuditService auditService;
    @Mock
    private IncidentEventBroadcaster events;

    private ServiceNowInternalIncidentService service;

    private final JwtClaims admin = new JwtClaims(1L, "mohit@icc.com", Role.ADMIN, null, "sn-mohit");

    @BeforeEach
    void setUp() {
        service = new ServiceNowInternalIncidentService(store, refs, people, auditService, new IncidentLookup(store, refs, events),
                new IncidentAnswers(people));
        lenient().when(people.nameOf(3L)).thenReturn("Sai Vivek");
        lenient().when(people.nameOf(1L)).thenReturn("Mohit Bali");
        lenient().when(refs.byId(5L)).thenReturn(ref(5L, "s1", "INC0010007"));
    }

    private static IncidentRef ref(Long id, String sysId, String number) {
        IncidentRef ref = new IncidentRef(sysId, number);
        ReflectionTestUtils.setField(ref, "id", id);
        return ref;
    }

    private static IncidentRecord incident(IncidentState state, String assignedToSn) {
        return new IncidentRecord("s1", "INC0010007", "VPN keeps dropping", "It drops every hour", "Network", "VPN", 3, 3, 4, state, null,
                "sn-ananya", assignedToSn, "Network", null, null, LocalDateTime.now(), LocalDateTime.now(), null, null);
    }

    /** ServiceNow holds this incident; a move answers with the incident in the state asked for. */
    private void given(IncidentRecord record) {
        when(store.find("s1")).thenReturn(Optional.of(record));
        lenient().when(store.transition(eq("s1"), any())).thenAnswer(invocation -> {
            Transition move = invocation.getArgument(1);
            return new IncidentRecord(record.sysId(), record.number(), record.shortDescription(), record.description(), record.category(),
                    record.subcategory(), record.impact(), record.urgency(), record.priority(), move.target(), move.holdReason(),
                    record.callerSn(), move.assigneeSn() == null ? record.assignedToSn() : move.assigneeSn(), record.teamName(),
                    move.resolutionCode(), move.resolutionNotes(), record.createdAt(), record.updatedAt(), null, null);
        });
    }

    private Transition moveSent() {
        ArgumentCaptor<Transition> move = ArgumentCaptor.forClass(Transition.class);
        verify(store).transition(eq("s1"), move.capture());
        return move.getValue();
    }

    @Test
    void getInternal_answersWithTheIdTheyKnow_andTheMajorIncidentLink() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));
        IncidentRef linked = ref(5L, "s1", "INC0010007");
        linked.setMajorIncidentId(24L);
        when(refs.byId(5L)).thenReturn(linked);

        var internal = service.getInternal(5L);

        assertEquals(5L, internal.id());
        assertEquals("INC0010007", internal.number());
        assertEquals("IN_PROGRESS", internal.state());
        assertEquals(24L, internal.majorIncidentId());
    }

    @Test
    void problemClosed_wakesAnIncidentThatWasOnHold_andAddsTheCloseNotes() {
        given(incident(IncidentState.ON_HOLD, "sn-sai"));

        service.problemClosed(5L, new ProblemClosedRequest("PRB0000032", "Router replaced"), admin);

        Transition move = moveSent();
        assertEquals(IncidentState.IN_PROGRESS, move.target());
        assertTrue(move.comment().contains("PRB0000032"));
        assertTrue(move.comment().contains("Router replaced"));
        assertEquals(true, move.commentIsWorkNote());
    }

    @Test
    void problemClosed_onAFinishedIncident_changesNothing() {
        given(incident(IncidentState.CLOSED, "sn-sai"));

        service.problemClosed(5L, new ProblemClosedRequest("PRB0000032", "x"), admin);

        verify(store, never()).transition(anyString(), any());
        verify(store, never()).addComment(anyString(), any(), anyBoolean(), anyString());
    }

    @Test
    void moveForMajorIncident_startsANewIncident_withTheCommanderAsAssignee() {
        given(incident(IncidentState.NEW, null));

        service.moveForMajorIncident(5L, new MajorIncidentMoveRequest("IN_PROGRESS", "sn-ananya", null), admin);

        Transition move = moveSent();
        assertEquals(IncidentState.IN_PROGRESS, move.target());
        assertEquals("sn-ananya", move.assigneeSn());
    }

    @Test
    void moveForMajorIncident_withoutACommander_makesTheCallerTheAssignee() {
        given(incident(IncidentState.NEW, null));

        service.moveForMajorIncident(5L, new MajorIncidentMoveRequest("IN_PROGRESS", null, null), admin);

        assertEquals("sn-mohit", moveSent().assigneeSn());
    }

    @Test
    void moveForMajorIncident_resolves_withTheCodeSolutionProvided_andTheNotes() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));

        service.moveForMajorIncident(5L, new MajorIncidentMoveRequest("RESOLVED", null, " Switch replaced "), admin);

        Transition move = moveSent();
        assertEquals(IncidentState.RESOLVED, move.target());
        assertEquals("Solution provided", move.resolutionCode());
        assertEquals("Switch replaced", move.resolutionNotes());
    }

    @Test
    void moveForMajorIncident_resolvesWithADefaultNote_whenNoneIsGiven() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));

        service.moveForMajorIncident(5L, new MajorIncidentMoveRequest("RESOLVED", null, "  "), admin);

        assertEquals("The major incident was resolved", moveSent().resolutionNotes());
    }

    @Test
    void moveForMajorIncident_closesOnlyAResolvedIncident() {
        given(incident(IncidentState.IN_PROGRESS, "sn-sai"));
        assertThrows(ConflictException.class, () -> service.moveForMajorIncident(5L, new MajorIncidentMoveRequest("CLOSED", null, null), admin));
        verify(store, never()).transition(anyString(), any());

        given(incident(IncidentState.RESOLVED, "sn-sai"));
        service.moveForMajorIncident(5L, new MajorIncidentMoveRequest("CLOSED", null, null), admin);
        assertEquals(IncidentState.CLOSED, moveSent().target());
    }

    @Test
    void moveForMajorIncident_refusesTheMovesThatDoNotFit() {
        given(incident(IncidentState.RESOLVED, "sn-sai"));
        assertThrows(ConflictException.class, () -> service.moveForMajorIncident(5L, new MajorIncidentMoveRequest("IN_PROGRESS", null, null), admin));
        assertThrows(ConflictException.class, () -> service.moveForMajorIncident(5L, new MajorIncidentMoveRequest("RESOLVED", null, "x"), admin));
        assertThrows(BadRequestException.class, () -> service.moveForMajorIncident(5L, new MajorIncidentMoveRequest("ON_HOLD", null, null), admin));
        assertThrows(BadRequestException.class, () -> service.moveForMajorIncident(5L, new MajorIncidentMoveRequest("FLYING", null, null), admin));
        verify(store, never()).transition(anyString(), any());
    }

    @Test
    void linkMajorIncident_isKeptInTheKeyTable_andAnIncidentHasAtMostOne() {
        IncidentRef linked = ref(5L, "s1", "INC0010007");
        when(refs.byId(5L)).thenReturn(linked);

        service.linkMajorIncident(5L, 24L, admin);
        verify(refs).link(linked, 24L);

        linked.setMajorIncidentId(24L);
        assertThrows(ConflictException.class, () -> service.linkMajorIncident(5L, 25L, admin));
    }
}
