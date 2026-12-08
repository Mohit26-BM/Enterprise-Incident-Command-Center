/**
 * ICC / ServiceNow: employees may read only THEIR OWN incidents, and may not change any (D51, plan step R1a).
 *
 * WHY: checked on 2026-12-07 through the REST API: Ananya and Rohan could each read all 310 incidents. The group
 * Employees_eicc has the role sn_incident_read, which reads the whole incident table.
 *
 * WHAT IT DOES (APPLY = false only prints what it WOULD do; nothing is changed):
 *   1. creates the role  icc_employee  (if missing)
 *   2. gives it to the group  Employees_eicc  and takes  sn_incident_read  away from that group
 *   3. creates an access rule (ACL): READ on the incident table for icc_employee, only when the person is the CALLER
 *   4. creates a "before query" business rule: for a person with icc_employee and without itil, every incident list or
 *      query is limited to their own incidents (this also covers the REST API and list screens)
 *   There is NO write, create or delete rule for icc_employee, so employees cannot change incidents.
 *   Engineers and administrators (role itil / admin) are not touched. The integration user (itil) is not touched.
 *
 * BEFORE YOU RUN (you, not Claude):
 *   - Log in as admin and ELEVATE: click your picture, "Elevate role", tick security_admin, OK. Without it, step 3 fails.
 *   - System Definition > Scripts - Background, scope "global", paste this file.
 *   - FIRST RUN with APPLY = false and read the lines. Then set APPLY = true and run again.
 *   - It is safe to run twice: existing things are reported as "exists".
 *
 * UNDO (if something looks wrong): give Employees_eicc the role sn_incident_read again, then set the business rule
 * "ICC: employees see only their own incidents" and the ACL "incident (ICC employee read own)" to active = false.
 *
 * AFTER: tell Claude. It reads the instance with Ananya's and Rohan's logins and counts the incidents (expected: only their own).
 *        Then log in with "Impersonate user" as Ananya and try to open an incident of someone else and to edit one.
 */
