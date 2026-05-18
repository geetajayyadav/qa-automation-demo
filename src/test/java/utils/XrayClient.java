package utils;

import com.google.gson.*;
import org.apache.hc.client5.http.classic.methods.*;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.*;
import org.apache.hc.core5.http.io.entity.*;

/**
 * Xray for Jira Cloud REST API v2 client.
 *
 * Endpoint : https://xray.cloud.getxray.app/api/v2
 * Execution   : JSR-43
 *
 * Responsibilities:
 *  1. Authenticate and get bearer token
 *  2. Update each test run status (PASSED/FAILED) in the execution
 *  3. Link a Jira bug to a failed test run (@RealBug scenario)
 */
public class XrayClient {

    private final String baseUrl;
    private final String executionKey;
    private String bearerToken;

    public XrayClient() {
        this.baseUrl      = ConfigReader.xrayBaseUrl();
        this.executionKey = ConfigReader.xrayExecutionKey();
        this.bearerToken  = authenticate();
    }

    // ── Authenticate ───────────────────────────────────────────────────────

    private String authenticate() {
        JsonObject body = new JsonObject();
        body.addProperty("client_id",     ConfigReader.xrayClientId());
        body.addProperty("client_secret", ConfigReader.xrayClientSecret());

        for (int attempt = 1; attempt <= 3; attempt++) {
            try (CloseableHttpClient http = HttpClients.createDefault()) {
                HttpPost post = new HttpPost(baseUrl + "/authenticate");
                post.setHeader("Content-Type", "application/json");
                post.setEntity(new StringEntity(body.toString(), ContentType.APPLICATION_JSON));

                String token = http.execute(post, response -> {
                    String raw = EntityUtils.toString(response.getEntity()).replaceAll("\"", "").trim();
                    if (response.getCode() == 200) {
                        System.out.println("✅ Xray authenticated [EU endpoint].");
                        return raw;
                    } else {
                        System.err.println("❌ Xray auth failed [" + response.getCode() + "]: " + raw);
                        return null;
                    }
                });
                if (token != null) return token;
            } catch (Exception e) {
                System.err.println("⚠️ Xray auth attempt " + attempt + " failed: " + e.getMessage());
                if (attempt < 3) {
                    try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
                }
            }
        }
        System.err.println("❌ XrayClient: all authentication attempts failed.");
        return null;
    }

    // ── Update Test Run Status ─────────────────────────────────────────────

    /**
     * Updates a single test run inside execution JSR-43.
     *
     * @param testKey  Jira test issue key e.g. JSR-10
     * @param status   "PASSED" or "FAILED"
     * @param comment  Short comment attached to the run
     */
    public void updateTestRunStatus(String testKey, String status, String comment) {
        // Re-authenticate if token is missing (intermittent DNS failure on first try)
        if (bearerToken == null) bearerToken = authenticate();
        if (bearerToken == null) {
            System.err.println("⚠️  Xray token missing — skipping status update for " + testKey);
            return;
        }

        // Xray Cloud v2: GET test run ID first, then PATCH status
        String runId = getTestRunId(testKey);
        if (runId == null) {
            System.err.println("⚠️  Could not find test run for " + testKey + " in " + executionKey);
            return;
        }

        patchRunStatus(runId, testKey, status, comment);
    }

    private String getTestRunId(String testKey) {
        String query = String.format(
            "{\"query\": \"query { getTestRuns(testExecIssueIds: [\\\"%s\\\"], limit: 100) { results { id test { jira(fields:[\\\"key\\\"]) } } } }\"}",
            executionKey
        );

        for (int attempt = 1; attempt <= 3; attempt++) {
            try (CloseableHttpClient http = HttpClients.createDefault()) {
                HttpPost post = new HttpPost(baseUrl + "/graphql");
                post.setHeader("Authorization", "Bearer " + bearerToken);
                post.setHeader("Content-Type", "application/json");
                post.setEntity(new StringEntity(query, ContentType.APPLICATION_JSON));

                String result = http.execute(post, response -> {
                    if (response.getCode() == 200) {
                        String raw = EntityUtils.toString(response.getEntity());
                        JsonObject json = JsonParser.parseString(raw).getAsJsonObject();
                        JsonArray results = json.getAsJsonObject("data").getAsJsonObject("getTestRuns").getAsJsonArray("results");
                        for (JsonElement el : results) {
                            JsonObject run = el.getAsJsonObject();
                            String tk = run.getAsJsonObject("test").getAsJsonObject("jira").get("key").getAsString();
                            if (testKey.equals(tk)) {
                                return run.get("id").getAsString();
                            }
                        }
                    } else {
                        System.err.println("❌ GraphQL getTestRunId failed: " + response.getCode() + " " + EntityUtils.toString(response.getEntity()));
                    }
                    return null;
                });
                if (result != null) return result;
            } catch (Exception e) {
                System.err.println("⚠️ getTestRunId attempt " + attempt + " failed: " + e.getMessage());
                if (attempt < 3) {
                    try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
                }
            }
        }
        return null;
    }

