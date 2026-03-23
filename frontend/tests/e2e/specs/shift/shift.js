describe('Shift', () => {
  const ACTIVITY_NAME = 'Shift Test Activity';
  const PARTICIPANTS_LIMIT = '3';
  const SHIFT_LOCATION = 'Main Hall - Room 101';

  beforeEach(() => {
    cy.deleteAllButArs();
    cy.createDemoEntities();
    cy.createDatabaseInfoForShifts();
  });

  afterEach(() => {
    cy.deleteAllButArs();
  });

  it('successfully creates a shift for an existing activity', () => {
    // This block is repeated in all shift tests and should be moved to beforeEach.
    // Keeping here for now, and refactor after addressing all existing issues if it makes sense.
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
    // 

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

  it('wrong location parameter', () => {
    const VALID_MIN_LOCATION = 'a'.repeat(20);
    const VALID_MAX_LOCATION = 'a'.repeat(200);
    const INVALID_SHORT_LOCATION = 'a'.repeat(19);
    const INVALID_LONG_LOCATION = 'a'.repeat(201);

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

    // close date picker popup to avoid covering location input
    cy.get('body').type('{esc}', { force: true });

    // --- ASSERTS ---

    cy.get('[data-cy="locationInput"]').clear({ force: true }).type(INVALID_SHORT_LOCATION, { force: true });
    cy.get('[data-cy="saveShift"]').should('be.disabled');

    cy.get('[data-cy="locationInput"]').clear({ force: true }).type(VALID_MIN_LOCATION, { force: true });
    cy.get('[data-cy="saveShift"]').should('not.be.disabled');

    cy.get('[data-cy="locationInput"]').clear({ force: true }).type(VALID_MAX_LOCATION, { force: true });
    cy.get('[data-cy="saveShift"]').should('not.be.disabled');

    cy.get('[data-cy="locationInput"]').clear({ force: true }).type(INVALID_LONG_LOCATION, { force: true });
    cy.get('[data-cy="saveShift"]').should('be.disabled');
    
    cy.logout();
  });

  it('check error for shift start date after end Date', () => {
    cy.demoMemberLogin();

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();

    cy.get('[data-cy="memberActivitiesTable"] tbody tr')
      .contains('td', ACTIVITY_NAME)
      .parent()
      .find('[data-cy="showShifts"]')
      .click();

    cy.get('[data-cy="newShift"]').click();
    cy.get('.shift-dialog').should('be.visible');

    cy.get('[data-cy="locationInput"]').clear().type(SHIFT_LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').clear().type(PARTICIPANTS_LIMIT);

    cy.get('#startTimeInput-input').click({ force: true });
    cy.get('#startTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(1)
      .click({ force: true });

    cy.get('#endTimeInput-input').click({ force: true });
    cy.get('#endTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(0)
      .click({ force: true });

    // --- ASSERTS ---
    cy.get('[data-cy="saveShift"]').should('be.enabled').click();

    cy.get('.v-alert.error:visible')
      .should('contain', 'Shift start time must be before end time');

    cy.get('.v-alert.error:visible')
      .find('.v-alert__dismissible')
      .click();

    cy.get('.v-overlay__scrim').should('not.be.visible');

    cy.get('.shift-dialog').contains('button', 'Close').click();

    cy.logout();
  });
});