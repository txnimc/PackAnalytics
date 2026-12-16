package ol1v3.packanalytics;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import ol1v3.packanalytics.config.CCommon;
import ol1v3.packanalytics.platform.Platform;

/**
 * Sends session heartbeats ("start", then "ping" every few minutes, "stop" on shutdown) to the analytics endpoint.
 * Every request is self-contained and the server upserts the session, so a lost request costs nothing but accuracy.
 * Runs on one daemon thread and never blocks or crashes the game: failures are logged at debug level and dropped.
 */
public final class Telemetry {
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static volatile IntSupplier playerCount = () -> 0;
    private static volatile Supplier<String> mode = () -> "";

    private volatile boolean playedSingleplayer;
    private volatile boolean playedMultiplayer;

    private final URI uri;
    private final Map<String, Object> base;
    private final HttpClient http;
    private final ScheduledExecutorService scheduler;

    private Telemetry(URI uri, Map<String, Object> base) {
        this.uri = uri;
        this.base = base;
        this.http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Pack Analytics");
            t.setDaemon(true);
            return t;
        });
    }

    /** Set by the dedicated server mixin once the server is up. */
    public static void setPlayerCount(IntSupplier supplier) {
        playerCount = supplier;
    }

    /** Set on the client: "menu", "singleplayer" (also when opened to LAN) or "multiplayer" (joined a server). */
    public static void setMode(Supplier<String> supplier) {
        mode = supplier;
    }

    public static void start(Platform platform, CCommon config) {
        if (!config.enabled.get() || Boolean.getBoolean("packanalytics.disabled")) {
            PackAnalytics.LOG.info("Pack Analytics is disabled; no data is sent.");
            return;
        }
        String packId = config.packId.get().trim();
        if (packId.isEmpty()) {
            PackAnalytics.LOG.info("Pack Analytics has no Pack ID set; no data is sent.");
            return;
        }
        URI uri;
        try {
            String endpoint = config.endpoint.get().trim();
            uri = URI.create((endpoint.endsWith("/") ? endpoint : endpoint + "/") + "v1/heartbeat");
        } catch (IllegalArgumentException e) {
            PackAnalytics.LOG.warn("Pack Analytics endpoint is not a valid URL; no data is sent.");
            return;
        }

        String packVersion = config.packVersion.get().trim();
        if (packVersion.isEmpty()) packVersion = PackVersion.fromBcc(platform.configDir());

        Map<String, Object> base = new LinkedHashMap<>();
        base.put("pack", packId);
        base.put("packVersion", packVersion);
        base.put("installId", InstallId.get(platform.gameDir()));
        base.put("sessionId", UUID.randomUUID().toString());
        base.put("side", platform.isClient() ? "client" : "server");
        base.put("mcVersion", platform.modVersion("minecraft"));
        base.put("loader", platform.loader());
        base.put("modVersion", platform.modVersion(PackAnalytics.MOD_ID));
        base.put("os", osName());
        base.put("arch", System.getProperty("os.arch", ""));
        base.put("java", System.getProperty("java.version", ""));
        base.put("maxMemoryMb", (int) (Runtime.getRuntime().maxMemory() / (1024 * 1024)));
        base.put("cpuCores", Runtime.getRuntime().availableProcessors());

        PackAnalytics.LOG.info("This modpack sends anonymous usage statistics (player counts, versions, hardware summary) to its author. "
            + "To opt out, set \"Enabled = false\" in config/{}.", PackAnalytics.MOD_ID + "-common.toml");

        Telemetry telemetry = new Telemetry(uri, base);
        int interval = config.intervalMinutes.get();
        telemetry.scheduler.execute(() -> telemetry.send("start"));
        telemetry.scheduler.scheduleAtFixedRate(() -> telemetry.send("ping"), interval, interval, TimeUnit.MINUTES);
        if (platform.isClient()) telemetry.scheduler.scheduleAtFixedRate(telemetry::sampleMode, 30, 30, TimeUnit.SECONDS);
        Runtime.getRuntime().addShutdownHook(new Thread(telemetry::stop, "Pack Analytics shutdown"));
    }

    private void stop() {
        scheduler.shutdownNow();
        send("stop");
    }

    private String sampleMode() {
        String m;
        try {
            m = mode.get();
        } catch (RuntimeException e) {
            m = "";
        }
        if ("singleplayer".equals(m)) playedSingleplayer = true;
        if ("multiplayer".equals(m)) playedMultiplayer = true;
        return m;
    }

    private void send(String event) {
        try {
            Map<String, Object> body = new LinkedHashMap<>(base);
            body.put("event", event);
            if ("server".equals(base.get("side"))) {
                body.put("players", playerCount.getAsInt());
            } else {
                body.put("mode", sampleMode());
                body.put("playedSingleplayer", playedSingleplayer);
                body.put("playedMultiplayer", playedMultiplayer);
            }
            HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .header("User-Agent", "PackAnalytics/" + base.get("modVersion"))
                .POST(HttpRequest.BodyPublishers.ofString(toJson(body), StandardCharsets.UTF_8))
                .build();
            HttpResponse<Void> response = http.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() >= 300) {
                PackAnalytics.LOG.debug("Pack Analytics {} got HTTP {}", event, response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            PackAnalytics.LOG.debug("Pack Analytics {} failed: {}", event, e.toString());
        }
    }

    private static String osName() {
        String os = System.getProperty("os.name", "");
        String lower = os.toLowerCase(Locale.ROOT);
        if (lower.startsWith("windows")) return os; // "Windows 11", "Windows 10"
        if (lower.contains("mac")) return "macOS";
        if (lower.contains("linux")) return "Linux";
        return os;
    }

    static String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (sb.length() > 1) sb.append(',');
            sb.append('"').append(e.getKey()).append("\":");
            Object v = e.getValue();
            if (v instanceof Number || v instanceof Boolean) sb.append(v);
            else quote(sb, String.valueOf(v));
        }
        return sb.append('}').toString();
    }

    private static void quote(StringBuilder sb, String s) {
        sb.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        sb.append('"');
    }

    /** A random ID per computer user, kept outside the modpack folder so packs never ship one by accident. */
    static final class InstallId {
        private InstallId() {
        }

        static String get(Path gameDir) {
            Path home = Path.of(System.getProperty("user.home", "."), ".packanalytics", "install-id");
            String id = readOrCreate(home);
            if (id == null) id = readOrCreate(gameDir.resolve(".packanalytics-install-id"));
            return id != null ? id : UUID.randomUUID().toString();
        }

        private static String readOrCreate(Path file) {
            try {
                if (Files.isRegularFile(file)) {
                    String id = Files.readString(file, StandardCharsets.UTF_8).trim();
                    UUID.fromString(id);
                    return id;
                }
                String id = UUID.randomUUID().toString();
                Files.createDirectories(file.getParent());
                Files.writeString(file, id, StandardCharsets.UTF_8);
                return id;
            } catch (IOException | IllegalArgumentException e) {
                return null;
            }
        }
    }
}
