package utils;

import com.google.gson.*;
import org.apache.hc.client5.http.classic.methods.*;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.*;
import org.apache.hc.core5.http.io.entity.*;

import java.util.Base64;

/**
 * Jira Cloud REST API v3 client.
 * Project : JSR (beyou.atlassian.net)
 *
 * Used by Hooks.java to:
 *  1. Create a Bug when a @RealBug scenario fails
 *  2. Add an automation metadata comment to the bug
 */
public class JiraClient {

    private final String baseUrl;
    private final String authHeader;
    private final String projectKey;

    public JiraClient() {
        this.baseUrl    = ConfigReader.jiraBaseUrl();
        this.projectKey = ConfigReader.jiraProjectKey();
        String creds    = ConfigReader.jiraEmail() + ":" + ConfigReader.jiraToken();
        this.authHeader = "Basic " + Base64.getEncoder().encodeToString(creds.getBytes());
    }

    // ── Connectivity check ─────────────────────────────────────────────────

    /**
     * Quick ping to verify Jira credentials are valid.
     * Called once at startup from Hooks.java.
     */
    public boolean ping() {
        try (CloseableHttpClient http = HttpClients.createDefault()) {
            HttpGet get = new HttpGet(baseUrl + "/rest/api/3/myself");
            get.setHeader("Authorization", authHeader);
            get.setHeader("Accept", "application/json");
            return http.execute(get, response -> {
                boolean ok = response.getCode() == 200;
                if (ok) {
                    JsonObject me = JsonParser.parseString(
                        EntityUtils.toString(response.getEntity())).getAsJsonObject();
                    System.out.println("✅ Jira connected — logged in as: "
                        + me.get("displayName").getAsString());
                } else {
                    System.err.println("❌ Jira ping failed. HTTP " + response.getCode());
                }
                return ok;
            });
        } catch (Exception e) {
            System.err.println("❌ Jira ping exception: " + e.getMessage());
            return false;
        }
    }

    // ── Create Bug ─────────────────────────────────────────────────────────

    /**
     * Creates a Bug in the JSR project.
     * @return Jira issue key e.g. "JSR-44", or null on failure.
     */
    public String createBug(String summary, String description, String scenarioName) {
        String endpoint = baseUrl + "/rest/api/3/issue";

        JsonObject fields = new JsonObject();

        JsonObject project = new JsonObject();
        project.addProperty("key", projectKey);
        fields.add("project", project);

        fields.addProperty("summary", "[AUTO-BUG] " + summary);

        JsonObject issueType = new JsonObject();
        issueType.addProperty("name", "Bug");
        fields.add("issuetype", issueType);

        JsonObject priority = new JsonObject();
        priority.addProperty("name", "High");
        fields.add("priority", priority);

        fields.add("description", buildAdf(description, scenarioName));

        JsonArray labels = new JsonArray();
        labels.add("automation");
        labels.add("real-bug");
        labels.add("regression");
        fields.add("labels", labels);

        JsonObject body = new JsonObject();
        body.add("fields", fields);

        try (CloseableHttpClient http = HttpClients.createDefault()) {
            HttpPost post = new HttpPost(endpoint);
            post.setHeader("Authorization", authHeader);
            post.setHeader("Content-Type", "application/json");
            post.setHeader("Accept", "application/json");
            post.setEntity(new StringEntity(body.toString(), ContentType.APPLICATION_JSON));

            return http.execute(post, response -> {
                String raw = EntityUtils.toString(response.getEntity());
                if (response.getCode() == 201) {
                    String key = JsonParser.parseString(raw)
                                     .getAsJsonObject().get("key").getAsString();
                    System.out.println("🐛 Jira Bug created: " + key);
                    System.out.println("   🔗 " + baseUrl + "/browse/" + key);
                    return key;
                } else {
                    System.err.println("❌ createBug failed [" + response.getCode() + "]: " + raw);
                    return null;
                }
            });
        } catch (Exception e) {
            System.err.println("❌ JiraClient.createBug: " + e.getMessage());
            return null;
        }
    }

    // ── Add Comment ────────────────────────────────────────────────────────

    public void addComment(String issueKey, String text) {
        String endpoint = baseUrl + "/rest/api/3/issue/" + issueKey + "/comment";

        JsonObject textNode = new JsonObject();
        textNode.addProperty("type", "text");
        textNode.addProperty("text", text);

        JsonObject para = new JsonObject();
        para.addProperty("type", "paragraph");
        JsonArray pc = new JsonArray();
        pc.add(textNode);
        para.add("content", pc);

        JsonObject doc = new JsonObject();
        doc.addProperty("version", 1);
        doc.addProperty("type", "doc");
        JsonArray dc = new JsonArray();
        dc.add(para);
        doc.add("content", dc);

        JsonObject body = new JsonObject();
        body.add("body", doc);

        try (CloseableHttpClient http = HttpClients.createDefault()) {
            HttpPost post = new HttpPost(endpoint);
            post.setHeader("Authorization", authHeader);
            post.setHeader("Content-Type", "application/json");
            post.setEntity(new StringEntity(body.toString(), ContentType.APPLICATION_JSON));
            http.execute(post, response -> {
                System.out.println("💬 Comment added to " + issueKey
                    + " [HTTP " + response.getCode() + "]");
                return null;
            });
        } catch (Exception e) {
            System.err.println("❌ JiraClient.addComment: " + e.getMessage());
        }
    }

    // ── ADF builder ────────────────────────────────────────────────────────

    private JsonObject buildAdf(String description, String scenarioName) {
        JsonObject doc = new JsonObject();
        doc.addProperty("type", "doc");
        doc.addProperty("version", 1);
        JsonArray content = new JsonArray();

        JsonObject para = new JsonObject();
        para.addProperty("type", "paragraph");
        JsonArray pc = new JsonArray();
        JsonObject txt = new JsonObject();
        txt.addProperty("type", "text");
        txt.addProperty("text",
            "🤖 Auto-created by QA Automation Suite\n\n"
            + "Scenario : " + scenarioName + "\n"
            + "Project  : JSR | Execution: JSR-43\n\n"
            + description + "\n\n"
            + "Build    : Jenkins CI | Browser: Chrome (LambdaTest)\n"
            + "Runner   : Cucumber 7 + Selenium 4 + JUnit 5");
        pc.add(txt);
        para.add("content", pc);
        content.add(para);
        doc.add("content", content);
        return doc;
    }
}
