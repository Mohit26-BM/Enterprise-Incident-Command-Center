package com.icc.incident.service;

import com.icc.common.error.BadRequestException;
import com.icc.common.error.ConflictException;
import com.icc.common.error.ForbiddenException;
import com.icc.common.jwt.JwtClaims;
import com.icc.incident.client.AssignmentClient;
import com.icc.incident.entity.IncidentState;
import feign.FeignException;

/**
 * The rules of an incident that do not depend on where it is stored. The local store (IncidentService) and the ServiceNow store
 * (ServiceNowIncidentService) both use them, so the messages and the checks are written once.
 */
public final class IncidentRules {

    private IncidentRules() {
    }

    /** The state named in a request or a filter; nothing sent means no filter. */
    public static IncidentState parseState(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return IncidentState.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown state " + text);
        }
    }

    /** An action is only allowed from one state (409 otherwise). */
    public static void requireState(String number, IncidentState current, String action, IncidentState required) {
        if (current != required) {
            throw new ConflictException("Incident " + number + " is " + current + ". It can only be " + action + " from " + required);
        }
    }

    /** Only the engineer working on the incident may do some actions (403 otherwise). */
    public static void requireAssignee(boolean callerIsAssignee, String action) {
        if (!callerIsAssignee) {
            throw new ForbiddenException("Only the engineer working on the incident can " + action);
        }
    }

    /** The team that handles a category, from the Assignment service; a category nobody handles is a 400. */
    public static Long resolveTeam(AssignmentClient assignmentClient, String category) {
        try {
            return assignmentClient.resolve(category).teamId();
        } catch (FeignException.NotFound e) {
            throw new BadRequestException("No team handles category " + category);
        }
    }

    /** A comment is written with the name of the person (every ICC comment is saved by the integration user); the login name when no name is known. */
    public static String authorName(String knownName, JwtClaims caller) {
        return knownName != null ? knownName : caller.username();
    }
}
