# Pack Analytics

Anonymous player-count analytics for modpack authors.

## What it sends

Only when a modpack author sets a Pack ID, and only while `Enabled = true` in `config/packanalytics-common.toml`
(players can opt out there, or with `-Dpackanalytics.disabled=true`). A heartbeat goes out when the game starts, every
10 minutes, and when it closes:

- a random install ID (hashed again on the server) and a random session ID
- the pack ID and version (from Better Compatibility Checker's config, or the Pack Version setting)
- client or dedicated server, Minecraft / loader / mod version
- OS name and architecture, Java version, allocated RAM, CPU core count
- whether the player is in singleplayer or on a server (not which server)
- on dedicated servers, the number of players online

No IP addresses, usernames, UUIDs, world data or chat are stored. Nothing is shown in game; one line in the log says
the pack sends statistics and how to turn it off.

Built from one source tree for Fabric, NeoForge and Forge across Minecraft versions with
[Stonecutter](https://stonecutter.kikugie.dev/). See
`dev/playtest/README.md` for the automated playtests.

| Minecraft | Loaders |
|---|---|
| 26.4.1 | Fabric, NeoForge |
| 26.1.2 | Fabric, NeoForge |
| 1.21.1 | Fabric, NeoForge |
| 1.20.1 | Fabric, Forge |

## Building

Needs JDK 25 for Gradle (other JDKs are downloaded as needed).

```
./gradlew dist          # all jars into dist/
./gradlew :26.4.1-fabric:runClient
```
