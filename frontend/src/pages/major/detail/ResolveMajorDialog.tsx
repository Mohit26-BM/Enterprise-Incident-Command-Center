import { useState } from 'react';
import { Button, Dialog, DialogActions, DialogContent, DialogTitle, Stack, TextField } from '@mui/material';
import { ErrorAlert } from '../../../components/common';
import { useOnOpen } from '../../../components/FormDialog';

interface ResolveMajorDialogProps {
  open: boolean;
  onClose: () => void;
  error: unknown;
  pending: boolean;
  /** Called with the notes (or undefined when none were written). */
  onResolve: (notes: string | undefined) => void;
}

/** Resolving a major incident first asks what was done: the notes are written on the incident. */
export function ResolveMajorDialog({ open, onClose, error, pending, onResolve }: ResolveMajorDialogProps) {
  const [notes, setNotes] = useState('');
  useOnOpen(open, () => setNotes(''));

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle>Resolve the major incident</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ pt: 1 }}>
          <ErrorAlert error={error} />
          <TextField label="Resolution notes (optional)" multiline minRows={3} value={notes} onChange={(e) => setNotes(e.target.value)} slotProps={{ htmlInput: { maxLength: 4000 } }} autoFocus />
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Back</Button>
        <Button variant="contained" disabled={pending} onClick={() => onResolve(notes.trim() || undefined)}>
          Resolve
        </Button>
      </DialogActions>
    </Dialog>
  );
}
