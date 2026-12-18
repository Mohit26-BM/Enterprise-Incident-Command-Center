import { useState } from 'react';
import { MenuItem, TextField } from '@mui/material';
import { useReassignIncident } from '../../../api/incidents';
import { useTeams } from '../../../api/lookups';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import type { IncidentDialogProps } from './types';

/** Reassign: choose another team. The incident goes back to NEW with nobody assigned, so that team has to accept it. */
export function ReassignDialog({ incident, open, onClose, onDone }: IncidentDialogProps) {
  const reassign = useReassignIncident();
  const teams = useTeams();
  const [teamId, setTeamId] = useState<number | ''>('');
  useOnOpen(open, () => {
    setTeamId('');
    reassign.reset();
  });

  const submit = () => {
    if (teamId === '') return;
    reassign.mutate(
      { id: incident.id, teamId },
      closeWith(`${incident.number} was reassigned. It is NEW again and the team has to accept it.`, onDone, onClose)
    );
  };

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      maxWidth="xs"
      title={<>Reassign {incident.number}</>}
      error={reassign.error ?? teams.error}
      pending={reassign.isPending}
      canSubmit={teamId !== ''}
      submitLabel="Reassign"
      cancelLabel="Cancel"
      onSubmit={submit}
    >
      <TextField select label="New team" value={teamId} onChange={(e) => setTeamId(Number(e.target.value))} helperText="The incident returns to NEW with nobody assigned.">
        {(teams.data ?? [])
          .filter((t) => t.id !== incident.assignedTeamId)
          .map((t) => (
            <MenuItem key={t.id} value={t.id}>
              {t.name}
            </MenuItem>
          ))}
      </TextField>
    </FormDialog>
  );
}
