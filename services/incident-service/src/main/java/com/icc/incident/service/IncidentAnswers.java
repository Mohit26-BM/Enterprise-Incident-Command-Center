package com.icc.incident.service;

import com.icc.incident.dto.CommentResponse;
import com.icc.incident.dto.IncidentResponse;
import com.icc.incident.dto.InternalIncidentResponse;
import com.icc.incident.entity.CommentType;
import com.icc.incident.entity.IncidentRef;
import com.icc.incident.itsm.IncidentRecord;
import com.icc.incident.itsm.IncidentStore.CommentRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Builds the answers the screens and the other services get from a record of ServiceNow and ICC's key for it. No rules, only conversion. */
@Service
@ConditionalOnProperty(name = "icc.incident.store", havingValue = "servicenow")
public class IncidentAnswers {

    private final PeopleDirectory people;

    public IncidentAnswers(PeopleDirectory people) {
        this.people = people;
    }

    /** ICC's ids of the callers and assignees of these records, with one lookup for those not known yet. */
    public Map<String, Long> userIdsOf(List<IncidentRecord> records) {
        Set<String> ids = new HashSet<>();
        for (IncidentRecord record : records) {
            if (record.callerSn() != null) {
                ids.add(record.callerSn());
            }
            if (record.assignedToSn() != null) {
                ids.add(record.assignedToSn());
            }
        }
        return ids.isEmpty() ? Map.of() : people.userIds(ids);
    }

    public IncidentResponse toResponse(IncidentRecord record, IncidentRef ref) {
        return toResponse(record, ref, userIdsOf(List.of(record)));
    }

    /**
     * The shape the screens know. A person ICC does not know (an incident made in the ServiceNow portal by someone else) and a group
     * that is no team have the id 0; the screens then show no name.
     */
    public IncidentResponse toResponse(IncidentRecord r, IncidentRef ref, Map<String, Long> userIds) {
        Long teamId = people.teamId(r.teamName());
        return new IncidentResponse(ref.getId(), r.number(), r.shortDescription(), r.description(), r.category(), r.subcategory(),
                r.impact(), r.urgency(), r.priority(), r.state(),
                userIds.getOrDefault(r.callerSn(), 0L), teamId == null ? 0L : teamId,
                r.assignedToSn() == null ? null : userIds.get(r.assignedToSn()),
                r.holdReason(), r.resolutionCode(), r.resolutionNotes(), ref.getMajorIncidentId(),
                r.createdAt(), r.updatedAt(), r.resolvedAt(), r.closedAt(), null);
    }

    public CommentResponse toComment(long number, Long incidentId, CommentRecord comment) {
        Long authorId = people.userIdByName(comment.author());
        return new CommentResponse(number, incidentId, comment.workNote() ? CommentType.WORK_NOTE : CommentType.COMMENT,
                comment.body(), authorId == null ? 0L : authorId, comment.time());
    }

    /** What the other services (Major Incident, RCA, Dashboard) get. */
    public InternalIncidentResponse toInternal(IncidentRecord r, IncidentRef ref) {
        return new InternalIncidentResponse(ref.getId(), r.number(), r.shortDescription(), r.priority(), r.state().name(),
                ref.getMajorIncidentId(), r.sysId());
    }
}
