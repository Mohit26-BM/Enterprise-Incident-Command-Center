import { useState } from 'react';
import { MenuItem, TextField } from '@mui/material';
import { useMarkDuplicate, useProblems } from '../../../api/problems';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import type { ProblemDialogProps } from './types';

/** Mark duplicate: choose the original problem. This one is closed and its incidents are linked to the original. */
export function DuplicateDialog({ problem, open, onClose, onDone }: ProblemDialogProps) {
  const mark = useMarkDuplicate();
  const list = useProblems({ page: 0, size: 100 });
  const [originalId, setOriginalId] = useState<number | ''>('');
  useOnOpen(open, () => {
    setOriginalId('');
    mark.reset();
  });

  const candidates = (list.data?.items ?? []).filter((p) => p.id !== problem.id && p.resolutionCode !== 'DUPLICATE');
  const submit = () => {
    if (originalId === '') return;
    mark.mutate(
      { id: problem.id, duplicateOfId: originalId },
      closeWith(`${problem.number} was closed as a duplicate.`, onDone, onClose)
    );
  };

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={<>Mark {problem.number} as a duplicate</>}
      error={mark.error}
      pending={mark.isPending}
      canSubmit={originalId !== ''}
      submitLabel="Mark duplicate"
      onSubmit={submit}
    >
      <TextField select label="Duplicate of" value={originalId} onChange={(e) => setOriginalId(Number(e.target.value))} autoFocus required helperText="The problem that already covers this one.">
        {candidates.map((p) => (
          <MenuItem key={p.id} value={p.id}>
            {p.number} - {p.title}
          </MenuItem>
        ))}
      </TextField>
    </FormDialog>
  );
}
