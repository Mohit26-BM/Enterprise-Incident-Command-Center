import { useState } from 'react';
import { Link as RouterLink, useParams } from 'react-router-dom';
import { Alert, Box, Button, CircularProgress, LinearProgress, Stack } from '@mui/material';
import { useIncident } from '../../api/incidents';
import { useNames } from '../../api/lookups';
import { useChangeMajorStatus, useMajorIncident } from '../../api/majorIncidents';
import { useAuth } from '../../auth/AuthContext';
import { ErrorAlert } from '../../components/common';
import { BackButton, RecordHeader } from '../../components/record';
import { PRIORITY_LABEL } from '../incidents/rules';
import { canCreateProblem } from '../problems/rules';
import { formatDuration, useNow } from './detail/clock';
import { MajorBanner } from './detail/MajorBanner';
import { MajorDetails } from './detail/MajorDetails';
import { ResolveMajorDialog } from './detail/ResolveMajorDialog';
import { Tile } from './detail/Tile';
import { Timeline } from './detail/Timeline';
import { MAJOR_STATUS_LABEL, canManageMajor, nextStatus } from './rules';

export function MajorDetailPage() {
  const { id } = useParams();
  const majorId = Number(id);
  const { user } = useAuth();
  const { userName } = useNames();
  const detail = useMajorIncident(majorId);
  const major = detail.data?.majorIncident;
  const incident = useIncident(major?.incidentId ?? 0);
  const changeStatus = useChangeMajorStatus();
  const [notice, setNotice] = useState<string | null>(null);
  const [resolveOpen, setResolveOpen] = useState(false);
  const running = !!major && major.status !== 'RESOLVED' && major.status !== 'CLOSED';
  const now = useNow(running);

  if (!user) return null;
  if (!Number.isInteger(majorId)) return <Alert severity="warning">This is not a valid major incident address.</Alert>;

  const next = major ? nextStatus(major.status) : null;
  // A major incident declared in the ServiceNow portal may have no declarer ICC knows (the id is then 0).
  const declaredBy = major?.declaredById ? userName(major.declaredById) : 'Unknown';
  // Newest first: during an outage the latest news matters most.
  const timeline = [...(detail.data?.timeline ?? [])].sort((a, b) => b.id - a.id);
  const statusChanges = timeline.filter((e) => e.entryType === 'STATUS_CHANGE').length;
  const end = major ? (major.resolvedAt ? new Date(major.resolvedAt).getTime() : now) : now;
  const duration = major ? formatDuration(end - new Date(major.declaredAt).getTime()) : '';
  const linkedIncident = incident.data?.incident;

  // Moves one step on. Resolving first asks what was done: the notes are written on the incident.
  const move = (status: NonNullable<typeof next>, notes?: string) =>
    changeStatus.mutate(
      { id: majorId, status, resolutionNotes: notes },
      {
        onSuccess: () => {
          setResolveOpen(false);
          setNotice(`The major incident is now ${MAJOR_STATUS_LABEL[status]}.`);
        },
      },
    );

  return (
    <Stack spacing={2}>
      {detail.isLoading && <LinearProgress />}
      <ErrorAlert error={detail.error} />

      {major && (
        <>
          <RecordHeader
            kind="Major incident"
            title={`Major incident #${major.id}`}
            back={<BackButton to="/major-incidents" />}
            actions={
              <>
                <Button variant="outlined" component={RouterLink} to={`/incidents/${major.incidentId}`}>
                  View incident
                </Button>
                {canCreateProblem(user) && (
                  <Button variant="outlined" component={RouterLink} to={`/problems/new?incident=${major.incidentId}&major=${major.id}`}>
                    Create a problem for this major incident
                  </Button>
                )}
                {canManageMajor(user) && next && (
                  <Button variant="contained" disabled={changeStatus.isPending} onClick={() => (next === 'RESOLVED' ? setResolveOpen(true) : move(next))}>
                    {changeStatus.isPending ? <CircularProgress size={22} color="inherit" /> : `Move to ${MAJOR_STATUS_LABEL[next]}`}
                  </Button>
                )}
              </>
            }
          />
          {notice && (
            <Alert severity="success" onClose={() => setNotice(null)}>
              {notice}
            </Alert>
          )}
          <ErrorAlert error={changeStatus.error} />

          <ResolveMajorDialog open={resolveOpen} onClose={() => setResolveOpen(false)} error={changeStatus.error} pending={changeStatus.isPending} onResolve={(notes) => move('RESOLVED', notes)} />

          <MajorBanner
            major={major}
            commanderName={userName(major.commanderId)}
            declaredBy={declaredBy}
            priorityText={linkedIncident ? ` • Priority: ${linkedIncident.priority} - ${PRIORITY_LABEL[linkedIncident.priority] ?? ''}` : ''}
            running={running}
            duration={duration}
            showStepHint={canManageMajor(user) && !!next}
            closed={!next}
          />

          <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: 'repeat(2, 1fr)', md: 'repeat(4, 1fr)' } }}>
            <Tile label="Timeline updates" value={timeline.length - statusChanges} />
            <Tile label="Status changes" value={statusChanges} />
            <Tile label="Incident priority" value={linkedIncident ? `P${linkedIncident.priority}` : '-'} />
            <Tile label="Incident state" value={linkedIncident ? linkedIncident.state.replace('_', ' ').toLowerCase().replace(/^./, (c) => c.toUpperCase()) : '-'} />
          </Box>

          <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: '2fr 1fr' }, alignItems: 'start' }}>
            <Timeline major={major} timeline={timeline} user={user} userName={userName} onPosted={() => setNotice(null)} />
            <MajorDetails major={major} incident={linkedIncident} commanderName={userName(major.commanderId)} declaredBy={declaredBy} />
          </Box>
        </>
      )}
    </Stack>
  );
}
