package com.icc.assignment.service;

import com.icc.common.jwt.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Turns a person's ServiceNow groups into their roles in ICC (D43, D50; teacher's rules 6 and 7).
 * The groups are the ones created by servicenow/create-eicc-groups.js and servicenow/create-role-split-groups.js, named like "Network_eicc":
 * <ul>
 *   <li>Administrators_eicc: ADMIN</li>
 *   <li>Major Incident Managers_eicc: MAJOR_INCIDENT_MANAGER</li>
 *   <li>Problem Managers_eicc: PROBLEM_MANAGER</li>
 *   <li>a team group (Service Desk_eicc, Network_eicc, Database_eicc, Applications_eicc): SUPPORT_ENGINEER of that team</li>
 *   <li>Employees_eicc: EMPLOYEE, only for a person who has no other role</li>
 * </ul>
 * A person gets EVERY role their groups give (D50), highest first: ADMIN, MAJOR_INCIDENT_MANAGER, PROBLEM_MANAGER,
 * SUPPORT_ENGINEER, EMPLOYEE. The first one is the main role. The team comes from a team group, for any role (a manager in a team has a queue).
 * A person in none of the groups has no role. Only groups that end with the suffix (SERVICENOW_GROUP_SUFFIX, "_eicc") count,
 * so the instance's own groups (Network, Database ...) never give anyone a role here.
 */
@Component
public class GroupRoleResolver {

    private static final String ADMINISTRATORS = "Administrators";
    private static final String EMPLOYEES = "Employees";
    private static final String MAJOR_INCIDENT_MANAGERS = "Major Incident Managers";
    private static final String PROBLEM_MANAGERS = "Problem Managers";

    private final String suffix;

    public GroupRoleResolver(@Value("${icc.itsm.servicenow.group-suffix:}") String suffix) {
        this.suffix = suffix == null ? "" : suffix.trim();
    }

    /** The roles (main one first) and the id of the person's team, if any. Empty when none of the groups is ours. */
    public Optional<Resolved> resolve(List<String> groupNames, Map<String, Long> teamIdsByName) {
        List<String> names = groupNames.stream()
                .filter(name -> name != null && name.toLowerCase().endsWith(suffix.toLowerCase()))
                .map(name -> name.substring(0, name.length() - suffix.length()).trim())
                .toList();

        List<Role> roles = new ArrayList<>();
        if (names.contains(ADMINISTRATORS)) {
            roles.add(Role.ADMIN);
        }
        if (names.contains(MAJOR_INCIDENT_MANAGERS)) {
            roles.add(Role.MAJOR_INCIDENT_MANAGER);
        }
        if (names.contains(PROBLEM_MANAGERS)) {
            roles.add(Role.PROBLEM_MANAGER);
        }
        Long teamId = null;
        for (String name : names) {
            Long id = teamIdsByName.get(name);
            if (id != null) {
                roles.add(Role.SUPPORT_ENGINEER);
                teamId = id;
                break;
            }
        }
        if (roles.isEmpty() && names.contains(EMPLOYEES)) {
            roles.add(Role.EMPLOYEE);
        }
        if (roles.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Resolved(roles.get(0), List.copyOf(roles), teamId));
    }

    /** role is the main role (the first of roles). */
    public record Resolved(Role role, List<Role> roles, Long teamId) {

        public Resolved(Role role, Long teamId) {
            this(role, List.of(role), teamId);
        }
    }
}
