import { Link as RouterLink } from 'react-router-dom';
import { Chip, Paper, Stack, Typography } from '@mui/material';
import type { Incident } from '../../../api/incidents';
import type { MajorIncident } from '../../../api/majorIncidents';
import type { Problem } from '../../../api/problems';
import type { AuthUser } from '../../../auth/storage';
import { MajorStatusChip, PriorityChip, ProblemStatusChip, StateChip, formatDateTime } from '../../../components/common';
import { FormRow, RecordForm, StatusBar } from '../../../components/record';
import { PRIORITY_LABEL, levelLabel } from '../../incidents/rules';
import { PROBLEM_STATUSES, PROBLEM_STATUS_LABEL, RESOLUTION_LABEL, canRunProblems } from '../rules';

interface ProblemSummaryProps {
  problem: Problem;
  user: AuthUser;
  userName: (id?: number | null) => string;
  /** The major incident the problem belongs to, when it has one and it has loaded. */
  major: MajorIncident | undefined;
  /** The incidents the problem covers; `loading` while they are still being fetched. */
  linked: { incidents: Incident[]; loading: boolean };
}

/** The top card of a problem: the status bar, the chips and the record form. */
export function ProblemSummary({ problem, user, userName, major, linked }: ProblemSummaryProps) {
  return (
    <Paper>
      <StatusBar steps={PROBLEM_STATUSES.map((s) => ({ key: s, label: PROBLEM_STATUS_LABEL[s] }))} active={PROBLEM_STATUSES.indexOf(problem.status)} />
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', flexWrap: 'wrap', px: 3, pt: 2 }} useFlexGap>
        <ProblemStatusChip status={problem.status} />
        <PriorityChip priority={problem.priority} />
        {problem.resolutionCode && <Chip size="small" variant="outlined" label={RESOLUTION_LABEL[problem.resolutionCode]} />}
        {problem.reopenCount > 0 && <Chip size="small" variant="outlined" label={`Reopened ${problem.reopenCount}x`} />}
      </Stack>
      <RecordForm>
        <FormRow label="Number">{problem.number}</FormRow>
        <FormRow label="State">{PROBLEM_STATUS_LABEL[problem.status]}</FormRow>
        <FormRow label="Impact">{levelLabel(problem.impact)}</FormRow>
        <FormRow label="Urgency">{levelLabel(problem.urgency)}</FormRow>
        <FormRow label="Priority">{`${problem.priority} - ${PRIORITY_LABEL[problem.priority] ?? ''}`}</FormRow>
        <FormRow label="Assigned to">{problem.assignedToId == null ? 'Nobody yet' : userName(problem.assignedToId)}</FormRow>
        <FormRow label="Created by">{problem.createdById == null ? '-' : userName(problem.createdById)}</FormRow>
        <FormRow label="Created">{formatDateTime(problem.createdAt)}</FormRow>
        {problem.resolutionCode && <FormRow label="Resolution code">{RESOLUTION_LABEL[problem.resolutionCode]}</FormRow>}
        {problem.duplicateOfId != null && (
          <FormRow label="Duplicate of">
            <RouterLink to={`/problems/${problem.duplicateOfId}`}>Problem #{problem.duplicateOfId}</RouterLink>
          </FormRow>
        )}
        {problem.resolvedAt && <FormRow label="Resolved">{formatDateTime(problem.resolvedAt)}</FormRow>}
        {problem.closedAt && <FormRow label="Closed">{formatDateTime(problem.closedAt)}</FormRow>}
        <FormRow label="Major incident">
          {problem.majorIncidentId == null ? (
            'None'
          ) : (
            <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
              <RouterLink to={`/major-incidents/${problem.majorIncidentId}`}>#{problem.majorIncidentId}</RouterLink>
              {major && <MajorStatusChip status={major.status} />}
            </Stack>
          )}
        </FormRow>
        <FormRow label="Title" wide>
          {problem.title}
        </FormRow>
        <FormRow label="Description" wide>
          {problem.description}
        </FormRow>
        <FormRow label="Incidents of this problem" wide>
          <Stack spacing={0.5}>
            {linked.incidents.map((i) => (
              <Stack key={i.id} direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                <RouterLink to={`/incidents/${i.id}`}>{i.number}</RouterLink>
                <span>{i.shortDescription}</span>
                <StateChip state={i.state} />
              </Stack>
            ))}
            {linked.loading && <Typography color="text.secondary">Loading...</Typography>}
          </Stack>
        </FormRow>
      </RecordForm>
      {!canRunProblems(user) && problem.status !== 'CLOSED' && (
        <Typography variant="body2" color="text.secondary" sx={{ px: 3, pb: 3 }}>
          Only a problem manager moves a problem, edits it and manages the actions.
        </Typography>
      )}
    </Paper>
  );
}
