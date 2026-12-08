package com.icc.common.jwt;

import java.util.List;

/**
 * Who is calling, as the token says. sn is the person's ServiceNow sys_id (D44): the services that write to ServiceNow
 * use it as the caller or the assignee. It is null for a person who has not logged in through ServiceNow (local login mode).
 *
 * role is the person's main role (the highest). roles is the full list (D50): a person in the group of the major incident
 * managers and in a team has both MAJOR_INCIDENT_MANAGER and SUPPORT_ENGINEER. An older token without a list gets a list of
 * its one role, so everything issued before D50 keeps working.
 */
public record JwtClaims(Long userId, String username, Role role, Long teamId, String sn, List<Role> roles) {

    public JwtClaims {
        roles = (roles == null || roles.isEmpty()) ? List.of(role) : List.copyOf(roles);
    }

    /** A caller with one role. */
    public JwtClaims(Long userId, String username, Role role, Long teamId, String sn) {
        this(userId, username, role, teamId, sn, null);
    }

    /** A caller without a ServiceNow id (local login, and most tests). */
    public JwtClaims(Long userId, String username, Role role, Long teamId) {
        this(userId, username, role, teamId, null, null);
    }

    /**
     * True when the person may act only on the incidents of their own team (D50): they work incidents (SUPPORT_ENGINEER) and are not
     * an administrator. A major incident manager who is in a team is held to the team like an engineer; before D50 only the role
     * SUPPORT_ENGINEER was, and a manager with another main role would have slipped past the team check.
     */
    public boolean isBoundToTeam() {
        return role != Role.ADMIN && has(Role.SUPPORT_ENGINEER);
    }

    /** True when the person has at least one of these roles. */
    public boolean has(Role... wanted) {
        for (Role role : wanted) {
            if (roles.contains(role)) {
                return true;
            }
        }
        return false;
    }
}
