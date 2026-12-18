import { useState, type FormEvent } from 'react';
import { Box, Button, CircularProgress, Paper, Stack, TextField, Typography } from '@mui/material';
import { useAddTimelineEntry, type MajorIncident, type TimelineEntry } from '../../../api/majorIncidents';
import type { AuthUser } from '../../../auth/storage';
import { ErrorAlert, formatDateTime } from '../../../components/common';
import { ActivityEntry } from '../../../components/record';
import { canAddUpdate, canPostUpdate } from '../rules';

interface TimelineProps {
  major: MajorIncident;
  /** Newest first. */
  timeline: TimelineEntry[];
  user: AuthUser;
  userName: (id?: number | null) => string;
  /** Called after an update was posted, so the page can drop its green message. */
  onPosted: () => void;
}

/** The timeline of a major incident: the form that posts an update, and the updates and status changes. */
export function Timeline({ major, timeline, user, userName, onPosted }: TimelineProps) {
  const addUpdate = useAddTimelineEntry();
  const [text, setText] = useState('');

  const send = (event: FormEvent) => {
    event.preventDefault();
    if (!text.trim()) return;
    addUpdate.mutate(
      { id: major.id, text: text.trim() },
      {
        onSuccess: () => {
          setText('');
          onPosted();
        },
      },
    );
  };

  return (
    <Paper sx={{ p: 3 }}>
      <Typography variant="h6" component="h2" gutterBottom>
        Timeline
      </Typography>
      <ErrorAlert error={addUpdate.error} />

      {canPostUpdate(user) && canAddUpdate(major.status) && (
        <Box component="form" onSubmit={send} sx={{ mb: 3 }}>
          <Stack spacing={1.5}>
            <TextField
              label="Add an update"
              value={text}
              onChange={(e) => setText(e.target.value)}
              multiline
              minRows={2}
              helperText="What is happening now? Up to 4000 characters."
              sx={{ '& .MuiOutlinedInput-root': { borderLeft: '4px solid #f2c200' } }}
            />
            <div>
              <Button type="submit" variant="contained" disabled={!text.trim() || text.length > 4000 || addUpdate.isPending}>
                {addUpdate.isPending ? <CircularProgress size={22} color="inherit" /> : 'Post update'}
              </Button>
            </div>
          </Stack>
        </Box>
      )}
      {!canAddUpdate(major.status) && (
        <Typography color="text.secondary" sx={{ mb: 2 }}>
          A closed major incident takes no more updates.
        </Typography>
      )}

      <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>
        Activities: {timeline.length}
      </Typography>
      <Stack spacing={1.5}>
        {timeline.map((entry) => (
          <ActivityEntry
            key={entry.id}
            author={userName(entry.authorId)}
            kind={entry.entryType === 'STATUS_CHANGE' ? 'system' : 'comment'}
            label={entry.entryType === 'STATUS_CHANGE' ? 'Status change' : 'Update'}
            time={formatDateTime(entry.createdAt)}
          >
            {entry.text}
          </ActivityEntry>
        ))}
      </Stack>
    </Paper>
  );
}
