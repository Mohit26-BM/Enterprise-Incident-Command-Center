import type { Incident } from '../../../api/incidents';

export interface IncidentDialogProps {
  incident: Incident;
  open: boolean;
  onClose: () => void;
  /** Called after the server accepted the change, with a short message for the page. */
  onDone: (message: string) => void;
}
