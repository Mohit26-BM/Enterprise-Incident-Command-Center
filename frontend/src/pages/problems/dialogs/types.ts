import type { Problem } from '../../../api/problems';

export interface ProblemDialogProps {
  problem: Problem;
  open: boolean;
  onClose: () => void;
  /** Called after the server accepted the change, with a short message for the page. */
  onDone: (message: string) => void;
}
