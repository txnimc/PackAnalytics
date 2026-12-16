package ol1v3.packanalytics;


/** Client-only setup, called by each loader's client entry after {@link PackAnalytics#init}. Never runs on a dedicated server. */
public final class PackAnalyticsClient {
    private PackAnalyticsClient() {
    }

    public static void init() {
        PackAnalytics.LOG.info("{} client ready", PackAnalytics.NAME);
    }
}
