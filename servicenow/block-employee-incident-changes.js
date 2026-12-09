/**
 * ICC / ServiceNow: employees may NOT change or delete an incident (D51 follow-up, found on 2026-12-09).
 *
 * WHY: the earlier script (restrict-employee-incidents.js) only limited what an employee can READ. It assumed that having
 * no write rule would stop writes. It does not: ServiceNow has its own rule that lets the caller edit their own incident.
 * Checked by impersonating the spare user "Test Employee": the short description was changed and saved.
 *
 * WHAT IT DOES (APPLY = false only prints what it WOULD do; nothing is changed):
 *   creates a "before update" and a "before delete" business rule on the incident table. For a person who has the role
 *   icc_employee and does NOT have itil, the change is aborted with a message. It does not matter which built-in rule
 *   allowed the edit, so this keeps working if ServiceNow's own rules change.
 *   Engineers (itil), the administrators and the integration user (itil) are not touched.
 *   Creating an incident is NOT blocked (an employee may still report one).
 *
 * BEFORE YOU RUN (you, not Claude):
 *   - System Definition > Scripts - Background, scope "global", paste this file.
 *   - FIRST RUN with APPLY = false and read the lines. Then set APPLY = true and run again.
 *   - It is safe to run twice: existing things are reported as "exists".
 *
 * UNDO: set the two business rules "ICC: employees cannot change incidents" and "ICC: employees cannot delete incidents"
 *       to active = false.
 *
 * AFTER: impersonate "Test Employee" again, open the incident, change the short description and click Update.
 *        It must be refused with the message of the rule, and the text must stay as it was.
 */
(function () {
    var APPLY = false;   // <<< change to true for the second run

    var ROLE_NAME = 'icc_employee';
    var RULES = [
        { name: 'ICC: employees cannot change incidents', update: true, remove: false,
          message: 'Employees cannot change incidents. Ask a support engineer.' },
        { name: 'ICC: employees cannot delete incidents', update: false, remove: true,
          message: 'Employees cannot delete incidents.' }
    ];

    function say(text) { gs.print(text); }
    function first(table, field, value) {
        var gr = new GlideRecord(table);
        gr.addQuery(field, value);
        gr.setLimit(1);
        gr.query();
        return gr.next() ? gr : null;
    }

    say(APPLY ? '== APPLY MODE: changes are made ==' : '== DRY RUN: nothing is changed ==');

    RULES.forEach(function (rule) {
        if (first('sys_script', 'name', rule.name)) {
            say('exists   business rule "' + rule.name + '"');
            return;
        }
        say((APPLY ? 'DOING    ' : 'WOULD    ') + 'create business rule "' + rule.name + '" (before ' + (rule.update ? 'update' : 'delete') + ' on incident)');
        if (!APPLY) { return; }

        var br = new GlideRecord('sys_script');
        br.initialize();
        br.setValue('name', rule.name);
        br.setValue('collection', 'incident');
        br.setValue('when', 'before');
        br.setValue('action_query', false);
        br.setValue('action_insert', false);
        br.setValue('action_update', rule.update);
        br.setValue('action_delete', rule.remove);
        br.setValue('order', 50);
        br.setValue('active', true);
        br.setValue('advanced', true);
        br.setValue('description', 'ICC: a person with icc_employee and without itil cannot change or delete an incident.');
        br.setValue('script',
            '(function executeRule(current, previous /*null when async*/) {\n' +
            '    if (gs.hasRole(\'' + ROLE_NAME + '\') && !gs.hasRole(\'itil\')) {\n' +
            '        gs.addErrorMessage(\'' + rule.message + '\');\n' +
            '        current.setAbortAction(true);\n' +
            '    }\n' +
            '})(current, previous);');
        say(br.insert() ? 'CREATED  business rule "' + rule.name + '"' : 'FAILED   the business rule was not created');
    });

    say(APPLY ? 'Done. Impersonate Test Employee and try to edit the incident again.' : 'Dry run finished. If the lines above look right, set APPLY = true and run again.');
})();
