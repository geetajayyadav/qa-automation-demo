package hooks;

import io.cucumber.java.*;
import utils.DriverManager;
import utils.JiraClient;
import utils.XrayClient;

import java.util.Collection;
import java.util.Map;

/**
 * Cucumber lifecycle hooks for the JSR project demo.
 *
 * Xray Test Key Mapping:
 *   @TC001 → JSR-98
 *   @TC002 → JSR-99
 *   @TC003 → JSR-100
 *   @TC004 → JSR-101
 *   @TC005 → JSR-102
 *   @TC006 → JSR-103
 *   @TC007 → JSR-104
 *   @TC008 → JSR-105
 *   @TC009 → JSR-106
 *   @TC010 → JSR-107
 */
public class Hooks {

    private static boolean apisVerified = false;

    private final XrayClient xray = new XrayClient();
    private final JiraClient jira = new JiraClient();

    // ── TC tag → Xray Test issue key ─────────────────────────────────────
    private static final Map<String, String> TC_KEY_MAP = Map.of(
        "@TC001", "JSR-98",
        "@TC002", "JSR-99",
        "@TC003", "JSR-100",
        "@TC004", "JSR-101",
        "@TC005", "JSR-102",
        "@TC006", "JSR-103",
        "@TC007", "JSR-104",
        "@TC008", "JSR-105",
        "@TC009", "JSR-106",
        "@TC010", "JSR-107"
    );

    // ── Before ─────────────────────────────────────────────────────────────

    @Before(order = 1)
    public void verifyConnectivity() {
        if (!apisVerified) {
            System.out.println("\n╔══════════════════════════════════════════════╗");
            System.out.println("║      Verifying API connectivity...           ║");
            System.out.println("╚══════════════════════════════════════════════╝");
            jira.ping();
            apisVerified = true;
        }
    }

    @Before(order = 2)
    public void setUp(Scenario scenario) {
        System.out.println("\n┌──────────────────────────────────────────────────┐");
        System.out.println("│ ▶  " + scenario.getName());
        System.out.println("│    Tags: " + scenario.getSourceTagNames());
        System.out.println("└──────────────────────────────────────────────────┘");
        DriverManager.initDriver();
    }

    // ── After ──────────────────────────────────────────────────────────────

    @After
    public void tearDown(Scenario scenario) {
        boolean passed   = !scenario.isFailed();
        String  testKey  = resolveTestKey(scenario);
        String  status   = passed ? "PASSED" : "FAILED";
        Collection<String> tags = scenario.getSourceTagNames();

        System.out.println("\n┌──────────────────────────────────────────────────┐");
        System.out.printf ("│ %s  %s%n", passed ? "✅" : "❌", scenario.getName());
        System.out.printf ("│    Xray Key : %s  →  %s%n", testKey, status);

        // ── 1. Quit browser ────────────────────────────────────────────────
        DriverManager.quitDriver();

        // ── 2. Update Xray test run ────────────────────────────────────────
        String comment = passed
            ? "Automated test passed."
            : buildFailComment(tags, scenario.getName());

        xray.updateTestRunStatus(testKey, status, comment);

        // ── 3. @RealBug workflow ───────────────────────────────────────────
        if (!passed && tags.contains("@RealBug")) {
            System.out.println("│    🐛 @RealBug — creating Jira bug...");
            runRealBugWorkflow(scenario, testKey);
        }

        // ── 4. Log automation defect type ──────────────────────────────────
        if (!passed && !tags.contains("@RealBug")) {
            if      (tags.contains("@WrongLocator"))   logDefect("Wrong/missing locator → NoSuchElementException");
            else if (tags.contains("@Timeout"))        logDefect("Zero timeout → TimeoutException");
            else if (tags.contains("@PageNotLoading")) logDefect("Bad URL → page not found / element missing");
        }

        System.out.println("└──────────────────────────────────────────────────┘\n");
    }

    // ── Real Bug Workflow ──────────────────────────────────────────────────

    private void runRealBugWorkflow(Scenario scenario, String testKey) {
        String description =
            "Steps to Reproduce:\n" +
            "1. Open https://practicetestautomation.com/practice-test-login/\n" +
            "2. Inspect the login form carefully.\n" +
            "3. 'Remember Me' checkbox (id='rememberMe') is absent from the DOM.\n\n" +
            "Expected : A 'Remember Me' checkbox should appear below the password field.\n" +
            "Actual   : Element not found — TimeoutException thrown after 10s wait.\n\n" +
            "Impact   : Users cannot persist login sessions across browser restarts.\n" +
            "Severity : High — core UX requirement missing.";

        String bugKey = jira.createBug(
            "Remember Me checkbox missing on login form",
            description,
            scenario.getName()
        );

        if (bugKey != null) {
            jira.addComment(bugKey,
                "🤖 Auto-detected by Cucumber regression suite.\n" +
                "Test Case: " + testKey + " | Execution: JSR-43\n" +
                "Scenario : " + scenario.getName() + "\n" +
                "Framework: Selenium 4 + Cucumber 7 | Grid: LambdaTest");

            xray.linkBugToTestRun(testKey, bugKey);

            System.out.println("│    ✅ Bug " + bugKey + " created and linked to " + testKey);
            System.out.println("│    🔗 https://beyou.atlassian.net/browse/" + bugKey);
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    /**
     * Looks up the correct Xray test issue key from the TC tag.
     * Uses the explicit map: @TC001 → JSR-98, @TC010 → JSR-107, etc.
     */
    private String resolveTestKey(Scenario scenario) {
        return scenario.getSourceTagNames().stream()
            .filter(TC_KEY_MAP::containsKey)
            .map(TC_KEY_MAP::get)
            .findFirst()
            .orElse("JSR-0");
    }

    private String buildFailComment(Collection<String> tags, String name) {
        if (tags.contains("@WrongLocator"))   return "FAIL: Wrong locator used — NoSuchElementException (automation defect)";
        if (tags.contains("@Timeout"))        return "FAIL: TimeoutException with 0ms wait (automation defect)";
        if (tags.contains("@PageNotLoading")) return "FAIL: Page not loaded — invalid URL used (automation defect)";
        if (tags.contains("@RealBug"))        return "FAIL: Product defect — element does not exist. Jira bug auto-created and linked.";
        return "FAIL: " + name;
    }

    private void logDefect(String reason) {
        System.out.println("│    ⚙️  Automation defect: " + reason);
    }
}
