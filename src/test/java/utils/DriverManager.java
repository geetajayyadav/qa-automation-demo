package utils;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

import java.net.URL;
import java.util.HashMap;

/**
 * Thread-safe WebDriver factory.
 *
 * Auto-detects mode:
 * LT_USERNAME set in config → LambdaTest RemoteWebDriver
 * LT_USERNAME absent → Local headless Chrome
 */
public class DriverManager {

    private static final ThreadLocal<WebDriver> driverThread = new ThreadLocal<>();

    public static void initDriver() {
        String ltUser = ConfigReader.ltUsername();
        if (ltUser != null && !ltUser.isEmpty()) {
            initLambdaTest(ltUser);
        } else {
            initLocalChrome();
        }
    }

    // ── Local Chrome (fallback) ────────────────────────────────────────────

    private static void initLocalChrome() {
        System.out.println("🖥️  Starting local Chrome (headless)...");
        WebDriverManager.chromedriver().setup();
        ChromeOptions opts = new ChromeOptions();
        opts.addArguments("--headless=new", "--no-sandbox",
                "--disable-dev-shm-usage", "--window-size=1920,1080");
        driverThread.set(new ChromeDriver(opts));
        System.out.println("✅ Local Chrome ready.");
    }

    // ── LambdaTest RemoteWebDriver ─────────────────────────────────────────

    private static void initLambdaTest(String ltUser) {
        System.out.println("☁️  Connecting to LambdaTest grid...");
        String ltKey = ConfigReader.ltAccessKey();
        String gridUrl = ConfigReader.ltGridUrl();

        ChromeOptions browserOptions = new ChromeOptions();
        browserOptions.setPlatformName("Windows 10");
        browserOptions.setBrowserVersion("latest");

        HashMap<String, Object> ltOptions = new HashMap<>();
        ltOptions.put("username", ltUser);
        ltOptions.put("accessKey", ltKey);
        ltOptions.put("build", "JSR-Demo-" + System.currentTimeMillis());
        ltOptions.put("project", "Practice Login Automation - JSR");
        ltOptions.put("name", "Login Regression Suite");
        ltOptions.put("w3c", true);
        ltOptions.put("plugin", "java-testNG:cucumber");
        ltOptions.put("video", true); // record session video
        ltOptions.put("visual", true); // screenshot on each command
        ltOptions.put("network", true); // capture network logs
        ltOptions.put("console", true); // capture browser console
        ltOptions.put("terminal", true); // capture terminal logs

        browserOptions.setCapability("LT:Options", ltOptions);

        try {
            String hubUrl = "https://" + ltUser + ":" + ltKey + "@" +
                    gridUrl.replace("https://", "");
            driverThread.set(new RemoteWebDriver(new URL(hubUrl), browserOptions));
            System.out.println("✅ LambdaTest connected — Username: " + ltUser);
        } catch (Exception e) {
            throw new RuntimeException("❌ LambdaTest connection failed: " + e.getMessage(), e);
        }
    }

    // ── Public API ─────────────────────────────────────────────────────────

    public static WebDriver getDriver() {
        if (driverThread.get() == null)
            initDriver();
        return driverThread.get();
    }

    public static void quitDriver() {
        if (driverThread.get() != null) {
            driverThread.get().quit();
            driverThread.remove();
            System.out.println("🔒 WebDriver session closed.");
        }
    }
}
