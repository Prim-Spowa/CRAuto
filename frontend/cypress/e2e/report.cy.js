// L'API est simulée : ce test vérifie le parcours dans l'interface.
const client = { id: 1, name: 'Acme', authorEmails: 'moi@exemple.fr', ticketPattern: '', repositories: ['acme'] };
const line = { id: 7, date: '2026-11-03', ticket: 'ABC-1', description: 'Écran de liste', commits: 2, days: 1, manual: false };
const draft = { id: 3, clientId: 1, month: '2026-11', status: 'DRAFT', total: 1, lines: [line], conflicts: {} };

describe('Compte rendu mensuel', () => {
  it('génère, valide puis propose le PDF', () => {
    cy.intercept('GET', '/api/clients', [client]);
    cy.intercept('GET', '/api/reports*', { statusCode: 404, body: {} });
    cy.intercept('POST', '/api/reports', draft).as('generate');
    cy.intercept('PUT', '/api/reports/3/status', { ...draft, status: 'VALIDATED' }).as('validate');

    cy.visit('/');
    cy.contains('button', 'Acme');
    cy.get('[data-cy=generate]').click();
    cy.wait('@generate');
    cy.get('[data-cy=total]').should('contain', '1 jour(s)');
    cy.get('[data-cy=validate]').click();
    cy.wait('@validate').its('request.body').should('deep.equal', { status: 'VALIDATED' });
    cy.get('[data-cy=pdf]').should('have.attr', 'href', '/api/reports/3/pdf');
  });
});
