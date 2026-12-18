import { useCancelIncident } from '../../../api/incidents';
import { closeWith, FormDialog, useOnOpen } from '../../../components/FormDialog';
import type { IncidentDialogProps } from './types';

/** Cancel: asks for a confirmation, because a cancelled incident is final. */
export function CancelIncidentDialog({ incident, open, onClose, onDone }: IncidentDialogProps) {
  const cancel = useCancelIncident();
  useOnOpen(open, () => cancel.reset());

  const submit = () =>
    cancel.mutate(incident.id, closeWith(`${incident.number} was cancelled.`, onDone, onClose));

  return (
    <FormDialog
      open={open}
      onClose={onClose}
      maxWidth="xs"
      title={<>Cancel {incident.number}?</>}
      error={cancel.error}
      pending={cancel.isPending}
      submitLabel="Cancel the incident"
      submitColor="error"
      cancelLabel="Keep it"
      onSubmit={submit}
    >
      <span>A cancelled incident is final: it cannot be reopened or changed.</span>
    </FormDialog>
  );
}
