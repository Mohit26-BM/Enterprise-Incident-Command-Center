// Checks the roles and the access rules of D50 against the RUNNING system. Read only: it logs in and reads; it creates and changes nothing.
//   node scripts/check-roles-and-access.mjs
// Needs the backend running (gateway on 8080) and the .env file of the project (for the ServiceNow address and the integration user).
// It never prints a password or a token. Environment: GATEWAY (default http://localhost:8080), ICC_DEMO_PASSWORD.
import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const GATEWAY = process.env.GATEWAY || 'http://localhost:8080';
const PASSWORD = process.env.ICC_DEMO_PASSWORD || 'Icc@Demo2026';

const env = {};
for (const line of readFileSync(join(dirname(fileURLToPath(import.meta.url)), '..', '.env'), 'utf8').split(/\r?\n/)) {
  const m = line.match(/^\s*([^#=\s]+)=(.*)$/);
  if (m) env[m[1]] = m[2].trim();
}
const SN = env.SERVICENOW_URL.replace(/\/$/, '');
const basic = (user, password) => 'Basic ' + Buffer.from(`${user}:${password}`).toString('base64');

let failed = 0;
const note = (ok, text) => { if (!ok) failed++; console.log((ok ? 'PASS ' : 'FAIL ') + text); };

async function login(username) {
  const res = await fetch(GATEWAY + '/api/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username, password: PASSWORD }) });
  return { status: res.status, body: await res.json().catch(() => null) };
}
async function call(token, method, path) {
  // a PATCH carries a body, because the body is read before the role is checked (a missing body would answer 400 first)
  const body = method === 'PATCH' ? JSON.stringify({ status: 'MITIGATING' }) : undefined;
  const res = await fetch(GATEWAY + path, { method, headers: { Authorization: 'Bearer ' + token, ...(body ? { 'Content-Type': 'application/json' } : {}) }, body });
  return res.status;
}
async function snCount(user, password, query = '') {
  const res = await fetch(`${SN}/api/now/table/incident?sysparm_limit=1&sysparm_fields=number&sysparm_query=${encodeURIComponent(query)}`, { headers: { Authorization: basic(user, password), Accept: 'application/json' } });
  return { status: res.status, total: Number(res.headers.get('x-total-count')) };
}

// email, main role, all roles, team
const PEOPLE = [
  ['mohit@icc.com', 'ADMIN', ['ADMIN']],
  ['priya@icc.com', 'SUPPORT_ENGINEER', ['SUPPORT_ENGINEER']],
  ['sai@icc.com', 'SUPPORT_ENGINEER', ['SUPPORT_ENGINEER']],
  ['sachin@icc.com', 'SUPPORT_ENGINEER', ['SUPPORT_ENGINEER']],
  ['vinod@icc.com', 'SUPPORT_ENGINEER', ['SUPPORT_ENGINEER']],
  ['ananya@icc.com', 'EMPLOYEE', ['EMPLOYEE']],
  ['rohan@icc.com', 'EMPLOYEE', ['EMPLOYEE']],
  ['kavya@icc.com', 'MAJOR_INCIDENT_MANAGER', ['MAJOR_INCIDENT_MANAGER', 'SUPPORT_ENGINEER']],
  ['arjun@icc.com', 'MAJOR_INCIDENT_MANAGER', ['MAJOR_INCIDENT_MANAGER', 'SUPPORT_ENGINEER']],
  ['neha@icc.com', 'PROBLEM_MANAGER', ['PROBLEM_MANAGER']],
  ['rahul@icc.com', 'PROBLEM_MANAGER', ['PROBLEM_MANAGER']],
  ['meera@icc.com', 'PROBLEM_MANAGER', ['PROBLEM_MANAGER']],
];

console.log('1. Every person logs in and gets the right roles');
const tokens = {};
for (const [email, role, roles] of PEOPLE) {
  const r = await login(email);
  if (r.status !== 200) { note(false, `${email}: login gave HTTP ${r.status}`); continue; }
  tokens[email] = r.body.token;
  const claims = JSON.parse(Buffer.from(r.body.token.split('.')[1], 'base64url').toString());
  note(r.body.user.role === role && JSON.stringify(r.body.user.roles) === JSON.stringify(roles) && JSON.stringify(claims.roles) === JSON.stringify(roles),
    `${email}: main role ${r.body.user.role}, roles ${r.body.user.roles.join('+')}, the token carries the same list`);
}
note((await login('sai@icc.com')).status === 200 && (await fetch(GATEWAY + '/api/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username: 'sai@icc.com', password: 'not-the-password' }) })).status === 401,
  'a wrong password is refused (401)');

console.log('\n2. What each role may call on the services (the status code)');
const expect = [
  // who, method, path, expected status (a nonexistent id answers 404 when the role is allowed, 403 when it is not)
  ['neha@icc.com', 'GET', '/api/problems/999999999', 404, 'a problem manager may read problems'],
  ['kavya@icc.com', 'GET', '/api/problems/999999999', 404, 'a major incident manager may read problems'],
  ['mohit@icc.com', 'GET', '/api/problems/999999999', 404, 'the admin may read problems'],
  ['ananya@icc.com', 'GET', '/api/problems/999999999', 403, 'an employee may not read problems'],
  ['neha@icc.com', 'POST', '/api/problems/999999999/assess', 404, 'a problem manager may run a problem'],
  ['sai@icc.com', 'POST', '/api/problems/999999999/assess', 403, 'an engineer may not run a problem'],
  ['mohit@icc.com', 'POST', '/api/problems/999999999/assess', 403, 'the admin may not run a problem'],
  ['kavya@icc.com', 'PATCH', '/api/major-incidents/999999999/status', 404, 'a major incident manager may move a major incident'],
  ['sai@icc.com', 'PATCH', '/api/major-incidents/999999999/status', 403, 'an engineer may not move a major incident'],
  ['mohit@icc.com', 'PATCH', '/api/major-incidents/999999999/status', 403, 'the admin may not move a major incident'],
  ['neha@icc.com', 'PATCH', '/api/major-incidents/999999999/status', 403, 'a problem manager may not move a major incident'],
  ['mohit@icc.com', 'GET', '/api/dashboard/summary', 200, 'the admin may open the dashboard'],
  ['kavya@icc.com', 'GET', '/api/dashboard/summary', 200, 'a major incident manager may open the dashboard'],
  ['neha@icc.com', 'GET', '/api/dashboard/summary', 200, 'a problem manager may open the dashboard'],
  ['sai@icc.com', 'GET', '/api/dashboard/summary', 403, 'an engineer may not open the dashboard'],
  ['neha@icc.com', 'GET', '/api/assignment-rules', 403, 'a problem manager may not read the assignment rules'],
  ['mohit@icc.com', 'GET', '/api/assignment-rules', 200, 'the admin may read the assignment rules'],
  ['kavya@icc.com', 'GET', '/api/problems/audit', 403, 'a manager may not read the audit trail'],
  ['mohit@icc.com', 'GET', '/api/problems/audit', 200, 'the admin may read the audit trail'],
];
for (const [who, method, path, status, what] of expect) {
  if (!tokens[who]) { note(false, `${what}: no token for ${who}`); continue; }
  const got = await call(tokens[who], method, path);
  note(got === status, `${what}: ${method} ${path} -> ${got}${got === status ? '' : ' (expected ' + status + ')'}`);
}

console.log('\n3. What each person can read in ServiceNow itself (their own login on the REST API)');
const all = await snCount(env.SERVICENOW_USER, env.SERVICENOW_PASSWORD);
note(all.status === 200 && all.total > 0, `the integration user reads ${all.total} incidents (the whole table)`);
for (const email of ['ananya@icc.com', 'rohan@icc.com']) {
  const mine = await snCount(email, PASSWORD, `caller_id.user_name=${email}`);
  const seen = await snCount(email, PASSWORD);
  note(seen.status === 200 && seen.total === mine.total && seen.total < all.total, `${email} reads ${seen.total} incidents, all of them their own (${mine.total}); the table has ${all.total}`);
}
const other = await snCount('ananya@icc.com', PASSWORD, 'caller_id.user_name=rohan@icc.com');
note(other.total === 0, `ananya@icc.com asking for rohan's incidents gets ${other.total}`);
for (const email of ['kavya@icc.com', 'neha@icc.com', 'sai@icc.com', 'mohit@icc.com']) {
  const seen = await snCount(email, PASSWORD);
  note(seen.status === 200 && seen.total === all.total, `${email} reads all ${seen.total} incidents (a person with itil sees everything)`);
}

console.log(failed === 0 ? '\nAll checks passed.' : `\n${failed} check(s) FAILED.`);
process.exit(failed === 0 ? 0 : 1);
