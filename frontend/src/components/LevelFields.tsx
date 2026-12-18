import { MenuItem, Stack, TextField } from '@mui/material';
import { LEVELS } from '../pages/incidents/rules';

interface LevelFieldsProps {
  impact: number;
  urgency: number;
  onImpact: (value: number) => void;
  onUrgency: (value: number) => void;
}

/** The two lists that decide the priority, side by side. */
export function LevelFields({ impact, urgency, onImpact, onUrgency }: LevelFieldsProps) {
  const fields = [
    { label: 'Impact', value: impact, onChange: onImpact },
    { label: 'Urgency', value: urgency, onChange: onUrgency },
  ];
  return (
    <Stack direction="row" spacing={2}>
      {fields.map((field) => (
        <TextField key={field.label} select label={field.label} value={field.value} onChange={(e) => field.onChange(Number(e.target.value))} fullWidth>
          {LEVELS.map((l) => (
            <MenuItem key={l.value} value={l.value}>
              {l.label}
            </MenuItem>
          ))}
        </TextField>
      ))}
    </Stack>
  );
}
