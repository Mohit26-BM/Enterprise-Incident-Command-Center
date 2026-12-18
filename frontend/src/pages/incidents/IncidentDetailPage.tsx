import { useState } from 'react';
import { useLocation, useParams } from 'react-router-dom';
import { Alert, Box, LinearProgress, Stack } from '@mui/material';
import { useIncident } from '../../api/incidents';
import { useNames } from '../../api/lookups';
import { useAuth } from '../../auth/AuthContext';
import { ErrorAlert } from '../../components/common';
import { BackButton, RecordHeader } from '../../components/record';
import { IncidentActions, useIncidentMoves } from './detail/IncidentActions';
import { IncidentDialogs, type DialogName } from './detail/IncidentDialogs';
import { IncidentSummary } from './detail/IncidentSummary';
import { NotesPanel } from './detail/NotesPanel';

export function IncidentDetailPage() {
  const { id } = useParams();
  const incidentId = Number(id);
  const { user } = useAuth();
  const location = useLocation();
  const { teamName, userName } = useNames();
  const detail = useIncident(incidentId);
  const moves = useIncidentMoves();

  const [dialog, setDialog] = useState<DialogName>(null);
  const [notice, setNotice] = useState<string | null>((location.state as { created?: boolean } | null)?.created ? 'Your incident was reported. The team that handles its category will pick it up.' : null);

  if (!user) return null;
  if (!Number.isInteger(incidentId)) return <Alert severity="warning">This is not a valid incident address.</Alert>;

  const incident = detail.data?.incident;

  return (
    <Stack spacing={2}>
      {detail.isLoading && <LinearProgress />}
      <ErrorAlert error={detail.error} />

      {incident && (
        <>
          <RecordHeader
            kind="Incident"
            title={incident.number}
            back={<BackButton to="/incidents" />}
            actions={<IncidentActions incident={incident} user={user} moves={moves} onDialog={setDialog} onNotice={setNotice} />}
          />

          {notice && (
            <Alert severity="success" onClose={() => setNotice(null)}>
              {notice}
            </Alert>
          )}
          <ErrorAlert error={moves.error} />

          {/* On a wide screen the record is on the left and its notes are beside it; on a narrow one the notes follow. */}
          <Box sx={{ display: 'grid', gap: 2, alignItems: 'start', gridTemplateColumns: { xs: 'minmax(0, 1fr)', lg: 'minmax(0, 1fr) minmax(0, 1fr)' } }}>
            <IncidentSummary incident={incident} userName={userName} teamName={teamName} />
            <NotesPanel incident={incident} comments={detail.data?.comments ?? []} user={user} userName={userName} onCommentSent={() => setNotice(null)} />
          </Box>

          <IncidentDialogs incident={incident} dialog={dialog} onClose={() => setDialog(null)} onDone={setNotice} />
        </>
      )}
    </Stack>
  );
}
