package com.icc.rca.service;

import com.icc.common.audit.AuditService;
import com.icc.common.jwt.JwtClaims;
import com.icc.common.jwt.Role;
import com.icc.rca.client.IncidentClient;
import com.icc.rca.client.MajorIncidentClient;
import com.icc.rca.entity.ProblemAction;
import com.icc.rca.entity.ProblemRef;
import com.icc.rca.entity.ProblemStatus;
import com.icc.rca.entity.ResolutionCode;
import com.icc.rca.itsm.ProblemRecord;
import com.icc.rca.itsm.ProblemStore;
import com.icc.rca.mapper.ProblemMapper;
import com.icc.rca.dao.CorrectiveActionDao;
import com.icc.rca.dao.ProblemIncidentDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** The problem logic when the problems live in ServiceNow (D44): ServiceNow decides, ICC passes its answer on. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
abstract class ProblemServiceFixture {

    @Mock
    protected ProblemStore store;
    @Mock
    protected ProblemRefService refs;
    @Mock
    protected ProblemPeople people;
    @Mock
    protected CorrectiveActionDao actionDao;
    @Mock
    protected ProblemIncidentDao linkDao;
    @Mock
    protected IncidentClient incidentClient;
    @Mock
    protected MajorIncidentClient majorIncidentClient;
    @Mock
    protected AuditService auditService;

    protected ProblemService service;
    protected CorrectiveActionService actions;
    protected ProblemStatsService stats;
    protected final JwtClaims admin = new JwtClaims(1L, "vinod.kumar", Role.ADMIN, null, "sn-vinod");

    @BeforeEach
    void setUp() {
        ProblemMapper mapper = new ProblemMapper();
        ProblemLookup lookup = new ProblemLookup(store, refs, people, mapper);
        actions = new CorrectiveActionService(actionDao, refs, lookup, mapper, auditService);
        stats = new ProblemStatsService(store, actionDao);
        service = new ProblemService(store, refs, people, lookup, new ProblemIncidents(linkDao, incidentClient, majorIncidentClient),
                actions, stats, mapper, auditService);
        ProblemRef ref = ref(7L, "p7", "PRB0040020");
        when(refs.byId(7L)).thenReturn(ref);
        when(refs.forRecord(any())).thenAnswer(i -> {
            ProblemRecord r = i.getArgument(0);
            return r.sysId().equals("p7") ? ref : ref(8L, r.sysId(), r.number());
        });
        when(store.find("p7")).thenReturn(Optional.of(record("p7", ProblemStatus.ROOT_CAUSE_ANALYSIS)));
        when(store.availableActions(any())).thenReturn(List.of(ProblemAction.FIX));
        when(people.idOf("sn-sai")).thenReturn(3L);
        when(people.idOf("sn-vinod")).thenReturn(1L);
        when(people.snOf(3L)).thenReturn("sn-sai");
        when(actionDao.findByProblemIdOrderByIdAsc(any())).thenReturn(List.of());
    }

    protected static ProblemRef ref(Long id, String sysId, String number) {
        ProblemRef ref = new ProblemRef(sysId, number);
        ReflectionTestUtils.setField(ref, "id", id);
        return ref;
    }

    protected static ProblemRecord record(String sysId, ProblemStatus status) {
        return new ProblemRecord(sysId, "PRB0040020", "Database out of memory", "It was down", status, 1, 2, 2, "sn-sai", "Memory leak",
                null, "Restart by hand", false, null, null, null, 0, LocalDateTime.of(2026, 11, 28, 10, 0), LocalDateTime.of(2026, 11, 28, 10, 30),
                null, null, "sn-vinod");
    }

    protected static ProblemRecord closed(ResolutionCode code) {
        return new ProblemRecord("p7", "PRB0040020", "t", "d", ProblemStatus.CLOSED, 1, 2, 2, "sn-sai", "c", "f", null, false, code, "why", null, 0,
                LocalDateTime.now(), LocalDateTime.now(), null, LocalDateTime.now(), "sn-vinod");
    }
}
