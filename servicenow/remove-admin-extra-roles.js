/**
 * ICC / ServiceNow: the administrators no longer carry the two manager roles (D50, plan step R5).
 *
 * WHY: the group Administrators_eicc holds itil, problem_manager and major_incident_manager together, so the administrators
 * could run problems and major incidents in ServiceNow itself. Those jobs now belong to the groups
 * "Problem Managers_eicc" and "Major Incident Managers_eicc" (created by create-role-split-groups.js).
 *
 * WHAT IT DOES (APPLY = false only prints what it WOULD do):
 *   takes problem_manager and major_incident_manager away from Administrators_eicc.
 *   It keeps itil and every other role of that group, touches no other group and no user, and creates and deletes nothing else.
 * AFTER IT: Administrators_eicc has the roles it had, minus those two. Rule 7 (every group has at least one role) still holds.
 *
 * HOW TO RUN (you, not Claude): System Definition > Scripts - Background, scope "global", paste.
 *   First with APPLY = false and read it, then APPLY = true. Safe to run twice.
 * UNDO: give the two roles back to the group by hand (Group > Roles), or set UNDO = true and run it again.
 */
(function () {
    var APPLY = false;   // <<< true for the second run
    var UNDO = false;    // true gives the two roles back

    var GROUP_NAME = 'Administrators_eicc';
    var ROLES = ['problem_manager', 'major_incident_manager'];

    function say(t) { gs.print(t); }
    function first(table, field, value) {
        var gr = new GlideRecord(table);
        gr.addQuery(field, value);
        gr.setLimit(1);
        gr.query();
        return gr.next() ? gr : null;
    }

    say(APPLY ? '== APPLY MODE ==' : '== DRY RUN: nothing is changed ==');
    var group = first('sys_user_group', 'name', GROUP_NAME);
    if (!group) { say('STOP     group ' + GROUP_NAME + ' not found'); return; }

    ROLES.forEach(function (roleName) {
        var role = first('sys_user_role', 'name', roleName);
        if (!role) { say('skipped  role ' + roleName + ' does not exist here'); return; }
        var link = new GlideRecord('sys_group_has_role');
        link.addQuery('group', group.getUniqueValue());
        link.addQuery('role', role.getUniqueValue());
        link.query();
        var has = link.next();

        if (!UNDO) {
            if (!has) { say('exists   ' + roleName + ' is already NOT on ' + GROUP_NAME); return; }
            say((APPLY ? 'DOING    ' : 'WOULD    ') + 'take ' + roleName + ' away from ' + GROUP_NAME);
            if (APPLY) { link.deleteRecord(); say('REMOVED  ' + roleName); }
        } else {
            if (has) { say('exists   ' + roleName + ' is already on ' + GROUP_NAME); return; }
            say((APPLY ? 'DOING    ' : 'WOULD    ') + 'give ' + roleName + ' back to ' + GROUP_NAME);
            if (APPLY) {
                link = new GlideRecord('sys_group_has_role');
                link.initialize();
                link.setValue('group', group.getUniqueValue());
                link.setValue('role', role.getUniqueValue());
                link.insert();
                say('CREATED  ' + roleName);
            }
        }
    });

    say('');
    say('== ' + GROUP_NAME + ' has these roles now ==');
    var roles = new GlideRecord('sys_group_has_role');
    roles.addQuery('group', group.getUniqueValue());
    roles.query();
    var any = false;
    while (roles.next()) { say('  ' + roles.role.getDisplayValue()); any = true; }
    if (!any) { say('  WARNING: none. Rule 7 needs at least one role on every group.'); }
})();
