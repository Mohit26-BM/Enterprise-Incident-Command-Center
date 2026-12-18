import type { ReactNode } from 'react';
import { Paper, Typography } from '@mui/material';

/** A framed number with its caption, like the count tiles of an incident workbench. */
export function Tile({ label, value }: { label: string; value: ReactNode }) {
  return (
    <Paper sx={{ p: 2, textAlign: 'center' }}>
      <Typography variant="h4" component="div" sx={{ fontWeight: 400 }}>
        {value}
      </Typography>
      <Typography variant="caption" color="text.secondary">
        {label}
      </Typography>
    </Paper>
  );
}
