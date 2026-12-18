import { MenuItem, TextField } from '@mui/material';
import type { IncidentState } from '../../../api/incidents';
import { STATES, STATE_LABEL } from '../rules';

/** The "State" list of the incident list. */
export function StateFilter({ value, onChange, minWidth }: { value: IncidentState | ''; onChange: (value: IncidentState | '') => void; minWidth: number }) {
  return (
    <TextField select size="small" label="State" value={value} onChange={(e) => onChange(e.target.value as IncidentState | '')} sx={{ minWidth }}>
      <MenuItem value="">All states</MenuItem>
      {STATES.map((s) => (
        <MenuItem key={s} value={s}>
          {STATE_LABEL[s]}
        </MenuItem>
      ))}
    </TextField>
  );
}
