package utils;

import org.junit.jupiter.api.Test;
import com.google.gson.JsonParser;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.io.entity.EntityUtils;

/**
 * One-shot debug test: links the most recently created AUTO-BUG to TC010 (JSR-107).
 * Run with:  mvn test "-Dtest=utils.XrayDebugger"
 */
public class XrayDebugger {

    @Test
    public void testLinkBug() {
        String testKey = "JSR-107"; // TC010 in execution JSR-43

        System.out.println("=== XrayDebugger: linkBugToTestRun ===");
        System.out.println("Test key : " + testKey);
        System.out.println("Execution: JSR-43");

        String bugKey = findLatestAutoBug();
        if (bugKey == null) {
            System.err.println("No AUTO-BUG found. Aborting.");
            return;
        }
        System.out.println("Bug key  : " + bugKey);

        XrayClient xray = new XrayClient();
        xray.linkBugToTestRun(testKey, bugKey);

        System.out.println("=== Done ===");
    }

    private String findLatestAutoBug() {
        String jiraUrl = ConfigReader.jiraBaseUrl()
            + "/rest/api/3/search/jql?jql=project%3DJSR%20AND%20summary%20~%20%22AUTO-BUG%22%20ORDER%20BY%20created%20DESC&maxResults=1&fields=key,summary";
        String creds = ConfigReader.jiraEmail() + ":" + ConfigReader.jiraToken();
        String auth = "Basic " + java.util.Base64.getEncoder().encodeToString(creds.getBytes());

        try (var http = HttpClients.createDefault()) {
            HttpGet get = new HttpGet(jiraUrl);
            get.setHeader("Authorization", auth);
            get.setHeader("Accept", "application/json");
            return http.execute(get, response -> {
                String raw = EntityUtils.toString(response.getEntity());
                if (response.getCode() == 200) {
                    var issues = JsonParser.parseString(raw).getAsJsonObject().getAsJsonArray("issues");
                    if (issues.size() > 0) {
                        String key = issues.get(0).getAsJsonObject().get("key").getAsString();
                        String summary = issues.get(0).getAsJsonObject()
                            .getAsJsonObject("fields").get("summary").getAsString();
                        System.out.println("Found: " + key + " — " + summary);
                        return key;
                    } else {
                        System.err.println("No AUTO-BUG issues found in JSR.");
                    }
                } else {
                    System.err.println("Jira search failed [" + response.getCode() + "]: " + raw);
                }
                return null;
            });
        } catch (Exception e) {
            System.err.println("findLatestAutoBug error: " + e.getMessage());
            return null;
        }
    }
}
