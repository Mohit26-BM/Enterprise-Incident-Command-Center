import { Link as RouterLink, useNavigate } from 'react-router-dom';
import { Button, LinearProgress, Paper, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField, Typography } from '@mui/material';
import type { useIncidents } from '../../../api/incidents';
import type { AuthUser } from '../../../auth/storage';
import { ErrorAlert, ListSkeleton, StateChip, changedRowStyle, formatDateTime, timeAgo } from '../../../components/common';
import { EmptyState } from '../../../components/illustrations';
import { ListPagination } from '../../../components/ListPagination';
import { Breadcrumb } from '../../../components/record';
import { PRIORITY_LABEL, listTitleFor } from '../rules';
import { StateFilter } from './StateFilter';
import type { IncidentFilters } from './useIncidentFilters';

interface ListProps {
  user: AuthUser;
  filters: IncidentFilters;
  incidents: ReturnType<typeof useIncidents>;
}

/** The employee sees a simple list of their own requests: what, state, and how long ago it changed. */
export function EmployeeRequests({ user, filters, incidents }: ListProps) {
  const navigate = useNavigate();
  const rows = incidents.data?.items ?? [];

  return (
    <Stack spacing={2}>
      <Breadcrumb items={[{ label: 'Home', to: '/' }, { label: 'Requests' }]} />
      <Paper>
        <Stack direction="row" spacing={2} sx={{ alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', p: 2, borderBottom: 1, borderColor: 'divider' }} useFlexGap>
          <Typography variant="h5" component="h1">
            {listTitleFor(user)}
          </Typography>
          <Button variant="contained" component={RouterLink} to="/incidents/new">
            Report an incident
          </Button>
        </Stack>
        <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ p: 2, justifyContent: 'flex-end' }}>
          <StateFilter value={filters.state} onChange={filters.changeState} minWidth={180} />
          <TextField size="small" label="Search number or text" value={filters.search} onChange={(e) => filters.setSearch(e.target.value)} sx={{ minWidth: { md: 320 } }} />
        </Stack>
        <ErrorAlert error={incidents.error} />
        {incidents.isFetching && <LinearProgress />}
        <TableContainer>
          <Table size="small" aria-label="Incidents">
            <TableHead>
              <TableRow>
                <TableCell>Incident</TableCell>
                <TableCell>State</TableCell>
                <TableCell>Updated</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {rows.map((incident) => (
                <TableRow key={`${incident.id}-${incident.updatedAt}`} hover sx={{ cursor: 'pointer', ...changedRowStyle(incident.updatedAt) }} onClick={() => navigate(`/incidents/${incident.id}`)}>
                  <TableCell>
                    <RouterLink to={`/incidents/${incident.id}`} onClick={(e) => e.stopPropagation()}>
                      {incident.shortDescription}
                    </RouterLink>
                    <Typography variant="caption" color="text.secondary" component="div">
                      {incident.number}
                    </Typography>
                    <Typography variant="caption" color="text.secondary" component="div">
                      {incident.priority} - {PRIORITY_LABEL[incident.priority] ?? ''}
                    </Typography>
                  </TableCell>
                  <TableCell>
                    <StateChip state={incident.state} />
                  </TableCell>
                  <TableCell title={formatDateTime(incident.updatedAt)}>{timeAgo(incident.updatedAt)}</TableCell>
                </TableRow>
              ))}
              {!incidents.isLoading && rows.length === 0 && (
                <TableRow>
                  <TableCell colSpan={3}>
                    <EmptyState message="No incidents match." />
                  </TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>
        </TableContainer>
        {incidents.isLoading && <ListSkeleton />}
        <ListPagination count={incidents.data?.total ?? 0} paging={filters.paging} />
      </Paper>
    </Stack>
  );
}
