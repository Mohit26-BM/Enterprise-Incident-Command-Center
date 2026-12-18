import { useState } from 'react';
import { MenuItem, TextField } from '@mui/material';
import { useUpdateProblem } from '../../../api/problems';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import { LevelFields } from '../../../components/LevelFields';
import type { ProblemDialogProps } from './types';
import { useAssignees } from './useAssignees';

/** Edit: only the fields that changed are sent. The priority is recalculated by the server. */
export function EditProblemDialog({ problem, open, onClose, onDone }: ProblemDialogProps) {
  const update = useUpdateProblem();
  const assignees = useAssignees();
  const [impact, setImpact] = useState(problem.impact);
  const [urgency, setUrgency] = useState(problem.urgency);
  const [assignedToId, setAssignedToId] = useState<number | ''>(problem.assignedToId ?? '');
  const [causeNotes, setCauseNotes] = useState(problem.rootCause ?? '');
  const [fixNotes, setFixNotes] = useState(problem.fixNotes ?? '');
  const [category, setCategory] = useState(problem.rootCauseCategory ?? '');
  const [workaround, setWorkaround] = useState(problem.workaround ?? '');
  useOnOpen(open, () => {
    setImpact(problem.impact);
    setUrgency(problem.urgency);
    setAssignedToId(problem.assignedToId ?? '');
    setCauseNotes(problem.rootCause ?? '');
    setFixNotes(problem.fixNotes ?? '');
    setCategory(problem.rootCauseCategory ?? '');
    setWorkaround(problem.workaround ?? '');
    update.reset();
  });

  const body = {
    ...(impact !== problem.impact ? { impact } : {}),
    ...(urgency !== problem.urgency ? { urgency } : {}),
    ...(assignedToId !== '' && assignedToId !== problem.assignedToId ? { assignedToId } : {}),
    ...(causeNotes.trim() !== (problem.rootCause ?? '') && causeNotes.trim() ? { causeNotes: causeNotes.trim() } : {}),
    ...(fixNotes.trim() !== (problem.fixNotes ?? '') && fixNotes.trim() ? { fixNotes: fixNotes.trim() } : {}),
    ...(category.trim() !== (problem.rootCauseCategory ?? '') ? { rootCauseCategory: category.trim() } : {}),
    ...(workaround.trim() !== (problem.workaround ?? '') ? { workaround: workaround.trim() } : {}),
  };
  const changed = Object.keys(body).length > 0;
  const valid = causeNotes.length <= 4000 && fixNotes.length <= 4000 && category.length <= 60 && workaround.length <= 4000;

  const submit = () =>
    update.mutate(
      { id: problem.id, body },
      closeWith(`${problem.number} was updated.`, onDone, onClose)
    );

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={<>Edit {problem.number}</>}
      error={update.error}
      pending={update.isPending}
      canSubmit={changed && valid}
      submitLabel="Save"
      onSubmit={submit}
    >
      <LevelFields impact={impact} urgency={urgency} onImpact={setImpact} onUrgency={setUrgency} />
      <TextField select label="Assigned to" value={assignedToId} onChange={(e) => setAssignedToId(Number(e.target.value))}>
        {assignees.map((u) => (
          <MenuItem key={u.id} value={u.id}>
            {u.fullName}
          </MenuItem>
        ))}
      </TextField>
      <TextField label="Cause notes" value={causeNotes} onChange={(e) => setCauseNotes(e.target.value)} multiline minRows={2} />
      <TextField label="Fix notes" value={fixNotes} onChange={(e) => setFixNotes(e.target.value)} multiline minRows={2} />
      <TextField label="Root cause category" value={category} onChange={(e) => setCategory(e.target.value)} />
      <TextField label="Workaround" value={workaround} onChange={(e) => setWorkaround(e.target.value)} multiline minRows={2} />
    </FormDialog>
  );
}
