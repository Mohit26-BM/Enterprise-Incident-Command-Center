import { Box, Paper, Stack, Typography } from '@mui/material';
import type { MajorIncident } from '../../../api/majorIncidents';
import { MajorStatusChip, formatDateTime } from '../../../components/common';
import { StatusBar } from '../../../components/record';
import { MAJOR_STATUSES, MAJOR_STATUS_LABEL } from '../rules';

interface MajorBannerProps {
  major: MajorIncident;
  commanderName: string;
  declaredBy: string;
  /** The priority of the incident, as text, or '' while it is loading. */
  priorityText: string;
  /** True while the clock runs (the major incident is not resolved yet). */
  running: boolean;
  duration: string;
  /** The person may move the status and there is a next step: show the hint about one step at a time. */
  showStepHint: boolean;
  /** There is no next status: the major incident is closed. */
  closed: boolean;
}

/** The top card of a major incident: the status bar, the summary line, the status and the duration clock. */
export function MajorBanner({ major, commanderName, declaredBy, priorityText, running, duration, showStepHint, closed }: MajorBannerProps) {
  return (
    <Paper>
      <StatusBar steps={MAJOR_STATUSES.map((s) => ({ key: s, label: MAJOR_STATUS_LABEL[s] }))} active={MAJOR_STATUSES.indexOf(major.status)} />
      <Box sx={{ display: 'flex', gap: 3, flexWrap: 'wrap', alignItems: 'flex-start', p: 3 }}>
        <Box sx={{ flex: '1 1 320px', minWidth: 0 }}>
          <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', flexWrap: 'wrap', mb: 0.5 }} useFlexGap>
            <Typography variant="h5" component="h2">
              {major.summary}
            </Typography>
            <Box component="span" sx={{ bgcolor: 'error.main', color: '#fff', px: 1.25, py: 0.25, borderRadius: 0.5, fontWeight: 700, fontSize: 14 }}>
              Major incident
            </Box>
          </Stack>
          <Typography variant="body2" color="text.secondary">
            Declared {formatDateTime(major.declaredAt)} &bull; Commander: {commanderName} &bull; Declared by: {declaredBy}
            {priorityText}
          </Typography>
        </Box>
        <Box sx={{ textAlign: 'right' }}>
          <Typography variant="caption" color="text.secondary" sx={{ display: 'block' }}>
            Status
          </Typography>
          <MajorStatusChip status={major.status} />
        </Box>
        <Box sx={{ textAlign: 'right' }}>
          <Typography variant="caption" color="text.secondary" sx={{ display: 'block' }}>
            Duration {running ? '' : '(stopped when resolved)'}
          </Typography>
          <Typography component="div" aria-label={`Duration ${duration}`} sx={{ fontSize: 26, fontWeight: 700, fontVariantNumeric: 'tabular-nums', lineHeight: 1.1 }}>
            {duration}
          </Typography>
          <Typography variant="caption" color="text.secondary">
            DD:HH:MM:SS
          </Typography>
        </Box>
      </Box>
      {showStepHint && (
        <Typography variant="caption" color="text.secondary" sx={{ display: 'block', px: 3, pb: 2 }}>
          The status moves one step at a time and never back.
        </Typography>
      )}
      {closed && (
        <Typography color="text.secondary" sx={{ px: 3, pb: 2 }}>
          This major incident is closed.
        </Typography>
      )}
    </Paper>
  );
}
