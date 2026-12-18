import { Link as RouterLink } from 'react-router-dom';
import { Alert, Box, Chip, Paper, Stack } from '@mui/material';
import type { Incident } from '../../../api/incidents';
import { PriorityChip, StateChip, formatDateTime } from '../../../components/common';
import { FormRow, RecordForm } from '../../../components/record';
import { HOLD_REASON_LABEL, PRIORITY_LABEL, STATE_LABEL, levelLabel } from '../rules';

interface IncidentSummaryProps {
  incident: Incident;
  userName: (id?: number | null) => string;
  teamName: (id?: number | null) => string;
}

/** The record of an incident: the chips, the form and, once it is resolved, how it was resolved. */
export function IncidentSummary({ incident, userName, teamName }: IncidentSummaryProps) {
  return (
    <Paper>
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', flexWrap: 'wrap', px: 3, pt: 2 }} useFlexGap>
        <StateChip state={incident.state} />
        <PriorityChip priority={incident.priority} />
        {incident.majorIncidentId != null && (
          <Chip size="small" color="error" variant="outlined" clickable component={RouterLink} to={`/major-incidents/${incident.majorIncidentId}`} label={`Major incident #${incident.majorIncidentId}`} />
        )}
      </Stack>
      <RecordForm beside>
        <FormRow label="Short description" wide>
          {incident.shortDescription}
        </FormRow>
        <FormRow label="Description" wide>
          {incident.description}
        </FormRow>
        <FormRow label="Number">{incident.number}</FormRow>
        <FormRow label="State">{STATE_LABEL[incident.state]}</FormRow>
        {incident.holdReason && <FormRow label="On hold reason">{HOLD_REASON_LABEL[incident.holdReason]}</FormRow>}
        <FormRow label="Category">{incident.category}</FormRow>
        <FormRow label="Subcategory">{incident.subcategory ?? '-'}</FormRow>
        <FormRow label="Impact">{levelLabel(incident.impact)}</FormRow>
        <FormRow label="Reported by">{userName(incident.reporterId)}</FormRow>
        <FormRow label="Urgency">{levelLabel(incident.urgency)}</FormRow>
        <FormRow label="Team">{teamName(incident.assignedTeamId)}</FormRow>
        <FormRow label="Priority">{`${incident.priority} - ${PRIORITY_LABEL[incident.priority] ?? ''}`}</FormRow>
        <FormRow label="Assigned to">{incident.assignedToId == null ? 'Nobody yet' : userName(incident.assignedToId)}</FormRow>
        <FormRow label="Created">{formatDateTime(incident.createdAt)}</FormRow>
        <FormRow label="Last updated">{formatDateTime(incident.updatedAt)}</FormRow>
        {incident.resolvedAt && <FormRow label="Resolved">{formatDateTime(incident.resolvedAt)}</FormRow>}
        {incident.closedAt && <FormRow label="Closed">{formatDateTime(incident.closedAt)}</FormRow>}
      </RecordForm>

      {incident.resolutionCode && (incident.state === 'RESOLVED' || incident.state === 'CLOSED') && (
        <Box sx={{ px: 3, pb: 3 }}>
          <Alert severity="success" icon={false}>
            <strong>Resolution: {incident.resolutionCode}</strong>
            <br />
            {incident.resolutionNotes}
          </Alert>
        </Box>
      )}
    </Paper>
  );
}
