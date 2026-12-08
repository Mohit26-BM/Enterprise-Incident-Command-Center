/**
 * ICC / ServiceNow: gives the two major incident managers a team (D50: managers also work incidents, so they need a team queue).
 *
 *   kavya@icc.com  -> Service Desk_eicc
 *   arjun@icc.com  -> Network_eicc
 *
 * (They stay in Major Incident Managers_eicc. The app then gives each of them two roles: MAJOR_INCIDENT_MANAGER and SUPPORT_ENGINEER.)
 * Change the two lines in PLACES below to give them other teams.
 *
 * WHAT IT DOES: adds a group membership for each person, only if it is missing. It changes nothing else and deletes nothing.
 * HOW TO RUN (you, not Claude): System Definition > Scripts - Background, scope "global", paste, "Run script".
 * It is safe to run twice. UNDO: remove the membership by hand (User > Groups).
 */
(function () {
    var PLACES = [
        ['kavya@icc.com', 'Service Desk_eicc'],
        ['arjun@icc.com', 'Network_eicc']
    ];

    PLACES.forEach(function (p) {
        var user = new GlideRecord('sys_user');
        user.addQuery('email', p[0]);
        user.setLimit(1);
        user.query();
        if (!user.next()) { gs.print('MISSING  user ' + p[0]); return; }

        var group = new GlideRecord('sys_user_group');
        group.addQuery('name', p[1]);
        group.setLimit(1);
        group.query();
        if (!group.next()) { gs.print('MISSING  group ' + p[1]); return; }

        var member = new GlideRecord('sys_user_grmember');
        member.addQuery('user', user.getUniqueValue());
        member.addQuery('group', group.getUniqueValue());
        member.query();
        if (member.next()) { gs.print('exists   ' + p[0] + ' in ' + p[1]); return; }

        member = new GlideRecord('sys_user_grmember');
        member.initialize();
        member.setValue('user', user.getUniqueValue());
        member.setValue('group', group.getUniqueValue());
        member.insert();
        gs.print('CREATED  ' + p[0] + ' in ' + p[1]);
    });
})();
