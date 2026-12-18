import { useIncidents } from '../../api/incidents';
import { useAuth } from '../../auth/AuthContext';
import { EmployeeRequests } from './list/EmployeeRequests';
import { StaffIncidentList } from './list/StaffIncidentList';
import { useIncidentFilters } from './list/useIncidentFilters';
import { scopesFor } from './rules';

/**
 * The incident list, the same screen for every role. What differs is decided by the role:
 * the title, the scopes offered (an employee only sees their own incidents) and the default scope.
 * An employee gets a simple list of requests, everybody else the full table.
 */
export function IncidentListPage() {
  const { user } = useAuth();
  const filters = useIncidentFilters((user ? scopesFor(user)[0] : undefined) ?? 'mine');
  const incidents = useIncidents({ scope: filters.scope, state: filters.state || undefined, q: filters.q, page: filters.paging.page, size: filters.paging.size });

  if (!user) return null;
  return user.role === 'EMPLOYEE' ? (
    <EmployeeRequests user={user} filters={filters} incidents={incidents} />
  ) : (
    <StaffIncidentList user={user} filters={filters} incidents={incidents} />
  );
}
