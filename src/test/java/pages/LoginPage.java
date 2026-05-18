package pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;
import java.time.Duration;

public class LoginPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    // ── Correct locators ───────────────────────────────────────────────────
    private final By usernameField  = By.id("username");
    private final By passwordField  = By.id("password");
    private final By submitButton   = By.id("submit");
    private final By errorMessage   = By.id("error");
    private final By successHeading = By.cssSelector("h1.post-title");
    private final By bodyText       = By.cssSelector(".post-content p");

    // ── TC007: Intentionally WRONG locator ────────────────────────────────
    private final By forgotPasswordWRONG = By.id("forgot-password-link-WRONG-ID");

    // ── TC010: Non-existent element (real product bug) ────────────────────
    private final By rememberMeCheckbox = By.id("rememberMe");

    public LoginPage(WebDriver driver) {
        this.driver = driver;
        this.wait   = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public void navigateToLoginPage() {
        driver.get("https://practicetestautomation.com/practice-test-login/");
    }

    public void navigateTo(String url) {
        driver.get(url);
    }

    public void enterUsername(String u) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(usernameField)).clear();
        driver.findElement(usernameField).sendKeys(u);
    }

    public void enterPassword(String p) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(passwordField)).clear();
        driver.findElement(passwordField).sendKeys(p);
    }

    public void clickSubmit() {
        wait.until(ExpectedConditions.elementToBeClickable(submitButton)).click();
    }

    /** TC008: Zero-timeout click → TimeoutException */
    public void clickSubmitZeroTimeout() {
        new WebDriverWait(driver, Duration.ofMillis(1))
            .until(ExpectedConditions.stalenessOf(driver.findElement(submitButton)));
    }

    /** TC007: Wrong locator → NoSuchElementException */
    public void clickForgotPasswordWrongLocator() {
        driver.findElement(forgotPasswordWRONG).click();
    }

    /** TC010: Real bug — element not in DOM → TimeoutException */
    public void tickRememberMe() {
        WebElement cb = wait.until(
            ExpectedConditions.presenceOfElementLocated(rememberMeCheckbox));
        if (!cb.isSelected()) cb.click();
    }

    public boolean isRememberMeChecked() {
        return driver.findElement(rememberMeCheckbox).isSelected();
    }

    public String getPageTitle()       { return driver.getTitle(); }
    public String getErrorMessage()    { return wait.until(ExpectedConditions.visibilityOfElementLocated(errorMessage)).getText(); }
    public String getSuccessHeading()  { return wait.until(ExpectedConditions.visibilityOfElementLocated(successHeading)).getText(); }
    public String getBodyText()        { return wait.until(ExpectedConditions.visibilityOfElementLocated(bodyText)).getText(); }
    public boolean isUsernameVisible() { return driver.findElement(usernameField).isDisplayed(); }
    public boolean isPasswordVisible() { return driver.findElement(passwordField).isDisplayed(); }
    public boolean isSubmitVisible()   { return driver.findElement(submitButton).isDisplayed(); }
}
