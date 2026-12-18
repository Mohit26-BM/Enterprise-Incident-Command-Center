import { useState } from 'react';
import { TextField, Typography } from '@mui/material';
import { useSimpleStep, type SimpleStep } from '../../../api/problems';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import type { ProblemDialogProps } from './types';

const SIMPLE_CONFIRM: Partial<Record<SimpleStep, { title: string; text: string; button: string; done: string }>> = {
  CANCEL: { title: 'Cancel', text: 'The problem is closed as canceled. This does not delete it.', button: 'Cancel the problem', done: 'was canceled.' },
  RE_ANALYZE: { title: 'Re-analyze', text: 'The problem goes back to root cause analysis. The cause and fix notes are kept.', button: 'Re-analyze', done: 'is back in root cause analysis.' },
};

/** Asks for a confirmation before the two steps that are hard to undo or reopen a problem. */
export function ConfirmStepDialog({ problem, step, open, onClose, onDone }: ProblemDialogProps & { step: 'CANCEL' | 'RE_ANALYZE' }) {
  const run = useSimpleStep();
  const [reason, setReason] = useState('');
  useOnOpen(open, () => {
    run.reset();
    setReason('');
  });
  const text = SIMPLE_CONFIRM[step]!;
  const needsReason = step === 'CANCEL';

  const submit = () => run.mutate({ id: problem.id, step, reason: needsReason ? reason.trim() : undefined }, closeWith(`${problem.number} ${text.done}`, onDone, onClose));

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      maxWidth="xs"
      title={<>{text.title} {problem.number}?</>}
      error={run.error}
      pending={run.isPending}
      canSubmit={!needsReason || reason.trim().length > 0}
      submitLabel={text.button}
      submitColor={step === 'CANCEL' ? 'error' : 'primary'}
      cancelLabel="Keep it as it is"
      onSubmit={submit}
    >
      <Typography>{text.text}</Typography>
      {needsReason && (
        <TextField label="Reason for canceling" value={reason} onChange={(e) => setReason(e.target.value)} multiline minRows={2} required autoFocus slotProps={{ htmlInput: { maxLength: 4000 } }} helperText="ServiceNow requires a canceled reason." />
      )}
    </FormDialog>
  );
}
