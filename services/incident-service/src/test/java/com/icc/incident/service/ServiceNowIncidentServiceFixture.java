package com.icc.incident.service;

import com.icc.common.audit.AuditService;
import com.icc.common.jwt.JwtClaims;
import com.icc.common.jwt.Role;
import com.icc.incident.client.AssignmentClient;
import com.icc.incident.entity.IncidentRef;
import com.icc.incident.entity.IncidentState;
import com.icc.incident.itsm.IncidentRecord;
import com.icc.incident.itsm.IncidentStore;
import com.icc.incident.itsm.IncidentStore.Transition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The incident logic with the incident in ServiceNow, everything around it replaced by mocks (D44). */
@ExtendWith(MockitoExtension.class)
abstract class ServiceNowIncidentServiceFixture {

    @Mock
    protected IncidentStore store;
    @Mock
    protected IncidentRefService refs;
    @Mock
    protected PeopleDirectory people;
    @Mock
    protected AssignmentClient assignmentClient;
    @Mock
    protected AuditService auditService;
    @Mock
    protected IncidentEventBroadcaster events;

    protected ServiceNowIncidentService service;

    protected final JwtClaims employee = new JwtClaims(6L, "ananya@icc.com", Role.EMPLOYEE, null, "sn-ananya");
    protected final JwtClaims otherEmployee = new JwtClaims(7L, "rohan@icc.com", Role.EMPLOYEE, null, "sn-rohan");
    protected final JwtClaims engineer = new JwtClaims(3L, "sai@icc.com", Role.SUPPORT_ENGINEER, 2L, "sn-sai");
    protected final JwtClaims otherTeamEngineer = new JwtClaims(4L, "sachin@icc.com", Role.SUPPORT_ENGINEER, 3L, "sn-sachin");
    protected final JwtClaims admin = new JwtClaims(1L, "mohit@icc.com", Role.ADMIN, null, "sn-mohit");

    @BeforeEach
    void setUp() {
        service = new ServiceNowIncidentService(store, refs, people, assignmentClient, auditService, new IncidentLookup(store, refs, events),
                new IncidentAnswers(people));
        lenient().when(people.teamId("Network")).thenReturn(2L);
        lenient().when(people.teamName(2L)).thenReturn("Network");
        lenient().when(people.nameOf(3L)).thenReturn("Sai Vivek");
        lenient().when(people.nameOf(6L)).thenReturn("Ananya Iyer");
        lenient().when(people.userIds(any())).thenReturn(Map.of("sn-ananya", 6L, "sn-sai", 3L));
        lenient().when(refs.byId(5L)).thenReturn(ref(5L, "s1", "INC0010007"));
    }

    protected static IncidentRef ref(Long id, String sysId, String number) {
        IncidentRef ref = new IncidentRef(sysId, number);
        ReflectionTestUtils.setField(ref, "id", id);
        return ref;
    }

    protected static IncidentRecord incident(IncidentState state, String assignedToSn) {
        return new IncidentRecord("s1", "INC0010007", "VPN keeps dropping", "It drops every hour", "Network", "VPN", 3, 3, 4, state, null,
                "sn-ananya", assignedToSn, "Network", null, null, LocalDateTime.now(), LocalDateTime.now(), null, null);
    }

    /** ServiceNow holds this incident; a move answers with the incident in the state asked for. */
    protected void given(IncidentRecord record) {
        when(store.find("s1")).thenReturn(Optional.of(record));
        lenient().when(store.transition(eq("s1"), any())).thenAnswer(invocation -> {
            Transition move = invocation.getArgument(1);
            return new IncidentRecord(record.sysId(), record.number(), record.shortDescription(), record.description(), record.category(),
                    record.subcategory(), record.impact(), record.urgency(), record.priority(), move.target(), move.holdReason(),
                    record.callerSn(), move.assigneeSn() == null ? record.assignedToSn() : move.assigneeSn(), record.teamName(),
                    move.resolutionCode(), move.resolutionNotes(), record.createdAt(), record.updatedAt(), null, null);
        });
    }

    protected Transition moveSent() {
        ArgumentCaptor<Transition> move = ArgumentCaptor.forClass(Transition.class);
        verify(store).transition(eq("s1"), move.capture());
        return move.getValue();
    }
}
