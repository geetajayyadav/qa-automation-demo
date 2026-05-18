# 📘 JSR QA Automation Demo — Beginner's Complete Guide

> **Who is this for?** Anyone new to Java and test automation who wants to understand this project from scratch, in plain English.

---

## 🗺️ Table of Contents

1. [What Does This Project Do?](#1-what-does-this-project-do)
2. [The Big Picture — How Everything Connects](#2-the-big-picture)
3. [Project Folder Structure](#3-project-folder-structure)
4. [Layer 1 — The Feature File (What to Test)](#4-layer-1--the-feature-file)
5. [Layer 2 — Step Definitions (How to Test)](#5-layer-2--step-definitions)
6. [Layer 3 — Page Object (The Web Page Actions)](#6-layer-3--page-object)
7. [Layer 4 — Hooks (Before & After Each Test)](#7-layer-4--hooks)
8. [Layer 5 — Utilities (Helper Tools)](#8-layer-5--utilities)
   - [ConfigReader](#configreader)
   - [DriverManager](#drivermanager)
   - [XrayClient](#xrayclient)
   - [JiraClient](#jiraclient)
9. [The Test Runner](#9-the-test-runner)
10. [Configuration File](#10-configuration-file)
11. [The Complete Flow — Step by Step](#11-the-complete-flow-step-by-step)
12. [The 3 Types of Test Failures](#12-the-3-types-of-test-failures)
13. [Key Concepts Glossary](#13-key-concepts-glossary)

---

## 1. What Does This Project Do?

Think of this project as a **robot QA engineer** that:

1. 🌐 **Opens a browser** and tests a login website automatically
2. ✅ **Reports results** to Jira Xray (your test management tool)
3. 🐛 **Creates bug tickets** in Jira automatically when a real product bug is found
4. 🔗 **Links the bug** to the failed test case in Xray

**The website being tested:** `https://practicetestautomation.com/practice-test-login/`

**The tool stack:**
| Tool | Purpose |
|------|---------|
| **Java** | The programming language everything is written in |
| **Selenium** | Controls the browser (clicks, types, reads text) |
| **Cucumber** | Lets you write tests in plain English |
| **JUnit 5** | Runs the tests |
| **LambdaTest** | Cloud browser farm — runs browsers in the cloud |
| **Xray (Jira)** | Tracks test results |
| **Jira** | Project management — stores bug tickets |
| **Maven** | Build tool — compiles and runs the project |

---

## 2. The Big Picture

Here is how all the pieces talk to each other:

```
You run:  mvn clean verify
              │
              ▼
      ┌──────────────┐
      │  TestRunner  │  ← Starts everything
      └──────┬───────┘
             │ reads
             ▼
      ┌──────────────┐
      │ login.feature│  ← Plain English test cases
      └──────┬───────┘
             │ maps to
             ▼
      ┌────────────────────┐
      │  Step Definitions  │  ← Java code for each step
      └──────┬─────────────┘
             │ uses
             ▼
      ┌──────────────┐
      │  LoginPage   │  ← Controls the browser
      └──────┬───────┘
             │ uses
             ▼
      ┌───────────────┐
      │ DriverManager │  ← Creates/destroys browser sessions
      └───────────────┘

After each test, Hooks.java runs:
      ┌─────────────┐      ┌────────────┐      ┌────────────┐
      │  XrayClient │ ───► │ Xray Cloud │      │ JiraClient │
      │  (updates   │      │ (updates   │      │ (creates   │
      │   status)   │      │  test run) │      │   bugs)    │
      └─────────────┘      └────────────┘      └────────────┘
```

---

## 3. Project Folder Structure

```
qa-automation-demo/
│
├── pom.xml                          ← Maven config (dependencies & plugins)
├── config.properties                ← All secrets & URLs (never share this!)
│
└── src/test/
    ├── java/
    │   ├── hooks/
    │   │   └── Hooks.java           ← Runs BEFORE and AFTER every test
    │   ├── pages/
    │   │   └── LoginPage.java       ← All browser actions for the login page
    │   ├── runners/
    │   │   └── TestRunner.java      ← The entry point — starts all tests
    │   ├── stepDefinitions/
    │   │   └── LoginSteps.java      ← Maps English sentences to Java code
    │   └── utils/
    │       ├── ConfigReader.java    ← Reads config.properties safely
    │       ├── DriverManager.java   ← Creates and manages the browser
    │       ├── JiraClient.java      ← Talks to Jira REST API
    │       └── XrayClient.java      ← Talks to Xray GraphQL API
    │
    └── resources/
        ├── config.properties        ← Your credentials & settings
        └── features/
            └── login.feature        ← Plain English test scenarios
```

---

## 4. Layer 1 — The Feature File

**File:** `src/test/resources/features/login.feature`

This is the **heart of your test cases**. It is written in a language called **Gherkin** — almost plain English. No Java knowledge needed to read it!

```gherkin
@TC001 @Smoke @PASS
Scenario: Successful login with valid credentials
  When the user enters username "student" and password "Password123"
  And the user clicks the login button
  Then the user should be redirected to the logged-in page
```

### What are the `@Tags`?

Tags are labels on each test. They serve two purposes:

| Tag | Meaning |
|-----|---------|
| `@TC001` | The test case number — maps to **JSR-98** in Xray |
| `@Smoke` | This is a smoke test (critical, runs first) |
| `@Regression` | Full regression test |
| `@PASS` | Expected to pass |
| `@FAIL_AUTOMATION` | Intentionally broken — automation defect |
| `@RealBug` | Real product bug — triggers auto Jira bug creation |
| `@WrongLocator` | Fails because locator ID is wrong in code |
| `@Timeout` | Fails because wait time is set to 0ms |
| `@PageNotLoading` | Fails because URL is wrong in code |

### This project has 10 test cases:

| TC | Xray Key | Expected Result | Why |
|----|----------|-----------------|-----|
| TC001 | JSR-98 | ✅ PASS | Valid login |
| TC002 | JSR-99 | ✅ PASS | Invalid username |
| TC003 | JSR-100 | ✅ PASS | Invalid password |
| TC004 | JSR-101 | ✅ PASS | Empty username |
| TC005 | JSR-102 | ✅ PASS | Empty password |
| TC006 | JSR-103 | ✅ PASS | Page elements visible |
| TC007 | JSR-104 | ❌ FAIL | Wrong element ID in code |
| TC008 | JSR-105 | ❌ FAIL | Wait time set to 0ms |
| TC009 | JSR-106 | ❌ FAIL | Wrong URL in test |
| TC010 | JSR-107 | ❌ FAIL | Real bug — element missing on site |

---

## 5. Layer 2 — Step Definitions

**File:** `src/test/java/stepDefinitions/LoginSteps.java`

Think of Step Definitions as a **dictionary** that translates English steps into Java code.

```
Feature file says:                         Java code does:
────────────────────────────────────────────────────────
"the user enters username 'student'"  →  loginPage.enterUsername("student")
"the user clicks the login button"    →  loginPage.clickLogin()
"the user should be redirected..."   →  loginPage.verifyRedirect()
```

Each method has a special annotation that connects it to the feature file:

```java
// The @When annotation tells Cucumber:
// "when you see this sentence, run this method"

@When("the user enters username {string} and password {string}")
public void enterCreds(String username, String password) {
    loginPage.enterUsername(username);
    loginPage.enterPassword(password);
}
```

**Key idea:** The `{string}` in the annotation matches the `"student"` in the feature file and passes it as a variable to Java.

---

## 6. Layer 3 — Page Object

**File:** `src/test/java/pages/LoginPage.java`

This class represents **one web page** — the login page. It contains all the actions you can do on that page.

This pattern is called **Page Object Model (POM)** — a best practice in automation.

```
Why Page Object Model?
─────────────────────────────────────────────────────────────
PROBLEM:  If the login button ID changes on the website,
          you'd have to update it in 10 different test files.

SOLUTION: Put ALL login page actions in ONE file (LoginPage.java).
          Now if anything changes, you only update ONE place.
```

**How it finds elements on the page:**

```java
// This finds the username input box by its HTML id="username"
private final By usernameField = By.id("username");

// This finds it and types in it
public void enterUsername(String username) {
    driver.findElement(usernameField).sendKeys(username);
}
```

---

## 7. Layer 4 — Hooks

**File:** `src/test/java/hooks/Hooks.java`

Hooks are special methods that **automatically run before or after every test**. Think of them as a setup/cleanup crew.

```
BEFORE each test:
  @Before (order=1) → Check Jira & Xray connectivity
  @Before (order=2) → Open the browser

RUN THE TEST...

AFTER each test:
  @After → Close the browser
         → Update Xray with PASSED or FAILED
         → If @RealBug AND failed → create Jira bug + link it
```

### The Smart Bug Workflow in Hooks:

```java
// After every test, this runs:
@After
public void tearDown(Scenario scenario) {

    // 1. Close the browser
    DriverManager.quitDriver();

    // 2. Tell Xray if the test passed or failed
    xray.updateTestRunStatus(testKey, status, comment);

    // 3. ONLY for @RealBug scenarios that failed:
    if (!passed && tags.contains("@RealBug")) {
        String bugKey = jira.createBug(...);    // Create JSR-XXX in Jira
        xray.linkBugToTestRun(testKey, bugKey); // Link it to Xray
    }
}
```

### The TC Tag → Xray Key Map:

```java
// This is how @TC001 becomes JSR-98 in Xray
Map<String, String> TC_KEY_MAP = Map.of(
    "@TC001", "JSR-98",
    "@TC002", "JSR-99",
    // ... and so on
    "@TC010", "JSR-107"
);
```

---

## 8. Layer 5 — Utilities

These are **helper classes** — reusable tools used by the rest of the project.

---

### ConfigReader

**File:** `src/test/java/utils/ConfigReader.java`

This class reads your `config.properties` file and gives you the values.

```
config.properties says:   JIRA_BASE_URL=https://beyou.atlassian.net
ConfigReader returns:     ConfigReader.jiraBaseUrl() → "https://beyou.atlassian.net"
```

**Why have this?** So you never hardcode secrets inside Java files. You change credentials in one file only.

---

### DriverManager

**File:** `src/test/java/utils/DriverManager.java`

This class **creates and destroys your browser** (WebDriver).

```
If LT_USERNAME is provided → Open browser on LambdaTest cloud ☁️
If LT_USERNAME is empty    → Open browser locally on your machine 💻
```

**Important concept — ThreadLocal:**

```java
// ThreadLocal means: each test thread gets its OWN browser
// This prevents tests from interfering with each other
private static ThreadLocal<WebDriver> driverThread = new ThreadLocal<>();
```

Think of it like: each runner at a race gets their own lane — they don't crash into each other.

---

### XrayClient

**File:** `src/test/java/utils/XrayClient.java`

This class talks to **Xray Cloud** (the test management tool in Jira).

**What it does:**

```
Step 1: Authenticate
  POST https://eu.xray.cloud.getxray.app/api/v2/authenticate
  → Gets a token (like a session ID / password for API calls)

Step 2: Get Test Run ID
  POST graphql → "find the test run for JSR-107 in execution JSR-43"
  → Gets an internal ID like "6a093cccd76935bdda37d55d"

Step 3: Update Status
  POST graphql → "set test run 6a093ccc... to PASSED"

Step 4: Link Bug (only for @RealBug)
  POST graphql → "attach bug JSR-115 to test run 6a093ccc..."
```

**Important:** Xray Cloud uses **GraphQL** (not regular REST API). GraphQL lets you ask for exactly the data you need in one request.

**Retry Logic:** Because DNS can sometimes fail on networks, each call retries up to **3 times** before giving up.

---

### JiraClient

**File:** `src/test/java/utils/JiraClient.java`

This class talks to **Jira Cloud** to create bug tickets automatically.

```
Step 1: Create a Bug
  POST https://beyou.atlassian.net/rest/api/3/issue
  → Creates "[AUTO-BUG] Remember Me checkbox missing"
  → Returns the new key: JSR-115

Step 2: Add a Comment
  POST /rest/api/3/issue/JSR-115/comment
  → Adds automation metadata to the bug
```

**Authentication:** Uses **Basic Auth** — your email + API token encoded in Base64.

---

## 9. The Test Runner

**File:** `src/test/java/runners/TestRunner.java`

This is the **entry point** — when Maven runs `mvn clean verify`, it finds this class first.

```java
@Suite
@IncludeEngines("cucumber")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME,
    value = "stepDefinitions, hooks")    // ← Where are step defs & hooks?
@ConfigurationParameter(key = FEATURES_PROPERTY_NAME,
    value = "src/test/resources/features") // ← Where are feature files?
```

Think of the TestRunner as a **conductor** — it tells Cucumber where to find the music (features) and the musicians (step definitions).

---

## 10. Configuration File

**File:** `src/test/resources/config.properties`

All your secrets and settings live here. **Never commit this to Git!**

```properties
# ── JIRA ──────────────────────────────────
JIRA_BASE_URL=https://beyou.atlassian.net      ← Your Jira site URL
JIRA_EMAIL=antimyadav0608@gmail.com            ← Your Jira login email
JIRA_TOKEN=ATATT3x...                          ← API token (like a password)
JIRA_PROJECT_KEY=JSR                           ← Project where bugs are created

# ── XRAY ──────────────────────────────────
XRAY_BASE_URL=https://eu.xray.cloud.getxray.app/api/v2
XRAY_CLIENT_ID=5AE53F5...                      ← Xray app credentials
XRAY_CLIENT_SECRET=37ab855...                  ← Xray app secret
XRAY_EXECUTION_KEY=JSR-43                      ← The test execution in Xray

# ── LAMBDATEST ────────────────────────────
LT_USERNAME=antimyadav0608                     ← LambdaTest account
LT_ACCESS_KEY=LT_ojEPqA...                     ← LambdaTest API key
LT_GRID_URL=https://hub.lambdatest.com/wd/hub  ← LambdaTest grid endpoint
```

---

## 11. The Complete Flow — Step by Step

Here is **exactly** what happens when you run `mvn clean verify "-DLT_USERNAME="`:

```
1. Maven compiles all Java files
   └─ Produces .class files in target/

2. TestRunner.java starts
   └─ Tells Cucumber: "run all features, use these step defs"

3. Cucumber reads login.feature
   └─ Finds 10 scenarios to run, one by one

4. For EACH scenario:

   a. @Before (order=1) — Hooks.java
      └─ Checks Jira & Xray connections (once, first time only)

   b. @Before (order=2) — Hooks.java
      └─ DriverManager.initDriver() → Opens Chrome on LambdaTest ☁️

   c. Background step runs
      └─ LoginPage.navigateTo() → Goes to the login website

   d. Scenario steps run
      └─ LoginSteps calls → LoginPage → Selenium clicks/types

   e. @After — Hooks.java
      └─ DriverManager.quitDriver() → Closes browser
      └─ XrayClient.updateTestRunStatus() → Updates Xray
      └─ If @RealBug AND failed:
            JiraClient.createBug() → Creates JSR-XXX
            JiraClient.addComment() → Adds automation details
            XrayClient.linkBugToTestRun() → Links bug to Xray

5. After all 10 scenarios:
   └─ Cucumber generates JSON report
   └─ Maven plugin converts to HTML report in target/cucumber-reports/
```

---

## 12. The 3 Types of Test Failures

This project intentionally shows **3 different failure types** — great for a demo!

### Type 1: Automation Defect — Wrong Locator (TC007)
```
Problem:  The code looks for an element with ID "forgot-password-link-WRONG-ID"
          But the real ID on the website is "forgot-password"
Result:   NoSuchElementException — element not found
Who fix:  The AUTOMATION ENGINEER fixes the test code
```

### Type 2: Automation Defect — Zero Timeout (TC008)
```
Problem:  The code waits 0 milliseconds for a page to load
          No computer can respond in 0ms!
Result:   TimeoutException — waited, gave up immediately
Who fix:  The AUTOMATION ENGINEER fixes the wait time
```

### Type 3: Real Product Bug (TC010)
```
Problem:  Requirements say "Remember Me" checkbox should be on the login page
          But it's NOT actually there on the website
Result:   TimeoutException — element never appears after 10 seconds
Who fix:  The DEVELOPER fixes the website
Action:   Hooks.java automatically creates a Jira bug + links it to Xray
```

---

## 13. Key Concepts Glossary

| Term | Simple Explanation |
|------|--------------------|
| **Selenium** | A library that lets Java control a web browser |
| **WebDriver** | The object that represents the browser in code |
| **Cucumber** | Lets you write tests in English using Given/When/Then |
| **Gherkin** | The English-like language used in `.feature` files |
| **BDD** | Behaviour Driven Development — write tests from user's perspective |
| **Page Object Model** | Each web page has its own Java class — keeps code tidy |
| **Maven** | Manages dependencies (libraries) and builds/runs the project |
| **pom.xml** | Maven's config file — lists all libraries your project needs |
| **LambdaTest** | A cloud service providing real browsers for testing |
| **Xray** | A Jira plugin for test management — tracks test runs |
| **GraphQL** | A modern API query language (used by Xray Cloud) |
| **REST API** | Standard way to communicate over the internet using HTTP |
| **Bearer Token** | A temporary password used to authenticate API calls |
| **Basic Auth** | Encoding email+password in Base64 for API authentication |
| **ThreadLocal** | Java feature that gives each thread its own copy of a variable |
| **@Before / @After** | Cucumber hooks — code that runs before/after each test |
| **@Tag** | Labels on scenarios — used to filter or identify tests |
| **Scenario** | One test case in a feature file |
| **Step Definition** | Java method that matches an English step in the feature file |
| **Assertion** | Checking that something is true — e.g., `assertEquals("PASS", result)` |

---

## 🚀 How to Run the Project

```powershell
# Run all tests on LambdaTest cloud:
mvn clean verify "-DLT_USERNAME="

# Run tests locally on your machine (Chrome must be installed):
mvn clean verify
```

After running, find your HTML report at:
```
target/cucumber-reports/cucumber-html-reports/overview-features.html
```

---

*Made with ❤️ — JSR QA Automation Demo Project*
