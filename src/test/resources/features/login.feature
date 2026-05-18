# ============================================================
# Feature  : Practice Test Login Page
# Site     : https://practicetestautomation.com/practice-test-login/
# Project  : JSR (beyou.atlassian.net)
# Execution: JSR-43
#
# TC001-TC006  → PASS  (Xray updated PASSED)
# TC007        → FAIL  automation defect: wrong locator
# TC008        → FAIL  automation defect: timeout exception
# TC009        → FAIL  automation defect: page not loading
# TC010        → FAIL  @RealBug → Jira bug auto-created + linked in JSR-43
# ============================================================

Feature: Login Page Automation - JSR Project

  Background:
    Given the user navigates to the login page

  # ─────────────────────────────────────────────────────────
  # PASS Scenarios (TC001 - TC006)
  # ─────────────────────────────────────────────────────────

  @TC001 @Smoke @PASS
  Scenario: Successful login with valid credentials
    When the user enters username "student" and password "Password123"
    And the user clicks the login button
    Then the user should be redirected to the logged-in page
    And the logged-in page should display "Congratulations"

  @TC002 @Regression @PASS
  Scenario: Login fails with invalid username
    When the user enters username "wrongUser" and password "Password123"
    And the user clicks the login button
    Then an error message "Your username is invalid!" should be displayed

  @TC003 @Regression @PASS
  Scenario: Login fails with invalid password
    When the user enters username "student" and password "wrongPass"
    And the user clicks the login button
    Then an error message "Your password is invalid!" should be displayed

  @TC004 @Regression @PASS
  Scenario: Login fails when username field is empty
    When the user enters username "" and password "Password123"
    And the user clicks the login button
    Then an error message "Your username is invalid!" should be displayed

  @TC005 @Regression @PASS
  Scenario: Login fails when password field is empty
    When the user enters username "student" and password ""
    And the user clicks the login button
    Then an error message "Your password is invalid!" should be displayed

  @TC006 @Smoke @PASS
  Scenario: Login page title and elements are visible
    Then the page title should be "Test Login | Practice Test Automation"
    And the username field should be visible
    And the password field should be visible
    And the submit button should be visible

  # ─────────────────────────────────────────────────────────
  # FAIL Scenarios - Automation Defects (TC007 - TC009)
  # These are test script issues, NOT product bugs
  # ─────────────────────────────────────────────────────────

  @TC007 @WrongLocator @FAIL_AUTOMATION
  Scenario: Verify forgot password link - wrong locator used
    # Automation defect: locator ID is intentionally wrong
    # Failure type: NoSuchElementException
    When the user clicks the forgot password link using wrong locator
    Then the forgot password page should be displayed

  @TC008 @Timeout @FAIL_AUTOMATION
  Scenario: Login with zero timeout causing TimeoutException
    # Automation defect: WebDriverWait set to 1ms — unrealistic wait
    # Failure type: TimeoutException
    When the user enters username "student" and password "Password123"
    And the user clicks the login button with zero timeout
    Then the success message should appear within 0 milliseconds

  @TC009 @PageNotLoading @FAIL_AUTOMATION
  Scenario: Verify dashboard after navigating to non-existent URL
    # Automation defect: wrong URL used in test script
    # Failure type: Element not found on 404 page
    When the user navigates directly to "https://practicetestautomation.com/non-existent-page-xyz"
    Then the dashboard header "Welcome to your account" should be displayed

  # ─────────────────────────────────────────────────────────
  # FAIL Scenario - REAL PRODUCT BUG (TC010)
  # @RealBug → triggers auto Jira bug creation in JSR project
  #           → bug linked to JSR-43 in Xray
  # ─────────────────────────────────────────────────────────

  @TC010 @RealBug @FAIL_PRODUCT
  Scenario: Verify remember me checkbox is present and functional
    # PRODUCT BUG: "Remember Me" checkbox (id=rememberMe) does not exist
    # on the login page per requirements spec.
    # On failure → Hooks.java auto-creates JSR-XX bug + links to JSR-43
    When the user ticks the "Remember me" checkbox on the login form
    Then the checkbox should remain checked after page interaction
