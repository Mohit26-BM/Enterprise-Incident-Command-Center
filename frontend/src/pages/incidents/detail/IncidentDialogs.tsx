import type { Incident } from '../../../api/incidents';
import { DeclareDialog } from '../../major/DeclareDialog';
import { CancelIncidentDialog } from '../dialogs/CancelIncidentDialog';
import { EditDialog } from '../dialogs/EditDialog';
import { HoldDialog } from '../dialogs/HoldDialog';
import { ReassignDialog } from '../dialogs/ReassignDialog';
import { ReopenDialog } from '../dialogs/ReopenDialog';
import { ResolveDialog } from '../dialogs/ResolveDialog';

/** The buttons of the header that open a dialog. */
export type DialogName = 'resolve' | 'hold' | 'cancel' | 'reopen' | 'reassign' | 'edit' | 'escalate' | null;

interface IncidentDialogsProps {
  incident: Incident;
  /** Which dialog is open, or null. */
  dialog: DialogName;
  onClose: () => void;
  onDone: (message: string) => void;
}

/** All the dialogs of an incident; only the one named in `dialog` is open. */
export function IncidentDialogs({ incident, dialog, onClose, onDone }: IncidentDialogsProps) {
  return (
    <>
      <ResolveDialog incident={incident} open={dialog === 'resolve'} onClose={onClose} onDone={onDone} />
      <ReopenDialog incident={incident} open={dialog === 'reopen'} onClose={onClose} onDone={onDone} />
      <HoldDialog incident={incident} open={dialog === 'hold'} onClose={onClose} onDone={onDone} />
      <CancelIncidentDialog incident={incident} open={dialog === 'cancel'} onClose={onClose} onDone={onDone} />
      <ReassignDialog incident={incident} open={dialog === 'reassign'} onClose={onClose} onDone={onDone} />
      <EditDialog incident={incident} open={dialog === 'edit'} onClose={onClose} onDone={onDone} />
      <DeclareDialog incident={incident} open={dialog === 'escalate'} onClose={onClose} />
    </>
  );
}
