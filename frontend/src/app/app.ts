import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';
import { Client, Line, LineInput, Report, parsePaths, previousMonth } from './models';

@Component({
  selector: 'app-root',
  imports: [FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly api = inject(ApiService);

  readonly clients = signal<Client[]>([]);
  readonly selected = signal<Client | null>(null);
  readonly report = signal<Report | null>(null);
  readonly error = signal('');
  readonly busy = signal(false);
  readonly editing = signal(false);

  month = previousMonth(new Date());
  form = this.emptyForm();
  newLine: LineInput = this.emptyLine();

  constructor() {
    this.loadClients();
  }

  private emptyForm() {
    return { id: undefined as number | undefined, name: '', authorEmails: '', ticketPattern: '', paths: '' };
  }

  private emptyLine(): LineInput {
    return { date: '', ticket: '', description: '', days: 1 };
  }

  /** Lance une requête en affichant l'erreur du serveur le cas échéant. */
  private run<T>(request: Observable<T>, done: (value: T) => void) {
    this.busy.set(true);
    this.error.set('');
    request.subscribe({
      next: (value) => {
        this.busy.set(false);
        done(value);
      },
      error: (e: HttpErrorResponse) => {
        this.busy.set(false);
        this.error.set(e.error?.detail ?? 'Impossible de joindre le serveur.');
      },
    });
  }

  loadClients(selectId?: number) {
    this.run(this.api.clients(), (clients) => {
      this.clients.set(clients);
      const client = clients.find((c) => c.id === (selectId ?? this.selected()?.id)) ?? clients[0];
      if (client) this.select(client);
      else {
        this.selected.set(null);
        this.report.set(null);
        this.newClient();
      }
    });
  }

  select(client: Client) {
    this.selected.set(client);
    this.editing.set(false);
    this.loadReport();
  }

  loadReport() {
    const client = this.selected();
    this.report.set(null);
    if (!client || !this.month) return;
    this.newLine = { ...this.emptyLine(), date: `${this.month}-01` };
    this.api.report(client.id, this.month).subscribe({
      next: (report) => this.report.set(report),
      // 404 : pas encore de brouillon pour ce mois.
      error: (e: HttpErrorResponse) => {
        if (e.status !== 404) this.error.set(e.error?.detail ?? 'Impossible de joindre le serveur.');
      },
    });
  }

  newClient() {
    this.form = this.emptyForm();
    this.editing.set(true);
  }

  editClient(client: Client) {
    this.form = { ...client, paths: client.repositories.join('\n') };
    this.editing.set(true);
  }

  saveClient() {
    const { id, paths, name, authorEmails, ticketPattern } = this.form;
    const body = { name, authorEmails, ticketPattern, repositories: parsePaths(paths) };
    this.run(this.api.saveClient(body, id), (saved) => this.loadClients(saved.id));
  }

  deleteClient(client: Client) {
    if (!confirm(`Supprimer ${client.name} et tous ses comptes rendus ?`)) return;
    this.run(this.api.deleteClient(client.id), () => {
      this.selected.set(null);
      this.loadClients();
    });
  }

  generate() {
    const client = this.selected();
    if (client) this.run(this.api.generate(client.id, this.month), (r) => this.report.set(r));
  }

  saveLine(line: Line) {
    const { date, ticket, description, days } = line;
    this.run(this.api.editLine(this.report()!.id, line.id, { date, ticket, description, days }), (r) => this.report.set(r));
  }

  deleteLine(line: Line) {
    this.run(this.api.deleteLine(this.report()!.id, line.id), (r) => this.report.set(r));
  }

  addLine() {
    this.run(this.api.addLine(this.report()!.id, this.newLine), (r) => {
      this.report.set(r);
      this.newLine = { ...this.emptyLine(), date: this.newLine.date };
    });
  }

  setStatus(status: Report['status']) {
    this.run(this.api.setStatus(this.report()!.id, status), (r) => this.report.set(r));
  }

  conflictList(report: Report) {
    return Object.entries(report.conflicts).map(([date, days]) => ({ date, days }));
  }
}
