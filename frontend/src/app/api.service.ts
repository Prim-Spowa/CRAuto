import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Client, LineInput, Report } from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  clients() {
    return this.http.get<Client[]>('/api/clients');
  }
  saveClient(client: Omit<Client, 'id'>, id?: number) {
    return id ? this.http.put<Client>(`/api/clients/${id}`, client) : this.http.post<Client>('/api/clients', client);
  }
  deleteClient(id: number) {
    return this.http.delete<void>(`/api/clients/${id}`);
  }
  report(clientId: number, month: string) {
    return this.http.get<Report>('/api/reports', { params: { clientId, month } });
  }
  generate(clientId: number, month: string) {
    return this.http.post<Report>('/api/reports', { clientId, month });
  }
  addLine(reportId: number, line: LineInput) {
    return this.http.post<Report>(`/api/reports/${reportId}/lines`, line);
  }
  editLine(reportId: number, lineId: number, line: LineInput) {
    return this.http.put<Report>(`/api/reports/${reportId}/lines/${lineId}`, line);
  }
  deleteLine(reportId: number, lineId: number) {
    return this.http.delete<Report>(`/api/reports/${reportId}/lines/${lineId}`);
  }
  setStatus(reportId: number, status: Report['status']) {
    return this.http.put<Report>(`/api/reports/${reportId}/status`, { status });
  }
}
