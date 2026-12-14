export interface Client {
  id: number;
  name: string;
  authorEmails: string;
  ticketPattern: string;
  repositories: string[];
}

export interface Line {
  id: number;
  date: string;
  ticket: string;
  description: string;
  commits: number;
  days: number;
  manual: boolean;
}

export interface Report {
  id: number;
  clientId: number;
  month: string;
  status: 'DRAFT' | 'VALIDATED';
  total: number;
  lines: Line[];
  conflicts: Record<string, number>;
}

export type LineInput = Pick<Line, 'date' | 'ticket' | 'description' | 'days'>;

/** Mois précédent au format AAAA-MM : c'est celui qu'on facture en général. */
export function previousMonth(today: Date): string {
  const d = new Date(today.getFullYear(), today.getMonth() - 1, 1);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
}

/** Un chemin de dépôt par ligne. */
export function parsePaths(value: string): string[] {
  return value.split('\n').map((p) => p.trim()).filter(Boolean);
}
