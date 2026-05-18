package utils;

import java.io.InputStream;
import java.util.Properties;

/**
 * Singleton config reader.
 * Loads config.properties from the classpath once, then serves values everywhere.
 * Priority: System property → config.properties → empty string
 */
public class ConfigReader {

    private static final Properties props = new Properties();

    static {
        try (InputStream is = ConfigReader.class.getClassLoader()
                .getResourceAsStream("config.properties")) {
            if (is != null) {
                props.load(is);
                System.out.println("✅ config.properties loaded successfully.");
            } else {
                System.err.println("⚠️  config.properties not found on classpath — using system properties only.");
            }
        } catch (Exception e) {
            System.err.println("❌ Failed to load config.properties: " + e.getMessage());
        }
    }

    /**
     * Returns value for the given key.
     * Checks System property first (set by Maven -D or Jenkins env), then config.properties.
     */
    public static String get(String key) {
        String sysVal = System.getProperty(key);
        if (sysVal != null && !sysVal.isEmpty()) return sysVal;
        return props.getProperty(key, "");
    }

    // ── Convenience getters ────────────────────────────────────────────────

    public static String jiraBaseUrl()       { return get("JIRA_BASE_URL"); }
    public static String jiraEmail()         { return get("JIRA_EMAIL"); }
    public static String jiraToken()         { return get("JIRA_TOKEN"); }
    public static String jiraProjectKey()    { return get("JIRA_PROJECT_KEY"); }

    public static String xrayBaseUrl()       { return get("XRAY_BASE_URL"); }
    public static String xrayClientId()      { return get("XRAY_CLIENT_ID"); }
    public static String xrayClientSecret()  { return get("XRAY_CLIENT_SECRET"); }
    public static String xrayExecutionKey()  { return get("XRAY_EXECUTION_KEY"); }

    public static String ltUsername()        { return get("LT_USERNAME"); }
    public static String ltAccessKey()       { return get("LT_ACCESS_KEY"); }
    public static String ltGridUrl()         { return get("LT_GRID_URL"); }
}
