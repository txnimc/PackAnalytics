package ol1v3.packanalytics.config;

import toni.lib.config.ConfigBase;

public class CCommon extends ConfigBase {

    public final ConfigBool enabled = b(true, "Enabled",
        "Send anonymous player counts to the modpack author. Set to false to opt out; nothing is sent then.",
        "What is sent: a random install ID (hashed on the server), the pack ID and version, client or server,",
        "Minecraft / loader / mod version, OS, Java version, allocated RAM, CPU cores, whether you play singleplayer or",
        "multiplayer, and on servers the player count.",
        "No IP addresses, usernames, UUIDs, world data or chat are stored.");
    public final ConfigString packId = s("", "Pack ID",
        "Set by the modpack author. Nothing is sent while this is empty.");
    public final ConfigString packVersion = s("", "Pack Version",
        "Optional. Empty: read from Better Compatibility Checker's config (bcc-common.toml, bcc-common.json or bcc.json).");
    public final ConfigString endpoint = s("https://analytics.ol1v3.dev", "Endpoint",
        "Where to send the data.");
    public final ConfigInt intervalMinutes = i(10, 5, 20, "Interval Minutes",
        "Minutes between heartbeats while the game is running.");

    @Override
    public String getName() {
        return "common";
    }
}
