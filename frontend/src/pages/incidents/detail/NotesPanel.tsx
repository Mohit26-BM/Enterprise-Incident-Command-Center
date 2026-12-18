import { useState, type FormEvent } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import { Box, Button, Chip, CircularProgress, MenuItem, Paper, Stack, Tab, Tabs, TextField, Typography } from '@mui/material';
import { useAddComment, type CommentType, type Incident, type IncidentComment } from '../../../api/incidents';
import { useMajorIncident } from '../../../api/majorIncidents';
import type { AuthUser } from '../../../auth/storage';
import { ErrorAlert, MajorStatusChip, formatDateTime } from '../../../components/common';
import { ActivityEntry, FormRow, RecordForm } from '../../../components/record';
import { noteText } from '../noteText';
import { canComment, canWriteWorkNote } from '../rules';

interface NotesPanelProps {
  incident: Incident;
  comments: IncidentComment[];
  user: AuthUser;
  userName: (id?: number | null) => string;
  /** Called after a comment was saved, so the page can drop its green message. */
  onCommentSent: () => void;
}

/** The right-hand card of an incident: the comments and work notes, the form that adds one, and the major incident tab. */
export function NotesPanel({ incident, comments, user, userName, onCommentSent }: NotesPanelProps) {
  const addComment = useAddComment();
  const major = useMajorIncident(incident.majorIncidentId ?? 0);
  const [tab, setTab] = useState<'notes' | 'major'>('notes');
  const [commentType, setCommentType] = useState<CommentType>('COMMENT');
  const [commentText, setCommentText] = useState('');

  const send = (event: FormEvent) => {
    event.preventDefault();
    if (!commentText.trim()) return;
    addComment.mutate(
      { id: incident.id, type: commentType, body: commentText.trim() },
      {
        onSuccess: () => {
          setCommentText('');
          onCommentSent();
        },
      },
    );
  };

  return (
    <Paper>
      <Tabs value={incident.majorIncidentId == null ? 'notes' : tab} onChange={(_, v: 'notes' | 'major') => setTab(v)} aria-label="Record sections" sx={{ borderBottom: 1, borderColor: 'divider', minHeight: 40 }}>
        <Tab value="notes" label="Notes" />
        {incident.majorIncidentId != null && <Tab value="major" label="Major incident" />}
      </Tabs>
      {incident.majorIncidentId != null && tab === 'major' && (
        <Box>
          <RecordForm beside>
            <FormRow label="Major incident">
              <RouterLink to={`/major-incidents/${incident.majorIncidentId}`}>{`Major incident #${incident.majorIncidentId}`}</RouterLink>
            </FormRow>
            <FormRow label="Status">{major.data ? <MajorStatusChip status={major.data.majorIncident.status} /> : 'Loading...'}</FormRow>
            <FormRow label="Commander">{major.data ? userName(major.data.majorIncident.commanderId) : '...'}</FormRow>
            <FormRow label="Declared">{major.data ? formatDateTime(major.data.majorIncident.declaredAt) : '...'}</FormRow>
            <FormRow label="Summary" wide>
              {major.data ? major.data.majorIncident.summary : '...'}
            </FormRow>
          </RecordForm>
        </Box>
      )}
      {(incident.majorIncidentId == null || tab === 'notes') && (
        <Box sx={{ p: 3 }}>
          <Typography variant="h6" component="h2" gutterBottom>
            Comments
          </Typography>
          <ErrorAlert error={addComment.error} />
          <Stack spacing={1.5}>
            {comments.length === 0 && <Typography color="text.secondary">No comments yet.</Typography>}
            {comments.map((c) => (
              <ActivityEntry
                key={c.id}
                author={userName(c.authorId)}
                kind={c.type === 'WORK_NOTE' ? 'note' : 'comment'}
                label={c.type === 'WORK_NOTE' ? 'Work notes' : 'Comments'}
                time={formatDateTime(c.createdAt)}
                extra={c.type === 'WORK_NOTE' ? <Chip size="small" color="warning" variant="outlined" label="Work note (internal)" /> : undefined}
              >
                {noteText(c.body)}
              </ActivityEntry>
            ))}
          </Stack>

          {incident.state === 'CLOSED' && (
            <Typography variant="body2" color="text.secondary" sx={{ mt: 2 }}>
              This incident is closed. It can no longer be changed. If the problem is back, report a new incident.
            </Typography>
          )}
          {canComment(incident) ? (
            <Box component="form" onSubmit={send} sx={{ mt: 3 }}>
              <Stack spacing={1.5}>
                {canWriteWorkNote(user) && (
                  <TextField select size="small" label="Type" value={commentType} onChange={(e) => setCommentType(e.target.value as CommentType)} sx={{ maxWidth: 260 }}>
                    <MenuItem value="COMMENT">Comment (the reporter sees it)</MenuItem>
                    <MenuItem value="WORK_NOTE">Work note (internal)</MenuItem>
                  </TextField>
                )}
                <TextField label="Add a comment" value={commentText} onChange={(e) => setCommentText(e.target.value)} multiline minRows={2} />
                <div>
                  <Button type="submit" variant="contained" disabled={!commentText.trim() || addComment.isPending}>
                    {addComment.isPending ? <CircularProgress size={22} color="inherit" /> : 'Add'}
                  </Button>
                </div>
              </Stack>
            </Box>
          ) : (
            <Typography color="text.secondary" sx={{ mt: 2 }}>
              A closed or cancelled incident takes no new comments.
            </Typography>
          )}
        </Box>
      )}
    </Paper>
  );
}
