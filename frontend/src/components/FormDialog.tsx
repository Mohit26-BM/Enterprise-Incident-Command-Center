import { useEffect, type ReactNode } from 'react';
import { Button, CircularProgress, Dialog, DialogActions, DialogContent, DialogTitle, Stack } from '@mui/material';
import { ErrorAlert } from './common';

interface FormDialogProps {
  open: boolean;
  onClose: () => void;
  title: ReactNode;
  maxWidth?: 'xs' | 'sm';
  /** Shown above the error, for a sentence that explains the action. */
  intro?: ReactNode;
  error?: unknown;
  pending: boolean;
  canSubmit?: boolean;
  submitLabel: string;
  submitColor?: 'primary' | 'error';
  cancelLabel?: string;
  onSubmit: () => void;
  children?: ReactNode;
}

/** The frame every action dialog shares: title, the server's refusal, the fields, and the two buttons with a spinner while it runs. */
export function FormDialog({ open, onClose, title, maxWidth = 'sm', intro, error, pending, canSubmit = true, submitLabel, submitColor = 'primary', cancelLabel = 'Close', onSubmit, children }: FormDialogProps) {
  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth={maxWidth}>
      <DialogTitle>{title}</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ pt: 1 }}>
          {intro}
          <ErrorAlert error={error} />
          {children}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={pending}>
          {cancelLabel}
        </Button>
        <Button variant="contained" color={submitColor} onClick={onSubmit} disabled={!canSubmit || pending}>
          {pending ? <CircularProgress size={22} color="inherit" /> : submitLabel}
        </Button>
      </DialogActions>
    </Dialog>
  );
}

/** Runs reset every time the dialog opens, so that nothing typed or refused last time is still there. */
export function useOnOpen(open: boolean, reset: () => void) {
  useEffect(() => {
    if (open) reset();
  }, [open]);
}

/** What happens when the server accepted the change: the page shows the message and the dialog closes. */
export function closeWith(message: string, onDone: (message: string) => void, onClose: () => void) {
  return {
    onSuccess: () => {
      onDone(message);
      onClose();
    },
  };
}
