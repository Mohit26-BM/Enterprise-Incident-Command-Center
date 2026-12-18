import { useState } from 'react';
import { MenuItem, TextField } from '@mui/material';
import { useHoldIncident, type HoldReason } from '../../../api/incidents';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import { HOLD_REASONS, HOLD_REASON_LABEL } from '../rules';
import type { IncidentDialogProps } from './types';

/**
 * On hold: a reason is required. When waiting for the caller, a comment is required too, because the caller must be told
 * what is needed (the server saves it as a comment the caller can see).
 */
export function HoldDialog({ incident, open, onClose, onDone }: IncidentDialogProps) {
  const hold = useHoldIncident();
  const [reason, setReason] = useState<HoldReason | ''>('');
  const [comment, setComment] = useState('');
  useOnOpen(open, () => {
    setReason('');
    setComment('');
    hold.reset();
  });

  const needsComment = reason === 'AWAITING_CALLER';
  const valid = reason !== '' && comment.length <= 4000 && (!needsComment || comment.trim().length > 0);
  const submit = () => {
    if (reason === '') return;
    hold.mutate(
      { id: incident.id, body: { reason, comment: comment.trim() || undefined } },
      closeWith(`${incident.number} is on hold.`, onDone, onClose)
    );
  };

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={<>Put {incident.number} on hold</>}
      error={hold.error}
      pending={hold.isPending}
      canSubmit={valid}
      submitLabel="Put on hold"
      onSubmit={submit}
    >
      <TextField select label="On hold reason" value={reason} onChange={(e) => setReason(e.target.value as HoldReason)} autoFocus required>
        {HOLD_REASONS.map((r) => (
          <MenuItem key={r} value={r}>
            {HOLD_REASON_LABEL[r]}
          </MenuItem>
        ))}
      </TextField>
      <TextField
        label={needsComment ? 'Comment for the caller' : 'Work note (optional)'}
        value={comment}
        onChange={(e) => setComment(e.target.value)}
        multiline
        minRows={3}
        required={needsComment}
        helperText={needsComment ? 'Tell the caller what is needed. The caller can see this comment.' : 'Internal. Only the team sees it.'}
      />
    </FormDialog>
  );
}
