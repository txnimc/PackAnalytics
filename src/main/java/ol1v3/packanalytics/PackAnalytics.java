package ol1v3.packanalytics;

import ol1v3.packanalytics.config.AllConfigs;
import ol1v3.packanalytics.platform.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entry point. Every loader's entry class (platform/<loader>) calls {@link #init} first, on the client and on
 * a dedicated server. Keep loader-specific code out of here: ask {@link Platform#get()} for what differs.
 */
public final class PackAnalytics {
    public static final String MOD_ID = "packanalytics";
    public static final String NAME = "Pack Analytics";
    public static final Logger LOG = LoggerFactory.getLogger(NAME);

    private PackAnalytics() {
    }

    public static void init(Platform platform) {
        Platform.set(platform);
        LOG.info("{} loaded on {}", NAME, platform.loader());
        AllConfigs.register();
        try {
            Telemetry.start(platform, AllConfigs.common());
        } catch (Throwable t) {
            LOG.warn("Pack Analytics failed to start; the game is not affected.", t);
        }
    }
}
