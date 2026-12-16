package ol1v3.packanalytics;

import net.minecraft.client.Minecraft;

/** Client-only setup, called by each loader's client entry after {@link PackAnalytics#init}. The mod has no in-game UI. */
public final class PackAnalyticsClient {
    private PackAnalyticsClient() {
    }

    public static void init() {
        // Read from the telemetry thread every 30 s: a plain field read, nothing is changed on the game.
        Telemetry.setMode(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.level == null) return "menu";
            return mc.hasSingleplayerServer() ? "singleplayer" : "multiplayer";
        });
    }
}
