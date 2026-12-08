/**
 * Who may open which page, and which menu each role sees. One table, used by the menu and by the route guards,
 * so the two can never disagree.
 *
 * The backend stays the authority: it answers 403 or 404 for anything a role may not do. This table only decides
 * what the interface offers. The roles are the contract's own values (generated from the Assignment service).
 *
 * A person can have several roles (D50), for example a major incident manager who is also an engineer of a team.
 * `role` is the main one (the highest); `roles` is the full list. The menu and the guards use the list.
 */
import type { components } from '../api/generated/assignment';

export type Role = NonNullable<components['schemas']['UserResponse']['role']>;

/** What the screens need to know about a person's roles. */
export interface HasRoles {
  role: Role;
  roles?: Role[];
}

/** Highest first. The main role of a person is the first of their roles in this order. */
export const ROLE_ORDER: Role[] = ['ADMIN', 'MAJOR_INCIDENT_MANAGER', 'PROBLEM_MANAGER', 'SUPPORT_ENGINEER', 'EMPLOYEE'];

/** All the person's roles, main role first, in the fixed order. An older login without a list has just its one role. */
export const rolesOf = (user: HasRoles): Role[] => {
  const own = new Set<Role>([user.role, ...(user.roles ?? [])]);
  return ROLE_ORDER.filter((role) => own.has(role));
};

/** True when the person has at least one of these roles. */
export const hasRole = (user: HasRoles, ...wanted: Role[]): boolean => rolesOf(user).some((role) => wanted.includes(role));

export const ROLE_LABEL: Record<Role, string> = {
  EMPLOYEE: 'Employee',
  SUPPORT_ENGINEER: 'Support engineer',
  ADMIN: 'Administrator',
  MAJOR_INCIDENT_MANAGER: 'Major incident manager',
  PROBLEM_MANAGER: 'Problem manager',
};

export interface NavItem {
  path: string;
  label: string;
  /** false while the screen is not built yet (F2 and later): the menu shows it as "soon" and does not open it. */
  ready: boolean;
}

const home: NavItem = { path: '/', label: 'Home', ready: true };

const MENU: Record<Role, NavItem[]> = {
  EMPLOYEE: [
    home,
    { path: '/incidents', label: 'My incidents', ready: true },
    { path: '/incidents/new', label: 'Report an incident', ready: true },
  ],
  SUPPORT_ENGINEER: [
    home,
    { path: '/incidents', label: 'Incident queue', ready: true },
    { path: '/major-incidents', label: 'Major incidents', ready: true },
    { path: '/problems', label: 'Problems', ready: true },
  ],
  MAJOR_INCIDENT_MANAGER: [
    home,
    { path: '/dashboard', label: 'Dashboard', ready: true },
    { path: '/incidents', label: 'Incidents', ready: true },
    { path: '/major-incidents', label: 'Major incidents', ready: true },
    { path: '/problems', label: 'Problems', ready: true },
  ],
  PROBLEM_MANAGER: [
    home,
    { path: '/dashboard', label: 'Dashboard', ready: true },
    { path: '/incidents', label: 'All incidents', ready: true },
    { path: '/major-incidents', label: 'Major incidents', ready: true },
    { path: '/problems', label: 'Problems and RCA', ready: true },
  ],
  ADMIN: [
    home,
    { path: '/dashboard', label: 'Dashboard', ready: true },
    { path: '/incidents', label: 'All incidents', ready: true },
    { path: '/major-incidents', label: 'Major incidents', ready: true },
    { path: '/problems', label: 'Problems and RCA', ready: true },
    { path: '/admin/rules', label: 'Assignment rules', ready: true },
    { path: '/admin/audit', label: 'Audit trails', ready: true },
  ],
};

/** The menu of a person: the pages of all their roles, each once, in the order of the roles (the main role's label wins). */
export const menuFor = (user: HasRoles): NavItem[] => {
  const seen = new Set<string>();
  const items: NavItem[] = [];
  for (const role of rolesOf(user)) {
    for (const item of MENU[role]) {
      if (!seen.has(item.path)) {
        seen.add(item.path);
        items.push(item);
      }
    }
  }
  return items;
};

/** Every page except Home, with the roles that have it in their menu. Used to build the guarded routes. */
export function guardedPages(): { path: string; label: string; roles: Role[] }[] {
  const pages = new Map<string, { path: string; label: string; roles: Role[] }>();
  for (const role of ROLE_ORDER) {
    for (const item of MENU[role]) {
      if (item.path === '/') continue;
      const page = pages.get(item.path) ?? { path: item.path, label: item.label, roles: [] };
      page.roles.push(role);
      pages.set(item.path, page);
    }
  }
  return [...pages.values()];
}

/** What each role can do, in plain words, for the home page. */
export const ROLE_ABILITIES: Record<Role, string[]> = {
  EMPLOYEE: ['Report an incident', 'Follow your own incidents', 'Add comments to your incidents'],
  SUPPORT_ENGINEER: [
    'Work the queue of your team: accept, add work notes, resolve, close, reassign',
    'Escalate a priority 1 incident to a major incident and add updates to it',
    'Create problems',
  ],
  MAJOR_INCIDENT_MANAGER: [
    'Run major incidents: move them through Mitigating, Resolved and Closed, and post updates',
    'Work the queue of your team like an engineer',
    'See the dashboard',
  ],
  PROBLEM_MANAGER: [
    'Run problems: assess, confirm, fix, resolve and complete them',
    'Record the root cause (RCA) and the corrective actions',
    'See the dashboard',
  ],
  ADMIN: ['See the dashboard and the audit trails', 'Change the assignment rules', 'Everything the managers can do, until the roles are fully split'],
};

/** The abilities of all the person's roles, each once. */
export const abilitiesFor = (user: HasRoles): string[] => [...new Set(rolesOf(user).flatMap((role) => ROLE_ABILITIES[role]))];
