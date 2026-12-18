/** Today as yyyy-mm-dd in the user's own time zone (the due date of an action may not be in the past). */
export function today(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

export const formatDay = (value: string) => new Date(value + 'T00:00:00').toLocaleDateString();
