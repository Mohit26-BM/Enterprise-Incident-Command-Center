import { useState, type FormEvent } from 'react';
import { Box, Button, CircularProgress, MenuItem, Stack, Table, TableBody, TableCell, TableHead, TableRow, TextField, Typography } from '@mui/material';
import { useUsers } from '../../../api/lookups';
import { useAddAction, useUpdateAction, type Problem, type ProblemAction } from '../../../api/problems';
import type { AuthUser } from '../../../auth/storage';
import { ActionStatusChip, ErrorAlert } from '../../../components/common';
import { canAddAction, canRunProblems } from '../rules';
import { formatDay, today } from './format';

interface ActionsTabProps {
  problem: Problem;
  actions: ProblemAction[];
  user: AuthUser;
  userName: (id?: number | null) => string;
  /** Tells the page to show a green message. */
  onNotice: (message: string) => void;
}

/** The "Corrective actions" tab: the list, "Mark done", and the form that adds an action. */
export function ActionsTab({ problem, actions, user, userName, onNotice }: ActionsTabProps) {
  const users = useUsers();
  const addAction = useAddAction();
  const updateAction = useUpdateAction();
  const [actionText, setActionText] = useState('');
  const [ownerId, setOwnerId] = useState<number | ''>('');
  const [dueDate, setDueDate] = useState('');

  const actionValid = actionText.trim().length > 0 && actionText.length <= 4000 && ownerId !== '' && dueDate >= today();
  const owners = (users.data ?? []).filter((u) => u.role !== 'EMPLOYEE');

  const submitAction = (event: FormEvent) => {
    event.preventDefault();
    if (ownerId === '' || !actionValid) return;
    addAction.mutate(
      { id: problem.id, body: { description: actionText.trim(), ownerId, dueDate } },
      {
        onSuccess: () => {
          setActionText('');
          setOwnerId('');
          setDueDate('');
          onNotice('The corrective action was added.');
        },
      },
    );
  };

  return (
    <Box sx={{ p: 3 }}>
      <Typography variant="h6" component="h2" gutterBottom>
        Corrective actions
      </Typography>
      <ErrorAlert error={addAction.error ?? updateAction.error} />
      {actions.length === 0 ? (
        <Typography color="text.secondary">No corrective actions yet.</Typography>
      ) : (
        <Table size="small" aria-label="Corrective actions">
          <TableHead>
            <TableRow>
              <TableCell>Action</TableCell>
              <TableCell>Owner</TableCell>
              <TableCell>Due</TableCell>
              <TableCell>Status</TableCell>
              <TableCell />
            </TableRow>
          </TableHead>
          <TableBody>
            {actions.map((a) => (
              <TableRow key={a.id}>
                <TableCell sx={{ maxWidth: 360 }}>{a.description}</TableCell>
                <TableCell>{userName(a.ownerId)}</TableCell>
                <TableCell>{formatDay(a.dueDate)}</TableCell>
                <TableCell>
                  <ActionStatusChip status={a.status} />
                </TableCell>
                <TableCell align="right">
                  {canRunProblems(user) && a.status === 'OPEN' && problem.status !== 'CLOSED' && (
                    <Button size="small" disabled={updateAction.isPending} onClick={() => updateAction.mutate({ id: problem.id, actionId: a.id, status: 'DONE' }, { onSuccess: () => onNotice('The action is marked Done.') })}>
                      Mark done
                    </Button>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      )}
      {problem.status !== 'CLOSED' && (
        <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
          Open actions do not block the problem. When it is closed, they are marked Done automatically.
        </Typography>
      )}

      {canAddAction(user, problem) && (
        <Box component="form" onSubmit={submitAction} sx={{ mt: 3 }}>
          <Typography variant="subtitle1" gutterBottom>
            Add a corrective action
          </Typography>
          <Stack spacing={2}>
            <TextField label="What must be done" value={actionText} onChange={(e) => setActionText(e.target.value)} multiline minRows={2} helperText="Up to 4000 characters." />
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
              <TextField select label="Owner" value={ownerId} onChange={(e) => setOwnerId(Number(e.target.value))} fullWidth>
                {owners.map((u) => (
                  <MenuItem key={u.id} value={u.id}>
                    {u.fullName}
                  </MenuItem>
                ))}
              </TextField>
              <TextField
                label="Due date"
                type="date"
                value={dueDate}
                onChange={(e) => setDueDate(e.target.value)}
                slotProps={{ inputLabel: { shrink: true }, htmlInput: { min: today() } }}
                helperText="Today or later."
                fullWidth
              />
            </Stack>
            <div>
              <Button type="submit" variant="contained" disabled={!actionValid || addAction.isPending}>
                {addAction.isPending ? <CircularProgress size={22} color="inherit" /> : 'Add action'}
              </Button>
            </div>
          </Stack>
        </Box>
      )}
    </Box>
  );
}
