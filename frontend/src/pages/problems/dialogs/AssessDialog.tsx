import { useState } from 'react';
import { MenuItem, TextField } from '@mui/material';
import { useAssessProblem } from '../../../api/problems';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import type { ProblemDialogProps } from './types';
import { useAssignees } from './useAssignees';

/** Assess: an assignee is required (the problem already has one when it was created with an assignee). */
export function AssessDialog({ problem, open, onClose, onDone }: ProblemDialogProps) {
  const assess = useAssessProblem();
  const assignees = useAssignees();
  const [assignedToId, setAssignedToId] = useState<number | ''>('');
  useOnOpen(open, () => {
    setAssignedToId(problem.assignedToId ?? '');
    assess.reset();
  });

  const submit = () =>
    assess.mutate(
      { id: problem.id, assignedToId: assignedToId === '' ? undefined : assignedToId },
      closeWith(`${problem.number} is being assessed.`, onDone, onClose)
    );

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={<>Assess {problem.number}</>}
      error={assess.error}
      pending={assess.isPending}
      canSubmit={assignedToId !== ''}
      submitLabel="Assess"
      onSubmit={submit}
    >
      <TextField select label="Assigned to" value={assignedToId} onChange={(e) => setAssignedToId(Number(e.target.value))} autoFocus required helperText="Who analyses this problem.">
        {assignees.map((u) => (
          <MenuItem key={u.id} value={u.id}>
            {u.fullName}
          </MenuItem>
        ))}
      </TextField>
    </FormDialog>
  );
}
