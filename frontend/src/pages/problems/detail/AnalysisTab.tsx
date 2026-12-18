import { Box, Chip, Typography } from '@mui/material';
import type { Problem } from '../../../api/problems';
import { FormRow } from '../../../components/record';

/** The "Analysis information" tab: the root cause as it was written when the Fix step was pressed. */
export function AnalysisTab({ problem }: { problem: Problem }) {
  return (
    <Box sx={{ p: 3 }}>
      <Typography variant="h6" component="h2" gutterBottom>
        Root cause (RCA)
      </Typography>
      {problem.rootCause || problem.fixNotes || problem.workaround ? (
        <Box sx={{ display: 'grid', gap: 1.5 }}>
          <FormRow label="Cause notes" wide>
            {problem.rootCause ?? '-'}
          </FormRow>
          <FormRow label="Category" wide>
            {problem.rootCauseCategory ?? '-'}
          </FormRow>
          <FormRow label="Workaround" wide>
            {problem.workaround ?? '-'}
            {problem.workaroundApplied && <Chip size="small" color="success" variant="outlined" label="Applied" sx={{ ml: 1 }} />}
          </FormRow>
          <FormRow label="Fix notes" wide>
            {problem.fixNotes ?? '-'}
          </FormRow>
        </Box>
      ) : (
        <Typography color="text.secondary">No root cause has been recorded yet. It is written when the Fix step is pressed.</Typography>
      )}
    </Box>
  );
}
