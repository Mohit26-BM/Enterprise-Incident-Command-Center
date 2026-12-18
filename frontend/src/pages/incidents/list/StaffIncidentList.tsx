import { Link as RouterLink, useNavigate } from 'react-router-dom';
import { LinearProgress, Paper, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField, ToggleButton, ToggleButtonGroup, Typography } from '@mui/material';
import type { IncidentScope, useIncidents } from '../../../api/incidents';
import { useNames } from '../../../api/lookups';
import type { AuthUser } from '../../../auth/storage';
import { ErrorAlert, ListSkeleton, PriorityDot, StateChip, changedRowStyle, formatDateTime } from '../../../components/common';
import { EmptyState } from '../../../components/illustrations';
import { ListPagination } from '../../../components/ListPagination';
import { STRIP } from '../../../theme';
import { SCOPE_LABEL, listTitleFor, scopesFor } from '../rules';
import { StateFilter } from './StateFilter';
import type { IncidentFilters } from './useIncidentFilters';

interface ListProps {
  user: AuthUser;
  filters: IncidentFilters;
  incidents: ReturnType<typeof useIncidents>;
}

/** The table that engineers, managers and the administrator see: the scopes of their role, a state filter, a search and all the columns. */
export function StaffIncidentList({ user, filters, incidents }: ListProps) {
  const navigate = useNavigate();
  const { teamName, userName } = useNames();
  const scopes = scopesFor(user);
  const rows = incidents.data?.items ?? [];

  return (
    <Stack spacing={2}>
      <Typography variant="h5" component="h1">
        {listTitleFor(user)}
      </Typography>

      <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ alignItems: { md: 'center' }, bgcolor: STRIP, border: 1, borderColor: 'divider', borderRadius: 1.5, px: 2, py: 1.5 }}>
        {scopes.length > 1 && (
          <ToggleButtonGroup
            exclusive
            size="small"
            value={filters.scope}
            aria-label="Which incidents"
            onChange={(_, value: IncidentScope | null) => {
              if (value) filters.changeScope(value);
            }}
          >
            {scopes.map((s) => (
              <ToggleButton key={s} value={s}>
                {SCOPE_LABEL[s]}
              </ToggleButton>
            ))}
          </ToggleButtonGroup>
        )}
        <StateFilter value={filters.state} onChange={filters.changeState} minWidth={160} />
        <TextField size="small" label="Search number or text" value={filters.search} onChange={(e) => filters.setSearch(e.target.value)} sx={{ flexGrow: 1, maxWidth: 420 }} />
      </Stack>

      <ErrorAlert error={incidents.error} />

      <Paper>
        {incidents.isFetching && <LinearProgress />}
        <TableContainer>
          <Table size="small" stickyHeader aria-label="Incidents">
            <TableHead>
              <TableRow>
                <TableCell>Number</TableCell>
                <TableCell>Opened</TableCell>
                <TableCell>Short description</TableCell>
                <TableCell>Priority</TableCell>
                <TableCell>State</TableCell>
                <TableCell>Category</TableCell>
                <TableCell>Team</TableCell>
                <TableCell>Assigned to</TableCell>
                <TableCell>Updated</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {rows.map((incident) => (
                <TableRow key={`${incident.id}-${incident.updatedAt}`} hover sx={{ cursor: 'pointer', ...changedRowStyle(incident.updatedAt) }} onClick={() => navigate(`/incidents/${incident.id}`)}>
                  <TableCell>
                    <RouterLink to={`/incidents/${incident.id}`} onClick={(e) => e.stopPropagation()}>
                      {incident.number}
                    </RouterLink>
                  </TableCell>
                  <TableCell sx={{ whiteSpace: 'nowrap', color: 'text.secondary', fontSize: 13 }}>{formatDateTime(incident.createdAt).slice(0, 16)}</TableCell>
                  <TableCell sx={{ minWidth: 260, maxWidth: 380 }}>{incident.shortDescription}</TableCell>
                  <TableCell>
                    <PriorityDot priority={incident.priority} />
                  </TableCell>
                  <TableCell>
                    <StateChip state={incident.state} />
                  </TableCell>
                  <TableCell>{incident.category}</TableCell>
                  <TableCell>{teamName(incident.assignedTeamId)}</TableCell>
                  <TableCell>{incident.assignedToId == null ? '(empty)' : userName(incident.assignedToId)}</TableCell>
                  <TableCell sx={{ whiteSpace: 'nowrap', color: 'text.secondary', fontSize: 13 }} title={formatDateTime(incident.updatedAt)}>
                    {formatDateTime(incident.updatedAt).slice(0, 16)}
                  </TableCell>
                </TableRow>
              ))}
              {!incidents.isLoading && rows.length === 0 && (
                <TableRow>
                  <TableCell colSpan={9}>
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
