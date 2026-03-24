describe('Shift', () => {
  const ACTIVITY_NAME = 'Shift Test Activity';
  const PARTICIPANTS_LIMIT = '3';
  const SHIFT_LOCATION = 'Main Hall - Room 101';
  const SHIFT_DATES_OUT_OF_BOUNDS_ERROR =
    'Shift dates must be within activity date range';
  const SHIFT_PARTICIPANTS_LIMIT_EXCEEDS_ACTIVITY_PARTICIPANTS_LIMIT =
    'Total participants of shifts exceeds activity limit'

  const parseTableDateTime = (formattedDateTime) => {
    const [datePart, timePart] = formattedDateTime.split(' ');
    const [year, month, day] = datePart.split('-').map(Number);
    const [hours, minutes] = timePart.split(':').map(Number);

    return new Date(year, month - 1, day, hours, minutes, 0, 0);
  };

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

  it('check error for shift times not comprised within activity times', () => {
    cy.demoMemberLogin();

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();

    cy.get('[data-cy="memberActivitiesTable"] tbody tr')
      .contains('td', ACTIVITY_NAME)
      .parent()
      .as('targetActivityRow');

    cy.get('@targetActivityRow')
      .find('td')
      .then(($cells) => {
        const activityStartLabel = $cells.eq(9).text().trim();
        const activityEndLabel = $cells.eq(10).text().trim();

        expect(activityStartLabel).to.match(/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/);
        expect(activityEndLabel).to.match(/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/);

        const activityStart = parseTableDateTime(activityStartLabel);
        const activityEnd = parseTableDateTime(activityEndLabel);
        const oneHourInMilliseconds = 60 * 60 * 1000;

        const beforeActivityStart = new Date(
          activityStart.getTime() - oneHourInMilliseconds
        );
        const justAfterActivityStart = new Date(
          activityStart.getTime() + oneHourInMilliseconds
        );

        const justBeforeActivityEnd = new Date(
          activityEnd.getTime() - oneHourInMilliseconds
        );
        const afterActivityEnd = new Date(
          activityEnd.getTime() + oneHourInMilliseconds
        );

        cy.get('@targetActivityRow').find('[data-cy="showShifts"]').click();

        cy.get('[data-cy="newShift"]').click();
        cy.get('.shift-dialog').should('be.visible');

        cy.get('[data-cy="locationInput"]').clear().type(SHIFT_LOCATION);
        cy.get('[data-cy="participantsLimitInput"]').clear().type(PARTICIPANTS_LIMIT);

        // Pick any valid dates to enable save; request payload will be overridden below.
        cy.get('#startTimeInput-input').click({ force: true });
        cy.get('#startTimeInput-wrapper.date-time-picker')
          .find('.datepicker-day-text')
          .eq(0)
          .click({ force: true });

        cy.get('#endTimeInput-input').click({ force: true });
        cy.get('#endTimeInput-wrapper.date-time-picker')
          .find('.datepicker-day-text')
          .eq(1)
          .click({ force: true });
          
        // --- ASSERTS ---
        
        // Lower bound violation: start time before activity start.
        cy.intercept('POST', /\/activities\/\d+\/shift$/, (req) => {
          req.body.startTime = beforeActivityStart.toISOString();
          req.body.endTime = justAfterActivityStart.toISOString();
        }).as('createShiftOutOfBoundsLower');

        cy.get('[data-cy="saveShift"]').should('be.enabled').click();
        cy.wait('@createShiftOutOfBoundsLower');
        cy.get('.v-alert.error:visible').should(
          'contain',
          SHIFT_DATES_OUT_OF_BOUNDS_ERROR
        );
        cy.get('.v-alert.error:visible').find('.v-alert__dismissible').click();
        cy.get('.v-overlay__scrim').should('not.be.visible');

        // Upper bound violation: end time after activity end.
        cy.intercept('POST', /\/activities\/\d+\/shift$/, (req) => {
          req.body.startTime = justBeforeActivityEnd.toISOString();
          req.body.endTime = afterActivityEnd.toISOString();
        }).as('createShiftOutOfBoundsUpper');

        cy.get('[data-cy="saveShift"]').should('be.enabled').click();
        cy.wait('@createShiftOutOfBoundsUpper');
        cy.get('.v-alert.error:visible').should(
          'contain',
          SHIFT_DATES_OUT_OF_BOUNDS_ERROR
        );
        cy.get('.v-alert.error:visible').find('.v-alert__dismissible').click();
        cy.get('.v-overlay__scrim').should('not.be.visible');
        
        cy.get('.shift-dialog').contains('button', 'Close').click();
      });

      it('disables create shift button when activity is not approved', () => {
        cy.intercept('GET', '/users/*/getInstitution', (req) => {
          req.continue((res) => {
            const targetActivity = res.body.activities.find(
              (activity) => activity.name === ACTIVITY_NAME,
            );
    
            if (targetActivity) {
              targetActivity.state = 'REPORTED';
            }
          });
        }).as('getInstitutionWithNonApprovedActivity');
    
        cy.demoMemberLogin();
    
        cy.get('[data-cy="institution"]').click();
        cy.get('[data-cy="activities"]').click();
        cy.wait('@getInstitutionWithNonApprovedActivity');
    
        cy.get('[data-cy="memberActivitiesTable"] tbody tr')
          .contains('td', ACTIVITY_NAME)
          .parent()
          .find('[data-cy="showShifts"]')
          .click();
    
        cy.url().should('include', '/shifts');
        cy.get('[data-cy="newShift"]').should('be.disabled');
    
        cy.logout();
      });

    cy.logout();
  });

  it('check error when sum of shift participants limits exceeds activity limit', () => {
    const FIRST_SHIFT_LOCATION = `${SHIFT_LOCATION} - A`;
    const SECOND_SHIFT_LOCATION = `${SHIFT_LOCATION} - B`;

    cy.demoMemberLogin();

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();

    cy.get('[data-cy="memberActivitiesTable"] tbody tr')
      .contains('td', ACTIVITY_NAME)
      .parent()
      .find('[data-cy="showShifts"]')
      .click();

    // Create first valid shift (participants limit 3).
    cy.get('[data-cy="newShift"]').click();
    cy.get('.shift-dialog').should('be.visible');

    cy.get('[data-cy="locationInput"]').clear().type(FIRST_SHIFT_LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').clear().type(PARTICIPANTS_LIMIT);

    cy.get('#startTimeInput-input').click({ force: true });
    cy.get('#startTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(0)
      .click({ force: true });

    cy.get('#endTimeInput-input').click({ force: true });
    cy.get('#endTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(1)
      .click({ force: true });

    cy.get('[data-cy="saveShift"]').should('not.be.disabled').click();
    cy.get('.shift-dialog').should('not.exist');

    // Try creating second shift with participants limit 3.
    // With demo data activity limit 5, total becomes 6 and must fail.
    cy.get('[data-cy="newShift"]').click();
    cy.get('.shift-dialog').should('be.visible');

    cy.get('[data-cy="locationInput"]').clear().type(SECOND_SHIFT_LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').clear().type(PARTICIPANTS_LIMIT);

    cy.get('#startTimeInput-input').click({ force: true });
    cy.get('#startTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(0)
      .click({ force: true });

    cy.get('#endTimeInput-input').click({ force: true });
    cy.get('#endTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(1)
      .click({ force: true });

    // --- ASSERTS ---
    cy.get('[data-cy="saveShift"]').should('be.enabled').click();

    cy.get('.v-alert.error:visible')
      .should('contain', SHIFT_PARTICIPANTS_LIMIT_EXCEEDS_ACTIVITY_PARTICIPANTS_LIMIT);

    cy.get('.v-alert.error:visible')
      .find('.v-alert__dismissible')
      .click();

    cy.get('.v-overlay__scrim').should('not.be.visible');
    cy.get('.shift-dialog').contains('button', 'Close').click();

    cy.logout();
  });
});