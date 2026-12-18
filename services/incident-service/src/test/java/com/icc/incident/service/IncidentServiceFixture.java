package com.icc.incident.service;

import com.icc.common.audit.AuditService;
import com.icc.common.jwt.JwtClaims;
import com.icc.common.jwt.Role;
import com.icc.incident.client.AssignmentClient;
import com.icc.incident.entity.Incident;
import com.icc.incident.entity.IncidentState;
import com.icc.incident.itsm.ItsmSettings;
import com.icc.incident.mapper.IncidentMapper;
import com.icc.incident.dao.IncidentCommentDao;
import com.icc.incident.dao.IncidentDao;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import feign.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
abstract class IncidentServiceFixture {

    @Mock
    protected IncidentDao incidentDao;
    @Mock
    protected IncidentCommentDao commentDao;
    @Mock
    protected AssignmentClient assignmentClient;
    @Mock
    protected AuditService auditService;

    protected IncidentService service;

    protected final JwtClaims employee = new JwtClaims(6L, "employee1", Role.EMPLOYEE, null);
    protected final JwtClaims engineer = new JwtClaims(3L, "net.engineer", Role.SUPPORT_ENGINEER, 2L);
    protected final JwtClaims otherTeamEngineer = new JwtClaims(4L, "db.engineer", Role.SUPPORT_ENGINEER, 3L);
    protected final JwtClaims admin = new JwtClaims(1L, "admin", Role.ADMIN, null);

    @BeforeEach
    void setUp() {
        service = new IncidentService(incidentDao, commentDao, assignmentClient,
                new PriorityCalculator(), new IncidentMapper(), auditService, new ItsmSettings("local"));
    }

    /** An incident reported by user 6 and assigned to team 2, with the given state. */
    protected Incident incident(Long id, IncidentState state) {
        Incident incident = new Incident("Switch down", "The core switch is down", "Network", 2, 2, 3, 6L, 2L);
        ReflectionTestUtils.setField(incident, "id", id);
        incident.setNumber(String.format("INC%07d", id));
        incident.setState(state);
        return incident;
    }

    protected void given(Incident incident) {
        when(incidentDao.findById(incident.getId())).thenReturn(Optional.of(incident));
    }

    protected FeignException feignNotFound() {
        Request request = Request.create(Request.HttpMethod.GET, "http://assignment-service/x", Map.of(),
                null, StandardCharsets.UTF_8, new RequestTemplate());
        Response response = Response.builder().status(404).reason("nf").request(request).headers(Map.of()).build();
        return FeignException.errorStatus("AssignmentClient#resolve", response);
    }
}
