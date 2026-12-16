package ol1v3.packanalytics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the modpack version from Better Compatibility Checker's config, without depending on BCC's classes (its API
 * moved between versions). Formats: bcc-common.toml (Forge/NeoForge 1.x), bcc-common.json with {"value": ...}
 * entries (26.x), bcc.json (Fabric 1.x).
 */
public final class PackVersion {
    private static final Pattern TOML = Pattern.compile("(?m)^\\s*modpackVersion\\s*=\\s*\"([^\"]*)\"");
    private static final Pattern JSON = Pattern.compile("\"modpackVersion\"\\s*:\\s*(?:\\{[^}]*?\"value\"\\s*:\\s*)?\"([^\"]*)\"");

    private PackVersion() {
    }

    /** The version, or "" when no BCC config is found or it still holds a placeholder. */
    public static String fromBcc(Path configDir) {
        String v = parse(read(configDir.resolve("bcc-common.toml")), TOML);
        if (v.isEmpty()) v = parse(read(configDir.resolve("bcc-common.json")), JSON);
        if (v.isEmpty()) v = parse(read(configDir.resolve("bcc.json")), JSON);
        return v.equals("CHANGE_ME") ? "" : v;
    }

    static String parseToml(String text) {
        return parse(text, TOML);
    }

    static String parseJson(String text) {
        return parse(text, JSON);
    }

    private static String parse(String text, Pattern pattern) {
        Matcher m = pattern.matcher(text);
        return m.find() ? m.group(1).trim() : "";
    }

    private static String read(Path file) {
        try {
            return Files.isRegularFile(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
        } catch (IOException | RuntimeException e) {
            return "";
        }
    }
}