(function () {
    var APPLY = true;   // <<< change to true for the second run

    var ROLE_NAME = 'icc_employee';
    var GROUP_NAME = 'Employees_eicc';
    var OLD_ROLE = 'sn_incident_read';
    var ACL_DESCRIPTION = 'incident (ICC employee read own)';
    var BR_NAME = 'ICC: employees see only their own incidents';

    function say(text) { gs.print(text); }
    function first(table, field, value) {
        var gr = new GlideRecord(table);
        gr.addQuery(field, value);
        gr.setLimit(1);
        gr.query();
        return gr.next() ? gr : null;
    }
    function would(text) { say((APPLY ? 'DOING    ' : 'WOULD    ') + text); return APPLY; }

    say(APPLY ? '== APPLY MODE: changes are made ==' : '== DRY RUN: nothing is changed ==');

    // ---------------------------------------------------------------- 1 role
    var role = first('sys_user_role', 'name', ROLE_NAME);
    if (role) {
        say('exists   role ' + ROLE_NAME);
    } else if (would('create role ' + ROLE_NAME)) {
        role = new GlideRecord('sys_user_role');
        role.initialize();
        role.setValue('name', ROLE_NAME);
        role.setValue('description', 'ICC: an employee who reports incidents. Reads only own incidents, changes none.');
        role.setValue('assignable_by', '');
        role.insert();
        say('CREATED  role ' + ROLE_NAME);
    }

    // ---------------------------------------------------------------- 2 group roles
    var group = first('sys_user_group', 'name', GROUP_NAME);
    if (!group) {
        say('STOP     group ' + GROUP_NAME + ' does not exist. Nothing else can be done.');
        return;
    }
    var oldRole = first('sys_user_role', 'name', OLD_ROLE);

    if (role) {
        var link = new GlideRecord('sys_group_has_role');
        link.addQuery('group', group.getUniqueValue());
        link.addQuery('role', role.getUniqueValue());
        link.query();
        if (link.next()) {
            say('exists   ' + ROLE_NAME + ' on ' + GROUP_NAME);
        } else if (would('give ' + ROLE_NAME + ' to ' + GROUP_NAME)) {
            link = new GlideRecord('sys_group_has_role');
            link.initialize();
            link.setValue('group', group.getUniqueValue());
            link.setValue('role', role.getUniqueValue());
            link.insert();
            say('CREATED  ' + ROLE_NAME + ' on ' + GROUP_NAME);
        }
    } else {
        say('WOULD    give ' + ROLE_NAME + ' to ' + GROUP_NAME + ' (the role does not exist yet)');
    }

    if (oldRole) {
        var oldLink = new GlideRecord('sys_group_has_role');
        oldLink.addQuery('group', group.getUniqueValue());
        oldLink.addQuery('role', oldRole.getUniqueValue());
        oldLink.query();
        if (!oldLink.next()) {
            say('exists   ' + OLD_ROLE + ' is already NOT on ' + GROUP_NAME);
        } else if (would('take ' + OLD_ROLE + ' away from ' + GROUP_NAME + ' (it reads ALL incidents)')) {
            oldLink.deleteRecord();
            say('REMOVED  ' + OLD_ROLE + ' from ' + GROUP_NAME);
        }
    }

    // ---------------------------------------------------------------- 3 access rule: read own
    var acl = first('sys_security_acl', 'description', ACL_DESCRIPTION);
    if (acl) {
        say('exists   ACL "' + ACL_DESCRIPTION + '"');
    } else if (would('create ACL "' + ACL_DESCRIPTION + '": read incident only when the caller is the person')) {
        var operation = first('sys_security_operation', 'name', 'read');
        acl = new GlideRecord('sys_security_acl');
        acl.initialize();
        acl.setValue('name', 'incident');
        acl.setValue('type', 'record');
        if (operation) { acl.setValue('operation', operation.getUniqueValue()); }
        acl.setValue('description', ACL_DESCRIPTION);
        acl.setValue('active', true);
        acl.setValue('admin_overrides', true);
        acl.setValue('advanced', true);
        acl.setValue('script', 'answer = (current.caller_id == gs.getUserID());');
        var aclId = acl.insert();
        if (!aclId) {
            say('FAILED   the ACL was not created. Did you elevate to security_admin? (see the top of this file)');
        } else {
            say('CREATED  ACL "' + ACL_DESCRIPTION + '"');
            if (role) {
                var aclRole = new GlideRecord('sys_security_acl_role');
                aclRole.initialize();
                aclRole.setValue('sys_security_acl', aclId);
                aclRole.setValue('sys_user_role', role.getUniqueValue());
                aclRole.insert();
                say('CREATED  role ' + ROLE_NAME + ' on that ACL');
            }
        }
    }

    // ---------------------------------------------------------------- 4 before-query business rule
    var br = first('sys_script', 'name', BR_NAME);
    if (br) {
        say('exists   business rule "' + BR_NAME + '"');
    } else if (would('create business rule "' + BR_NAME + '" (before query on incident)')) {
        br = new GlideRecord('sys_script');
        br.initialize();
        br.setValue('name', BR_NAME);
        br.setValue('collection', 'incident');
        br.setValue('when', 'before');
        br.setValue('action_query', true);
        br.setValue('action_insert', false);
        br.setValue('action_update', false);
        br.setValue('action_delete', false);
        br.setValue('order', 100);
        br.setValue('active', true);
        br.setValue('advanced', true);
        br.setValue('description', 'ICC: a person with icc_employee and without itil sees only the incidents where they are the caller.');
        br.setValue('script',
            '(function executeRule(current, previous /*null when async*/) {\n' +
            '    if (gs.hasRole(\'' + ROLE_NAME + '\') && !gs.hasRole(\'itil\')) {\n' +
            '        current.addQuery(\'caller_id\', gs.getUserID());\n' +
            '    }\n' +
            '})(current, previous);');
        if (br.insert()) { say('CREATED  business rule "' + BR_NAME + '"'); }
        else { say('FAILED   the business rule was not created'); }
    }

    // ---------------------------------------------------------------- what is left
    say('');
    say('== Now: ' + GROUP_NAME + ' has these roles ==');
    var roles = new GlideRecord('sys_group_has_role');
    roles.addQuery('group', group.getUniqueValue());
    roles.query();
    var any = false;
    while (roles.next()) { say('  ' + roles.role.getDisplayValue()); any = true; }
    if (!any) { say('  WARNING: none. Rule 7 needs at least one role on every group.'); }
    say(APPLY ? 'Done. Tell Claude so the result can be checked.' : 'Dry run finished. If the lines above look right, set APPLY = true and run again.');
})();
