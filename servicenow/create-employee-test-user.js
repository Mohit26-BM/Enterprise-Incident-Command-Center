/**
 * ICC / ServiceNow: a SPARE employee for testing, so an administrator can impersonate "an employee" on the ServiceNow screen
 * (the seven ICC users are web-service-only accounts and do not appear in "Impersonate user").
 *
 * MODE (set below):
 *   'check'   only prints what exists (nothing is changed)  <-- default
 *   'create'  creates the user  icc.tester  (Test Employee, tester@icc.com) in Employees_eicc, and ONE test incident
 *             "[TEST] employee access check" whose caller is that user
 *   'remove'  deletes that incident, the user's group membership and the user
 *
 * HOW TO USE (you, not Claude):
 *   1. System Definition > Scripts - Background, scope "global", paste this file.
 *   2. Run with MODE = 'check'. Then with MODE = 'create'.
 *   3. Profile picture > Impersonate user > "Test Employee". Look at Incident > All:
 *        - only "[TEST] employee access check" should be in the list;
 *        - open it: try to edit the short description and save (is it allowed or refused?);
 *        - open an incident of someone else by number (for example INC0010004): it must not open.
 *      End the impersonation (profile picture > End impersonation).
 *   4. Run with MODE = 'remove' when you are done.
 * The user has NO password and cannot log in on its own: it is only for impersonation.
 * It never touches the seven ICC users.
 */
(function () {
    var MODE = 'check';   // 'check' | 'create' | 'remove'

    var USER_NAME = 'icc.tester';
    var EMAIL = 'tester@icc.com';
    var GROUP_NAME = 'Employees_eicc';
    var INCIDENT_TEXT = '[TEST] employee access check';

    function say(t) { gs.print(t); }
    function first(table, field, value) {
        var gr = new GlideRecord(table);
        gr.addQuery(field, value);
        gr.setLimit(1);
        gr.query();
        return gr.next() ? gr : null;
    }

    // The tester may edit the text, so the incident is found by the START of its text, not by the exact text.
    function findTestIncident() {
        var gr = new GlideRecord('incident');
        gr.addQuery('short_description', 'STARTSWITH', INCIDENT_TEXT);
        gr.setLimit(1);
        gr.query();
        return gr.next() ? gr : null;
    }

    say('== MODE: ' + MODE + ' ==');
    var user = first('sys_user', 'user_name', USER_NAME);
    var group = first('sys_user_group', 'name', GROUP_NAME);
    var incident = findTestIncident();
    say(user ? 'exists   user ' + USER_NAME : 'missing  user ' + USER_NAME);
    say(incident ? 'exists   test incident ' + incident.getValue('number') : 'missing  test incident');
    if (!group) { say('STOP     group ' + GROUP_NAME + ' not found'); return; }

    if (MODE === 'create') {
        if (!user) {
            user = new GlideRecord('sys_user');
            user.initialize();
            user.setValue('user_name', USER_NAME);
            user.setValue('first_name', 'Test');
            user.setValue('last_name', 'Employee');
            user.setValue('email', EMAIL);
            user.setValue('active', true);
            user.setValue('web_service_access_only', false);
            user.setValue('password_needs_reset', false);
            user.insert();
            say('CREATED  user ' + USER_NAME);
        }
        var member = new GlideRecord('sys_user_grmember');
        member.addQuery('user', user.getUniqueValue());
        member.addQuery('group', group.getUniqueValue());
        member.query();
        if (!member.next()) {
            member = new GlideRecord('sys_user_grmember');
            member.initialize();
            member.setValue('user', user.getUniqueValue());
            member.setValue('group', group.getUniqueValue());
            member.insert();
            say('CREATED  ' + USER_NAME + ' in ' + GROUP_NAME);
        }
        if (!incident) {
            incident = new GlideRecord('incident');
            incident.initialize();
            incident.setValue('short_description', INCIDENT_TEXT);
            incident.setValue('description', 'Created by create-employee-test-user.js. Delete with MODE = remove.');
            incident.setValue('caller_id', user.getUniqueValue());
            incident.setValue('category', 'inquiry');
            incident.insert();
            say('CREATED  test incident ' + incident.getValue('number'));
        }
        say('Now impersonate "Test Employee" and look at Incident > All.');
    } else if (MODE === 'remove') {
        if (incident) { incident.deleteRecord(); say('DELETED  test incident'); }
        if (user) {
            var links = new GlideRecord('sys_user_grmember');
            links.addQuery('user', user.getUniqueValue());
            links.query();
            while (links.next()) { links.deleteRecord(); }
            say('DELETED  group memberships of ' + USER_NAME);
            user.deleteRecord();
            say('DELETED  user ' + USER_NAME);
        }
    } else {
        say('Nothing changed. Set MODE to create or remove.');
    }
})();
