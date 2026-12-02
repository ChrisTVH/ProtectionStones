![ProtectionStones](/logo.png?raw=true)

[![Maven Central](https://img.shields.io/maven-central/v/dev.espi/protectionstones.svg?label=Maven%20Central)](https://search.maven.org/search?q=g:%22dev.espi%22%20AND%20a:%22protectionstones%22)
![Open issues](https://img.shields.io/github/issues-raw/espidev/ProtectionStones)
![Closed issues](https://img.shields.io/github/issues-closed-raw/espidev/ProtectionStones)
[![Build](https://img.shields.io/badge/dynamic/json?url=https://builder.rgmc.us/%2Fstatus.php%3Frepo%3Dprotectionstones-dev&query=%24.state&label=build&color=blue)](https://builder.rgmc.us/)

[Spigot](https://www.spigotmc.org/resources/protectionstones-updated-for-1-13-1-16-wg7.61797/) | [Permissions](https://espidev.gitbook.io/protectionstones/permissions) | [Commands](https://espidev.gitbook.io/protectionstones/commands) | [Configuration](https://espidev.gitbook.io/protectionstones/configuration) | [Placeholders](https://espidev.gitbook.io/protectionstones/placeholders) | [Translations](https://espidev.gitbook.io/protectionstones/translations) | [API Information](https://espidev.gitbook.io/protectionstones/api) | [Javadocs](https://jdps.espi.dev/) | [Dev Builds](https://ci.espi.dev/job/ProtectionStones/) | [Nareon's Builds](https://builder.rgmc.us/)

Get support for the plugin on the M.O.S.S. Discord! https://discord.gg/cqM96tcJRx

ProtectionStones is a grief prevention and land claiming plugin.

This plugin uses a specified type of minecraft block/blocks as a protection block. When a player placed a block of that type, they are able to protect a region around them. The size of the protected region is configurable in the plugins config file. You can also set which flags players can change and also the default flags to be set when a new region is created.

The [Spigot page](https://www.spigotmc.org/resources/protectionstones-updated-for-1-13-1-16-wg7.61797/) describes historical releases; use the requirements below for this Paper release.

Check the [wiki](https://github.com/espidev/ProtectionStones/wiki) for plugin reference information.

### Runtime requirements

This release targets Paper 26.2+ and Java 25. The requested runtime plugin versions are WorldGuard 7.0.19 and WorldEdit 7.4.6 (both required), and PlaceholderAPI 2.12.3 and LuckPerms 5.5.71 (optional). Vault is also optional for economy integration. LuckPerms 5.5.71 is the server plugin version; the build uses LuckPerms API 5.5. The Maven build uses Paper API `26.2.build.135-stable`.

These are the targeted versions, not a claim of verified live-server compatibility. The external wiki may describe older releases and legacy configuration.

### Configuration and upgrades

ProtectionStones messages, item names and lore, and its event messages use [MiniMessage](https://docs.advntr.dev/minimessage/format.html), for example `<red>Warning</red>`. Ampersands are literal in these fields: `&cWarning` is not a color code. Convert older message and item formatting manually; do not assume old `&` codes will be converted.

WorldGuard flags remain in WorldGuard's own format, not MiniMessage. In particular, the existing greeting/farewell action-bar flags retain legacy `&` color handling; do not convert flag values simply because ProtectionStones messages use MiniMessage.

Fresh configurations contain `protectionstones_schema = "paper-26.2-1"`. Existing non-empty data directories without the current marker are rejected at startup; no historical migration runs automatically. Follow the [manual upgrade guide](docs/manual-upgrade.md) before moving existing data. Do not change the marker just to bypass the check.

### Developer API

`PSL.render` and `PSL.renderComponents` return Adventure components. The compatibility methods `PSL.msg()` and `PSL.format(...)` return legacy section-code `String` values and cannot represent interactive events. `PSL.msg(sender, String)` treats its input as trusted legacy text, not MiniMessage; do not pass untrusted text to it. Prefer component rendering for new integrations.

### Building
Install a Java 25 JDK and Maven. From the repository root:

```
mvn verify
```

This builds the plugin and runs unit tests and packaged-artifact integration tests. The Maven CI workflow also runs `mvn -B verify` on Java 25. These checks do not replace a live Paper server integration test. The build also produces source and Javadoc jars.

### Usage Statistics
<img src="https://bstats.org/signatures/bukkit/protectionstones.svg">

View full usage statistics [here](https://bstats.org/plugin/bukkit/ProtectionStones/4071).

This plugin is licensed under the **GPLv3**, as is required by Bukkit plugins.
