package stepDefinitions;

import io.cucumber.java.en.*;
import org.junit.jupiter.api.Assertions;
import pages.LoginPage;
import utils.DriverManager;

public class LoginSteps {

    private final LoginPage page = new LoginPage(DriverManager.getDriver());

    @Given("the user navigates to the login page")
    public void navigate()                                    { page.navigateToLoginPage(); }

    @When("the user enters username {string} and password {string}")
    public void enterCreds(String u, String p)               { page.enterUsername(u); page.enterPassword(p); }

    @And("the user clicks the login button")
    public void clickLogin()                                  { page.clickSubmit(); }

    // TC001
    @Then("the user should be redirected to the logged-in page")
    public void verifyRedirect() {
        Assertions.assertTrue(page.getSuccessHeading().contains("Logged In Successfully"));
    }

    @And("the logged-in page should display {string}")
    public void verifyBodyContains(String text) {
        Assertions.assertTrue(page.getBodyText().contains(text),
            "Body should contain: " + text);
    }

    // TC002-TC005
    @Then("an error message {string} should be displayed")
    public void verifyError(String expected) {
        Assertions.assertEquals(expected, page.getErrorMessage());
    }

    // TC006
    @Then("the page title should be {string}")
    public void verifyTitle(String expected) {
        Assertions.assertEquals(expected, page.getPageTitle());
    }

    @And("the username field should be visible")
    public void usernameVisible()  { Assertions.assertTrue(page.isUsernameVisible()); }

    @And("the password field should be visible")
    public void passwordVisible()  { Assertions.assertTrue(page.isPasswordVisible()); }

    @And("the submit button should be visible")
    public void submitVisible()    { Assertions.assertTrue(page.isSubmitVisible()); }

    // TC007 — wrong locator
    @When("the user clicks the forgot password link using wrong locator")
    public void wrongLocator()     { page.clickForgotPasswordWrongLocator(); }

    @Then("the forgot password page should be displayed")
    public void verifyForgotPage() {
        Assertions.assertTrue(DriverManager.getDriver().getCurrentUrl().contains("forgot"));
    }

    // TC008 — timeout
    @And("the user clicks the login button with zero timeout")
    public void zeroTimeout()      { page.clickSubmitZeroTimeout(); }

    @Then("the success message should appear within {int} milliseconds")
    public void neverReached(int ms) { Assertions.fail("Should not reach this step"); }

    // TC009 — page not loading
    @When("the user navigates directly to {string}")
    public void navigateTo(String url) { page.navigateTo(url); }

    @Then("the dashboard header {string} should be displayed")
    public void verifyDashboard(String h) {
        Assertions.assertEquals(h, page.getSuccessHeading());
    }

    // TC010 — real bug
    @When("the user ticks the {string} checkbox on the login form")
    public void tickCheckbox(String name) { page.tickRememberMe(); }

    @Then("the checkbox should remain checked after page interaction")
    public void verifyChecked() {
        Assertions.assertTrue(page.isRememberMeChecked());
    }
}
