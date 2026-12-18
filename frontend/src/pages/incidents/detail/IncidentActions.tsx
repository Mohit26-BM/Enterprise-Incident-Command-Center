import { Link as RouterLink } from 'react-router-dom';
import { Button, CircularProgress } from '@mui/material';
import { useAcceptIncident, useCloseIncident, useResumeIncident, type Incident } from '../../../api/incidents';
import type { AuthUser } from '../../../auth/storage';
import { canDeclare } from '../../major/rules';
import { canAccept, canCancel, canClose, canEdit, canHold, canReassign, canReopen, canResolve, canResume } from '../rules';
import type { DialogName } from './IncidentDialogs';

/** The three actions that are one click (no dialog). Their errors are shown by the page. */
export function useIncidentMoves() {
  const accept = useAcceptIncident();
  const resume = useResumeIncident();
  const close = useCloseIncident();
  return { accept, resume, close, error: accept.error ?? close.error ?? resume.error };
}

interface IncidentActionsProps {
  incident: Incident;
  user: AuthUser;
  moves: ReturnType<typeof useIncidentMoves>;
  onDialog: (name: Exclude<DialogName, null>) => void;
  onNotice: (message: string) => void;
}

/** The buttons in the header of an incident: only the ones this person may press on an incident in this state. */
export function IncidentActions({ incident, user, moves, onDialog, onNotice }: IncidentActionsProps) {
  const { accept, resume, close } = moves;
  return (
    <>
      {canAccept(user, incident) && (
        <Button variant="contained" disabled={accept.isPending} onClick={() => accept.mutate(incident.id, { onSuccess: () => onNotice(`You accepted ${incident.number}.`) })}>
          {accept.isPending ? <CircularProgress size={22} color="inherit" /> : 'Accept'}
        </Button>
      )}
      {canResolve(user, incident) && (
        <Button variant="contained" color="success" onClick={() => onDialog('resolve')}>
          Resolve
        </Button>
      )}
      {canHold(user, incident) && (
        <Button variant="outlined" onClick={() => onDialog('hold')}>
          Put on hold
        </Button>
      )}
      {canResume(user, incident) && (
        <Button variant="contained" disabled={resume.isPending} onClick={() => resume.mutate(incident.id, { onSuccess: () => onNotice(`${incident.number} is back in progress.`) })}>
          {resume.isPending ? <CircularProgress size={22} color="inherit" /> : 'Resume'}
        </Button>
      )}
      {canReopen(user, incident) && (
        <Button variant="contained" color="warning" onClick={() => onDialog('reopen')}>
          Reopen
        </Button>
      )}
      {canClose(user, incident) && (
        <Button variant="contained" disabled={close.isPending} onClick={() => close.mutate(incident.id, { onSuccess: () => onNotice(`${incident.number} was closed.`) })}>
          {close.isPending ? <CircularProgress size={22} color="inherit" /> : 'Close'}
        </Button>
      )}
      {canReassign(user, incident) && (
        <Button variant="outlined" onClick={() => onDialog('reassign')}>
          Reassign
        </Button>
      )}
      {canCancel(user, incident) && (
        <Button variant="outlined" color="error" onClick={() => onDialog('cancel')}>
          Cancel incident
        </Button>
      )}
      {canEdit(user, incident) && (
        <Button variant="outlined" onClick={() => onDialog('edit')}>
          Edit
        </Button>
      )}
      {incident.majorIncidentId != null && (
        <Button variant="outlined" color="error" component={RouterLink} to={`/major-incidents/${incident.majorIncidentId}`}>
          View major incident
        </Button>
      )}
      {canDeclare(user, incident) && (
        <Button variant="outlined" color="error" onClick={() => onDialog('escalate')}>
          Escalate to major incident
        </Button>
      )}
    </>
  );
}
