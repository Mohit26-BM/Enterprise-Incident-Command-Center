import { useState } from 'react';
import { MenuItem, TextField } from '@mui/material';
import { useUpdateIncident } from '../../../api/incidents';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import { LevelFields } from '../../../components/LevelFields';
import { CATEGORIES, SUBCATEGORIES } from '../rules';
import type { IncidentDialogProps } from './types';

/** Edit: only the fields that changed are sent (the backend keeps the rest). The priority is recalculated by the server. */
export function EditDialog({ incident, open, onClose, onDone }: IncidentDialogProps) {
  const update = useUpdateIncident();
  const [category, setCategory] = useState(incident.category);
  const [subcategory, setSubcategory] = useState(incident.subcategory ?? '');
  const [impact, setImpact] = useState(incident.impact);
  const [urgency, setUrgency] = useState(incident.urgency);
  const [description, setDescription] = useState(incident.description);
  useOnOpen(open, () => {
    setCategory(incident.category);
    setSubcategory(incident.subcategory ?? '');
    setImpact(incident.impact);
    setUrgency(incident.urgency);
    setDescription(incident.description);
    update.reset();
  });

  const body = {
    ...(category !== incident.category ? { category } : {}),
    // An empty text clears the subcategory. When only the category changed, the server clears one that no longer fits.
    ...(subcategory !== (incident.subcategory ?? '') ? { subcategory } : {}),
    ...(impact !== incident.impact ? { impact } : {}),
    ...(urgency !== incident.urgency ? { urgency } : {}),
    ...(description.trim() !== incident.description ? { description: description.trim() } : {}),
  };
  const changed = Object.keys(body).length > 0;
  const valid = description.trim().length > 0 && description.length <= 4000;

  const submit = () =>
    update.mutate(
      { id: incident.id, body },
      closeWith(`${incident.number} was updated.`, onDone, onClose)
    );

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      title={<>Edit {incident.number}</>}
      error={update.error}
      pending={update.isPending}
      canSubmit={changed && valid}
      submitLabel="Save"
      cancelLabel="Cancel"
      onSubmit={submit}
    >
      <TextField
        select
        label="Category"
        value={category}
        onChange={(e) => {
          setCategory(e.target.value);
          if (!(SUBCATEGORIES[e.target.value] ?? []).includes(subcategory)) setSubcategory('');
        }}
      >
        {CATEGORIES.map((c) => (
          <MenuItem key={c} value={c}>
            {c}
          </MenuItem>
        ))}
      </TextField>
      {(SUBCATEGORIES[category] ?? []).length > 0 && (
        <TextField select label="Subcategory" value={subcategory} onChange={(e) => setSubcategory(e.target.value)}>
          <MenuItem value="">-- None --</MenuItem>
          {SUBCATEGORIES[category].map((s) => (
            <MenuItem key={s} value={s}>
              {s}
            </MenuItem>
          ))}
        </TextField>
      )}
      <LevelFields impact={impact} urgency={urgency} onImpact={setImpact} onUrgency={setUrgency} />
      <TextField label="Description" value={description} onChange={(e) => setDescription(e.target.value)} multiline minRows={3} />
    </FormDialog>
  );
}
