Cypress.Commands.add('selectDateTimePickerDate', () => {
  cy.get(
    '.datetimepicker > .datepicker > .datepicker-buttons-container > .datepicker-button > .datepicker-button-content'
  )
    .first()
    .click({force: true});
});

Cypress.Commands.add('openShiftDialogForActivity', (activityName) => {
  cy.demoMemberLogin();

  cy.get('[data-cy="institution"]').click();
  cy.get('[data-cy="activities"]').click();

  cy.get('[data-cy="memberActivitiesTable"] tbody tr')
    .contains('td', activityName)
    .parent()
    .find('[data-cy="showShifts"]')
    .click();

  cy.url().should('include', '/shifts');
  cy.get('.text-h3').should('contain', activityName);
  cy.get('[data-cy="activityShiftsTable"]').should('be.visible');

  cy.get('[data-cy="newShift"]').click();
  cy.get('.shift-dialog').should('be.visible');
});


