import { Link as RouterLink } from 'react-router-dom';
import { Paper, Stack, Typography } from '@mui/material';
import type { Incident } from '../../../api/incidents';
import type { MajorIncident } from '../../../api/majorIncidents';
import { formatDateTime } from '../../../components/common';
import { FormRow } from '../../../components/record';

interface MajorDetailsProps {
  major: MajorIncident;
  /** The incident this major incident covers, when it has loaded. */
  incident: Incident | undefined;
  commanderName: string;
  declaredBy: string;
}

/** The right-hand card: the facts of a major incident, one under the other. */
export function MajorDetails({ major, incident, commanderName, declaredBy }: MajorDetailsProps) {
  return (
    <Paper sx={{ p: 3 }}>
      <Typography variant="h6" component="h2" gutterBottom>
        Details
      </Typography>
      <Stack spacing={1.5}>
        <FormRow label="Incident" stacked>
          <RouterLink to={`/incidents/${major.incidentId}`}>{incident ? `${incident.number}: ${incident.shortDescription}` : `Incident ${major.incidentId}`}</RouterLink>
        </FormRow>
        <FormRow label="Business impact" stacked>
          {major.impactSummary}
        </FormRow>
        <FormRow label="Commander" stacked>
          {commanderName}
        </FormRow>
        <FormRow label="Declared by" stacked>
          {declaredBy}
        </FormRow>
        <FormRow label="Declared" stacked>
          {formatDateTime(major.declaredAt)}
        </FormRow>
        {major.resolvedAt && (
          <FormRow label="Resolved" stacked>
            {formatDateTime(major.resolvedAt)}
          </FormRow>
        )}
        {major.closedAt && (
          <FormRow label="Closed" stacked>
            {formatDateTime(major.closedAt)}
          </FormRow>
        )}
      </Stack>
    </Paper>
  );
}
