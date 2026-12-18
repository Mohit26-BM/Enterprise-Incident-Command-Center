import { useState } from 'react';
import { useLocation, useParams } from 'react-router-dom';
import { Alert, Button, CircularProgress, LinearProgress, Paper, Stack, Tab, Tabs } from '@mui/material';
import { useIncidentsByIds } from '../../api/incidents';
import { useNames } from '../../api/lookups';
import { useMajorIncident } from '../../api/majorIncidents';
import { useProblem, useSimpleStep, type ProblemStep, type SimpleStep } from '../../api/problems';
import { useAuth } from '../../auth/AuthContext';
import { ErrorAlert } from '../../components/common';
import { BackButton, RecordHeader } from '../../components/record';
import { ActionsTab } from './detail/ActionsTab';
import { AnalysisTab } from './detail/AnalysisTab';
import { DIALOG_FOR, ProblemDialogs, type DialogName } from './detail/ProblemDialogs';
import { ProblemSummary } from './detail/ProblemSummary';
import { FORWARD_STEPS, STEP_LABEL, canEditProblem, stepsFor } from './rules';

/** The steps that are one click and need no dialog, with the message the page shows afterwards. */
const ONE_CLICK: Partial<Record<ProblemStep, { step: SimpleStep; notice: string }>> = {
  CONFIRM: { step: 'CONFIRM', notice: 'The problem is now in root cause analysis.' },
  RESOLVE: { step: 'RESOLVE', notice: 'The problem was resolved.' },
  COMPLETE: { step: 'COMPLETE', notice: 'The problem was closed.' },
};

export function ProblemDetailPage() {
  const { id } = useParams();
  const problemId = Number(id);
  const { user } = useAuth();
  const location = useLocation();
  const { userName } = useNames();
  const detail = useProblem(problemId);
  const problem = detail.data?.problem;
  const actions = detail.data?.actions ?? [];
  const major = useMajorIncident(problem?.majorIncidentId ?? 0);
  const linked = useIncidentsByIds(detail.data?.incidentIds ?? []);
  const step = useSimpleStep();

  const [tab, setTab] = useState<'analysis' | 'actions'>('analysis');
  const [dialog, setDialog] = useState<DialogName>(null);
  const [notice, setNotice] = useState<string | null>((location.state as { created?: boolean } | null)?.created ? 'The problem was created.' : null);

  if (!user) return null;
  if (!Number.isInteger(problemId)) return <Alert severity="warning">This is not a valid problem address.</Alert>;

  const press = (name: ProblemStep) => {
    if (!problem) return;
    const dialogName = DIALOG_FOR[name];
    if (dialogName) {
      setDialog(dialogName);
      return;
    }
    const oneClick = ONE_CLICK[name];
    if (oneClick) step.mutate({ id: problem.id, step: oneClick.step }, { onSuccess: () => setNotice(oneClick.notice) });
  };

  const steps = problem ? stepsFor(user, problem) : [];

  return (
    <Stack spacing={2}>
      {detail.isLoading && <LinearProgress />}
      <ErrorAlert error={detail.error} />

      {problem && (
        <>
          <RecordHeader
            kind="Problem"
            title={problem.number}
            back={<BackButton to="/problems" />}
            actions={
              <>
                {steps.map((name) => (
                  <Button key={name} variant={FORWARD_STEPS.includes(name) ? 'contained' : 'outlined'} color={name === 'CANCEL' ? 'error' : 'primary'} disabled={step.isPending} onClick={() => press(name)}>
                    {step.isPending && step.variables?.step === ONE_CLICK[name]?.step ? <CircularProgress size={22} color="inherit" /> : STEP_LABEL[name]}
                  </Button>
                ))}
                {canEditProblem(user, problem) && (
                  <Button variant="outlined" onClick={() => setDialog('edit')}>
                    Edit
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
          <ErrorAlert error={step.error} />

          <ProblemSummary problem={problem} user={user} userName={userName} major={major.data?.majorIncident} linked={linked} />

          <Paper>
            <Tabs value={tab} onChange={(_, v: 'analysis' | 'actions') => setTab(v)} aria-label="Record sections" sx={{ borderBottom: 1, borderColor: 'divider', minHeight: 40 }}>
              <Tab value="analysis" label="Analysis information" />
              <Tab value="actions" label={`Corrective actions (${actions.length})`} />
            </Tabs>
            {tab === 'analysis' && <AnalysisTab problem={problem} />}
            {tab === 'actions' && <ActionsTab problem={problem} actions={actions} user={user} userName={userName} onNotice={setNotice} />}
          </Paper>

          <ProblemDialogs problem={problem} dialog={dialog} onClose={() => setDialog(null)} onDone={setNotice} />
        </>
      )}
    </Stack>
  );
}
