import { useState } from 'react';
import { TextField } from '@mui/material';
import { useReopenIncident } from '../../../api/incidents';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import type { IncidentDialogProps } from './types';

/** Reopen: the incident goes back to work. The reason is required and is saved as a comment, so the history shows why. */
export function ReopenDialog({ incident, open, onClose, onDone }: IncidentDialogProps) {
  const reopen = useReopenIncident();
  const [reason, setReason] = useState('');
  useOnOpen(open, () => {
    setReason('');
    reopen.reset();
  });

  const valid = reason.trim().length > 0 && reason.length <= 4000;
  const submit = () =>
    reopen.mutate(
      { id: incident.id, body: { reason: reason.trim() } },
      closeWith(`${incident.number} was reopened.`, onDone, onClose)
    );

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={<>Reopen {incident.number}</>}
      error={reopen.error}
      pending={reopen.isPending}
      canSubmit={valid}
      submitLabel="Reopen"
      onSubmit={submit}
    >
      <TextField label="Why is it reopened?" value={reason} onChange={(e) => setReason(e.target.value)} multiline minRows={3} helperText="Saved as a comment. For example: the problem came back." autoFocus required />
    </FormDialog>
  );
}
