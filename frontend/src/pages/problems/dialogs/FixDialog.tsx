import { useState } from 'react';
import { TextField } from '@mui/material';
import { useFixProblem } from '../../../api/problems';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import type { ProblemDialogProps } from './types';

/** Fix: both the cause notes and the fix notes are required (as in ServiceNow). Anything already written is kept. */
export function FixDialog({ problem, open, onClose, onDone }: ProblemDialogProps) {
  const fix = useFixProblem();
  const [causeNotes, setCauseNotes] = useState('');
  const [fixNotes, setFixNotes] = useState('');
  const [category, setCategory] = useState('');
  const [workaround, setWorkaround] = useState('');
  useOnOpen(open, () => {
    setCauseNotes(problem.rootCause ?? '');
    setFixNotes(problem.fixNotes ?? '');
    setCategory(problem.rootCauseCategory ?? '');
    setWorkaround(problem.workaround ?? '');
    fix.reset();
  });

  const valid = causeNotes.trim().length > 0 && causeNotes.length <= 4000 && fixNotes.trim().length > 0 && fixNotes.length <= 4000 && category.length <= 60 && workaround.length <= 4000;
  const submit = () =>
    fix.mutate(
      { id: problem.id, body: { causeNotes: causeNotes.trim(), fixNotes: fixNotes.trim(), rootCauseCategory: category.trim() || undefined, workaround: workaround.trim() || undefined } },
      closeWith(`The fix for ${problem.number} is in progress.`, onDone, onClose)
    );

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={<>Fix {problem.number}</>}
      error={fix.error}
      pending={fix.isPending}
      canSubmit={valid}
      submitLabel="Fix"
      onSubmit={submit}
    >
      <TextField label="Cause notes" value={causeNotes} onChange={(e) => setCauseNotes(e.target.value)} multiline minRows={3} helperText="Why did it happen? Up to 4000 characters." autoFocus required />
      <TextField label="Fix notes" value={fixNotes} onChange={(e) => setFixNotes(e.target.value)} multiline minRows={3} helperText="What will be done to fix it?" required />
      <TextField label="Root cause category" value={category} onChange={(e) => setCategory(e.target.value)} helperText="Optional. For example Hardware, Configuration, Capacity." />
      <TextField label="Workaround" value={workaround} onChange={(e) => setWorkaround(e.target.value)} multiline minRows={2} helperText="Optional: how to get around it until it is fixed." />
    </FormDialog>
  );
}
