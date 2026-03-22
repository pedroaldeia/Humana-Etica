describe('Shift', () => {
  const ACTIVITY_NAME = 'Shift Test Activity';

  beforeEach(() => {
    cy.deleteAllButArs();
    cy.createDemoEntities();
    cy.createDatabaseInfoForShifts();
  });

  afterEach(() => {
    cy.deleteAllButArs();
  });

  it('successfully creates a shift for an existing activity', () => {
    const SHIFT_LOCATION = 'Main Hall - Room 101';
    const PARTICIPANTS_LIMIT = '3';

    cy.demoMemberLogin();

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();

    cy.get('[data-cy="memberActivitiesTable"] tbody tr')
      .contains('td', ACTIVITY_NAME)
      .parent()
      .find('[data-cy="showShifts"]')
      .click();

    cy.url().should('include', '/shifts'); 
    cy.get('.text-h3').should('contain', ACTIVITY_NAME); 
    cy.get('[data-cy="activityShiftsTable"]').should('be.visible');

    cy.get('[data-cy="newShift"]').click();
    cy.get('.shift-dialog').should('be.visible');

    cy.get('[data-cy="locationInput"]').clear().type(SHIFT_LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').clear().type(PARTICIPANTS_LIMIT);

    cy.get('#startTimeInput-input').click({ force: true });
    cy.get('#startTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(0) // First day
      .click({ force: true });

    cy.get('#endTimeInput-input').click({ force: true });
    cy.get('#endTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(1) // Second day
      .click({ force: true });

    cy.get('[data-cy="saveShift"]').should('not.be.disabled').click();

    // --- ASSERTS ---
    cy.get('.shift-dialog').should('not.exist');

    cy.get('[data-cy="activityShiftsTable"]')
      .find('tbody tr')
      .first()
      .within(() => {
        cy.contains(SHIFT_LOCATION).should('be.visible');
        cy.contains(PARTICIPANTS_LIMIT).should('be.visible');
      });

    cy.get('[data-cy="getActivities"]').click();
    
    cy.get('[data-cy="memberActivitiesTable"] tbody tr')
      .contains('td', ACTIVITY_NAME)
      .parent()
      .should('contain', `${PARTICIPANTS_LIMIT}/5`);
    
    cy.logout();
  });
});