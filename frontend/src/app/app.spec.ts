import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { App } from './app';
import { parsePaths, previousMonth } from './models';

describe('App', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
  });

  it('propose de créer un client quand il n\'y en a aucun', async () => {
    const fixture = TestBed.createComponent(App);
    http.expectOne('/api/clients').flush([]);
    await fixture.whenStable();
    expect((fixture.nativeElement as HTMLElement).querySelector('form')).not.toBeNull();
  });

  it("affiche l'erreur du serveur", async () => {
    const fixture = TestBed.createComponent(App);
    http.expectOne('/api/clients').flush({ detail: 'Base indisponible' }, { status: 500, statusText: 'Erreur' });
    await fixture.whenStable();
    expect((fixture.nativeElement as HTMLElement).querySelector('.error')?.textContent).toContain('Base indisponible');
  });
});

describe('models', () => {
  it('propose le mois précédent, y compris en janvier', () => {
    expect(previousMonth(new Date(2026, 11, 14))).toBe('2026-11');
    expect(previousMonth(new Date(2027, 0, 5))).toBe('2026-12');
  });
  it('lit un chemin par ligne', () => {
    expect(parsePaths(' a \n\n b\n')).toEqual(['a', 'b']);
  });
});
