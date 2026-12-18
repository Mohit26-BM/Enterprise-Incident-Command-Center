import type { Problem, ProblemStep } from '../../../api/problems';
import { AcceptRiskDialog } from '../dialogs/AcceptRiskDialog';
import { AssessDialog } from '../dialogs/AssessDialog';
import { ConfirmStepDialog } from '../dialogs/ConfirmStepDialog';
import { DuplicateDialog } from '../dialogs/DuplicateDialog';
import { EditProblemDialog } from '../dialogs/EditProblemDialog';
import { FixDialog } from '../dialogs/FixDialog';

/** The steps that open a dialog (the others are one click), and the Edit button. */
export type DialogName = 'assess' | 'fix' | 'accept-risk' | 'duplicate' | 'cancel' | 're-analyze' | 'edit' | null;

export const DIALOG_FOR: Partial<Record<ProblemStep, Exclude<DialogName, null>>> = {
  ASSESS: 'assess',
  FIX: 'fix',
  ACCEPT_RISK: 'accept-risk',
  MARK_DUPLICATE: 'duplicate',
  CANCEL: 'cancel',
  RE_ANALYZE: 're-analyze',
};

interface ProblemDialogsProps {
  problem: Problem;
  /** Which dialog is open, or null. */
  dialog: DialogName;
  onClose: () => void;
  onDone: (message: string) => void;
}

/** All the dialogs of a problem; only the one named in `dialog` is open. */
export function ProblemDialogs({ problem, dialog, onClose, onDone }: ProblemDialogsProps) {
  return (
    <>
      <AssessDialog problem={problem} open={dialog === 'assess'} onClose={onClose} onDone={onDone} />
      <FixDialog problem={problem} open={dialog === 'fix'} onClose={onClose} onDone={onDone} />
      <AcceptRiskDialog problem={problem} open={dialog === 'accept-risk'} onClose={onClose} onDone={onDone} />
      <DuplicateDialog problem={problem} open={dialog === 'duplicate'} onClose={onClose} onDone={onDone} />
      <ConfirmStepDialog problem={problem} step="CANCEL" open={dialog === 'cancel'} onClose={onClose} onDone={onDone} />
      <ConfirmStepDialog problem={problem} step="RE_ANALYZE" open={dialog === 're-analyze'} onClose={onClose} onDone={onDone} />
      <EditProblemDialog problem={problem} open={dialog === 'edit'} onClose={onClose} onDone={onDone} />
    </>
  );
}