    private void patchRunStatus(String runId, String testKey, String status, String comment) {
        String query = String.format(
            "{\"query\": \"mutation { updateTestRunStatus( id: \\\"%s\\\", status: \\\"%s\\\" ) }\"}",
            runId, status
        );

        for (int attempt = 1; attempt <= 3; attempt++) {
            try (CloseableHttpClient http = HttpClients.createDefault()) {
                HttpPost post = new HttpPost(baseUrl + "/graphql");
                post.setHeader("Authorization", "Bearer " + bearerToken);
                post.setHeader("Content-Type", "application/json");
                post.setEntity(new StringEntity(query, ContentType.APPLICATION_JSON));

                boolean ok = http.execute(post, response -> {
                    if (response.getCode() == 200) {
                        System.out.printf("📊 Xray updated: %-10s → %s%n", testKey, status);
                        return true;
                    } else {
                        String raw = EntityUtils.toString(response.getEntity());
                        System.err.printf("❌ Xray update failed for %s [%d]: %s%n", testKey, response.getCode(), raw);
                        return false;
                    }
                });
                if (ok) return;
            } catch (Exception e) {
                System.err.println("⚠️ patchRunStatus attempt " + attempt + " failed: " + e.getMessage());
                if (attempt < 3) {
                    try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
                }
            }
        }
        System.err.println("❌ XrayClient.patchRunStatus: all retries failed for " + testKey);
    }

    // ── Link Bug to Test Run ───────────────────────────────────────────────

    /**
     * Attaches a Jira Bug defect to the test run of a @RealBug scenario.
     * Visible in Xray execution view under "Defects" column.
     *
     * @param testKey Jira test issue key e.g. JSR-10
     * @param bugKey  Newly created bug key  e.g. JSR-44
     */
    public void linkBugToTestRun(String testKey, String bugKey) {
        // Re-authenticate if token is missing (intermittent DNS failure on first try)
        if (bearerToken == null) bearerToken = authenticate();
        if (bearerToken == null) {
            System.err.println("❌ linkBugToTestRun: no Xray token, cannot link " + bugKey + " to " + testKey);
            return;
        }

        String runId = getTestRunId(testKey);
        if (runId == null) {
            System.err.println("❌ linkBugToTestRun: could not find runId for " + testKey);
            return;
        }

        // Fetch the Jira internal numeric ID for the bug (Xray GraphQL requires this)
        String bugId = getJiraInternalId(bugKey);
        if (bugId == null) {
            System.err.println("⚠️ Could not fetch Jira internal ID for bug " + bugKey + " — will retry with key directly");
            // Fallback: try passing the key directly
            bugId = bugKey;
        }

        System.out.printf("🔗 Linking bug %s (id=%s) to test run %s (runId=%s)...%n",
            bugKey, bugId, testKey, runId);

        // Xray Cloud GraphQL: addDefectsToTestRun — with retry for DNS issues
        String query = String.format(
            "{\"query\": \"mutation { addDefectsToTestRun( id: \\\"%s\\\", issues: [\\\"%s\\\"] ) { addedDefects warnings } }\"}",
            runId, bugId
        );

        for (int attempt = 1; attempt <= 3; attempt++) {
            try (CloseableHttpClient http = HttpClients.createDefault()) {
                HttpPost post = new HttpPost(baseUrl + "/graphql");
                post.setHeader("Authorization", "Bearer " + bearerToken);
                post.setHeader("Content-Type", "application/json");
                post.setEntity(new StringEntity(query, ContentType.APPLICATION_JSON));

                boolean ok = http.execute(post, response -> {
                    String raw = EntityUtils.toString(response.getEntity());
                    if (response.getCode() == 200) {
                        if (raw.contains("\"errors\"")) {
                            System.err.printf("❌ linkBug GraphQL error for %s → %s: %s%n", testKey, bugKey, raw);
                            return false;
                        } else {
                            System.out.printf("✅ Bug %s linked to test run of %s in %s%n",
                                bugKey, testKey, executionKey);
                            return true;
                        }
                    } else {
                        System.err.printf("❌ linkBug failed [%d]: %s%n", response.getCode(), raw);
                        return false;
                    }
                });
                if (ok) return;
            } catch (Exception e) {
                System.err.println("⚠️ linkBugToTestRun attempt " + attempt + " failed: " + e.getMessage());
                if (attempt < 3) {
                    try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
                }
            }
        }
        System.err.println("❌ XrayClient.linkBugToTestRun: all retries failed for " + testKey + " → " + bugKey);
    }

    private String getJiraInternalId(String bugKey) {
        String jiraUrl = ConfigReader.jiraBaseUrl() + "/rest/api/3/issue/" + bugKey + "?fields=id";
        String creds = ConfigReader.jiraEmail() + ":" + ConfigReader.jiraToken();
        String authHeader = "Basic " + java.util.Base64.getEncoder().encodeToString(creds.getBytes());
        
        try (CloseableHttpClient http = HttpClients.createDefault()) {
            HttpGet get = new HttpGet(jiraUrl);
            get.setHeader("Authorization", authHeader);
            get.setHeader("Accept", "application/json");
            return http.execute(get, response -> {
                if (response.getCode() == 200) {
                    String raw = EntityUtils.toString(response.getEntity());
                    String id = JsonParser.parseString(raw).getAsJsonObject().get("id").getAsString();
                    System.out.println("   Jira internal ID for " + bugKey + " = " + id);
                    return id;
                } else {
                    System.err.println("❌ getJiraInternalId failed for " + bugKey + " [" + response.getCode() + "]");
                    return null;
                }
            });
        } catch (Exception e) {
            System.err.println("❌ getJiraInternalId exception: " + e.getMessage());
            return null;
        }
    }
}
