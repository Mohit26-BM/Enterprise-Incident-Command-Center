import { useState } from 'react';
import { Checkbox, FormControlLabel, TextField, Typography } from '@mui/material';
import { useAcceptRisk } from '../../../api/problems';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import type { ProblemDialogProps } from './types';

/** Accept risk: closes the problem. If a workaround was put in place, it must be described. */
export function AcceptRiskDialog({ problem, open, onClose, onDone }: ProblemDialogProps) {
  const accept = useAcceptRisk();
  const [applied, setApplied] = useState(false);
  const [workaround, setWorkaround] = useState('');
  const [reason, setReason] = useState('');
  useOnOpen(open, () => {
    setReason('');
    setApplied(false);
    setWorkaround(problem.workaround ?? '');
    accept.reset();
  });

  const valid = workaround.length <= 4000 && reason.trim().length > 0 && reason.length <= 4000 && (!applied || workaround.trim().length > 0);
  const submit = () =>
    accept.mutate(
      { id: problem.id, body: { workaroundApplied: applied, workaround: workaround.trim() || undefined, reason: reason.trim() } },
      closeWith(`${problem.number} was closed: the risk is accepted.`, onDone, onClose)
    );

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={<>Accept the risk of {problem.number}</>}
      error={accept.error}
      pending={accept.isPending}
      canSubmit={valid}
      submitLabel="Accept risk"
      onSubmit={submit}
    >
      <Typography variant="body2" color="text.secondary">
        The problem will be closed without a fix. Do this only when living with it is the decision.
      </Typography>
      <TextField label="Reason for accepting the risk" value={reason} onChange={(e) => setReason(e.target.value)} multiline minRows={2} required autoFocus helperText="ServiceNow keeps this as the risk accepted reason. The cause notes must already be on the problem." />
      <FormControlLabel control={<Checkbox checked={applied} onChange={(e) => setApplied(e.target.checked)} />} label="A workaround has been applied" />
      <TextField label="Workaround" value={workaround} onChange={(e) => setWorkaround(e.target.value)} multiline minRows={2} required={applied} helperText={applied ? 'Required when a workaround has been applied.' : 'Optional.'} />
    </FormDialog>
  );
}
