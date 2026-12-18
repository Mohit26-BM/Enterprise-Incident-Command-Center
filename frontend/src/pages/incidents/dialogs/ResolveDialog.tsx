import { useState } from 'react';
import { MenuItem, TextField } from '@mui/material';
import { useResolveIncident } from '../../../api/incidents';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import { RESOLUTION_CODES } from '../rules';
import type { IncidentDialogProps } from './types';

/** Resolve: the engineer who accepted the incident gives a resolution code and notes (both required, as in ResolveRequest). */
export function ResolveDialog({ incident, open, onClose, onDone }: IncidentDialogProps) {
  const resolve = useResolveIncident();
  const [code, setCode] = useState('');
  const [notes, setNotes] = useState('');
  useOnOpen(open, () => {
    setCode('');
    setNotes('');
    resolve.reset();
  });

  const valid = code !== '' && notes.trim().length > 0 && notes.length <= 4000;
  const submit = () =>
    resolve.mutate(
      { id: incident.id, body: { resolutionCode: code.trim(), resolutionNotes: notes.trim() } },
      closeWith(`${incident.number} was resolved.`, onDone, onClose)
    );

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={<>Resolve {incident.number}</>}
      error={resolve.error}
      pending={resolve.isPending}
      canSubmit={valid}
      submitLabel="Resolve"
      cancelLabel="Cancel"
      onSubmit={submit}
    >
      <TextField select label="Resolution code" value={code} onChange={(e) => setCode(e.target.value)} helperText="Choose how it was resolved." autoFocus required>
        {RESOLUTION_CODES.map((c) => (
          <MenuItem key={c} value={c}>
            {c}
          </MenuItem>
        ))}
      </TextField>
      <TextField label="Resolution notes" value={notes} onChange={(e) => setNotes(e.target.value)} multiline minRows={3} helperText="What was done to fix it?" required />
    </FormDialog>
  );
}
