package com.icc.incident.service;

import com.icc.common.error.BadRequestException;
import com.icc.common.error.ConflictException;
import com.icc.common.error.ForbiddenException;
import com.icc.incident.entity.IncidentState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The rules both stores share (the local one and the ServiceNow one). */
class IncidentRulesTest {

    @Test
    void parseState_readsAnyCase_andNothingMeansNoFilter() {
        assertEquals(IncidentState.IN_PROGRESS, IncidentRules.parseState(" in_progress "));
        assertNull(IncidentRules.parseState(null));
        assertNull(IncidentRules.parseState("  "));
    }

    @Test
    void parseState_withAnUnknownState_isABadRequest() {
        BadRequestException e = assertThrows(BadRequestException.class, () -> IncidentRules.parseState("sleeping"));
        assertEquals("Unknown state sleeping", e.getMessage());
    }

    @Test
    void requireState_allowsOnlyTheRequiredState_andSaysWhy() {
        assertDoesNotThrow(() -> IncidentRules.requireState("INC1", IncidentState.NEW, "accepted", IncidentState.NEW));
        ConflictException e = assertThrows(ConflictException.class,
                () -> IncidentRules.requireState("INC1", IncidentState.CLOSED, "accepted", IncidentState.NEW));
        assertEquals("Incident INC1 is CLOSED. It can only be accepted from NEW", e.getMessage());
    }

    @Test
    void requireAssignee_refusesAnybodyElse() {
        assertDoesNotThrow(() -> IncidentRules.requireAssignee(true, "resume the incident"));
        ForbiddenException e = assertThrows(ForbiddenException.class, () -> IncidentRules.requireAssignee(false, "resume the incident"));
        assertEquals("Only the engineer working on the incident can resume the incident", e.getMessage());
    }
}
