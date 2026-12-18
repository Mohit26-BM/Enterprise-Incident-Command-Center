import { useUsers } from '../../../api/lookups';

/** Everyone who can work on a problem (not employees). */
export function useAssignees() {
  const users = useUsers();
  return (users.data ?? []).filter((u) => u.role !== 'EMPLOYEE');
}
