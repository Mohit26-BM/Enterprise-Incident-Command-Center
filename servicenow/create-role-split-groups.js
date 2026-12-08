/**
 * ICC / ServiceNow: the two new groups and their people (D50, plan step R1b).
 *
 *   Major Incident Managers_eicc   roles: itil, major_incident_manager, snc_platform_rest_api_access
 *   Problem Managers_eicc          roles: itil, problem_manager,        snc_platform_rest_api_access
 *
 * (itil lets them work incidents; the last role is the one the other ICC groups already have, so the REST login works.)
 *
 * WHAT IT DOES (APPLY = false only prints what it WOULD do):
 *   1. creates the two groups (only if missing) and gives each its roles (only roles that exist; a missing role is listed)
 *   2. creates the people below (only if the e-mail is missing), user name = e-mail, active, NO password yet
 *   3. puts each person in their group
 *   4. checks teacher's rule 7 for the two groups: every group has a role, every person is in a group
 * IT DOES NOT: change or delete any existing record, touch the seven current users, or touch Administrators_eicc.
 *
 * THE PEOPLE BELOW ARE SAMPLE NAMES. Change the list before you run it (first name, last name, e-mail) if you want other people.
 *
 * ORDER (you, not Claude), all in System Definition > Scripts - Background, scope "global":
 *   1. this file with APPLY = false, read it, then APPLY = true
 *   2. servicenow/set-icc-user-passwords.js   (the new e-mails are already in its list)
 *   3. servicenow/set-icc-users-web-service-only.js   (same)
 *   Then tell Claude: it checks the logins and the groups through the REST API.
 * UNDO: the new users and groups can be deleted by hand; nothing else was changed.
 */
(function () {
    var APPLY = true;   // <<< true for the second run

    var SUFFIX = '_eicc';
    var GROUPS = [
        { name: 'Major Incident Managers' + SUFFIX, description: 'ICC: major incident managers (approve, declare, run major incidents; also work incidents)',
          roles: ['itil', 'major_incident_manager', 'snc_platform_rest_api_access'] },
        { name: 'Problem Managers' + SUFFIX, description: 'ICC: problem managers (problems, root cause analysis, corrective actions)',
          roles: ['itil', 'problem_manager', 'snc_platform_rest_api_access'] }
    ];
    var PEOPLE = [
        // email, first name, last name, group
        ['kavya@icc.com',  'Kavya',  'Rao',     'Major Incident Managers' + SUFFIX],
        ['arjun@icc.com',  'Arjun',  'Menon',   'Major Incident Managers' + SUFFIX],
        ['neha@icc.com',   'Neha',   'Kapoor',  'Problem Managers' + SUFFIX],
        ['rahul@icc.com',  'Rahul',  'Sharma',  'Problem Managers' + SUFFIX],
        ['meera@icc.com',  'Meera',  'Pillai',  'Problem Managers' + SUFFIX]
    ];

    function say(t) { gs.print(t); }
    function first(table, field, value) {
        var gr = new GlideRecord(table);
        gr.addQuery(field, value);
        gr.setLimit(1);
        gr.query();
        return gr.next() ? gr : null;
    }
    function doing(t) { say((APPLY ? 'DOING    ' : 'WOULD    ') + t); return APPLY; }

    say(APPLY ? '== APPLY MODE ==' : '== DRY RUN: nothing is changed ==');

    // ---------------------------------------------------------------- 1 groups and roles
    var groupIds = {};
    GROUPS.forEach(function (g) {
        var gr = first('sys_user_group', 'name', g.name);
        if (gr) {
            say('exists   group ' + g.name);
        } else if (doing('create group ' + g.name)) {
            gr = new GlideRecord('sys_user_group');
            gr.initialize();
            gr.setValue('name', g.name);
            gr.setValue('description', g.description);
            gr.setValue('active', true);
            gr.insert();
            say('CREATED  group ' + g.name);
        }
        if (gr) { groupIds[g.name] = gr.getUniqueValue(); }

        g.roles.forEach(function (roleName) {
            var role = first('sys_user_role', 'name', roleName);
            if (!role) { say('  skipped role ' + roleName + ' (this instance does not have it)'); return; }
            if (!gr) { say('  WOULD    give role ' + roleName); return; }
            var link = new GlideRecord('sys_group_has_role');
            link.addQuery('group', groupIds[g.name]);
            link.addQuery('role', role.getUniqueValue());
            link.query();
            if (link.next()) { say('  exists   role ' + roleName); return; }
            if (doing('  give role ' + roleName + ' to ' + g.name)) {
                link = new GlideRecord('sys_group_has_role');
                link.initialize();
                link.setValue('group', groupIds[g.name]);
                link.setValue('role', role.getUniqueValue());
                link.insert();
                say('  CREATED  role ' + roleName);
            }
        });
    });

    // ---------------------------------------------------------------- 2 and 3 people and membership
    say('');
    say('== People ==');
    PEOPLE.forEach(function (p) {
        var user = first('sys_user', 'email', p[0]);
        if (user) {
            say('exists   user ' + p[0]);
        } else if (doing('create user ' + p[0] + ' (' + p[1] + ' ' + p[2] + ')')) {
            user = new GlideRecord('sys_user');
            user.initialize();
            user.setValue('user_name', p[0]);
            user.setValue('email', p[0]);
            user.setValue('first_name', p[1]);
            user.setValue('last_name', p[2]);
            user.setValue('active', true);
            user.insert();
            say('CREATED  user ' + p[0]);
        }
        if (!user || !groupIds[p[3]]) { say('  WOULD    put ' + p[0] + ' in ' + p[3]); return; }
        var member = new GlideRecord('sys_user_grmember');
        member.addQuery('user', user.getUniqueValue());
        member.addQuery('group', groupIds[p[3]]);
        member.query();
        if (member.next()) { say('  exists   ' + p[0] + ' in ' + p[3]); return; }
        if (doing('  put ' + p[0] + ' in ' + p[3])) {
            member = new GlideRecord('sys_user_grmember');
            member.initialize();
            member.setValue('user', user.getUniqueValue());
            member.setValue('group', groupIds[p[3]]);
            member.insert();
            say('  CREATED  ' + p[0] + ' in ' + p[3]);
        }
    });

    // ---------------------------------------------------------------- 4 rule 7
    say('');
    say('== Check (rule 7) ==');
    var problems = 0;
    GROUPS.forEach(function (g) {
        if (!groupIds[g.name]) { say('not yet  group ' + g.name + ' (dry run)'); return; }
        var roles = new GlideRecord('sys_group_has_role');
        roles.addQuery('group', groupIds[g.name]);
        roles.query();
        if (!roles.hasNext()) { say('FAIL     group ' + g.name + ' has no role'); problems++; }
    });
    PEOPLE.forEach(function (p) {
        var user = first('sys_user', 'email', p[0]);
        if (!user) { if (APPLY) { say('FAIL     ' + p[0] + ' does not exist'); problems++; } return; }
        var m = new GlideRecord('sys_user_grmember');
        m.addQuery('user', user.getUniqueValue());
        m.query();
        if (!m.hasNext()) { say('FAIL     ' + p[0] + ' is in no group'); problems++; }
    });
    say(problems === 0 ? (APPLY ? 'PASS     rule 7 holds for the new groups and people' : 'Dry run finished.') : problems + ' problem(s) above');
})();
