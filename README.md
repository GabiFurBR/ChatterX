# ChatterX

**ChatterX** is a simple and customizable chat system for Minecraft: Java Edition networks and servers. Install it on a Velocity or BungeeCord/Waterfall proxy for chat across servers, or on a single Spigot, Paper, Purpur or Folia server.

ChatterX is a maintained fork of [HuskChat](https://github.com/WiIIiam278/HuskChat) by [William278](https://william278.net), which was discontinued in October 2024. All credit for the original plugin goes to William278 and the HuskChat contributors.

## Features
- **Channels:** send and receive permissions per channel, local or network-wide scope, shortcut commands such as `/sc`, and channels limited to some servers.
- **Private messages:** `/msg`, `/reply`, group messages to several players, and social spy for staff.
- **Filters and replacers:** spam, repeated messages, caps, advertising, non-ASCII characters, emoji replacement and an optional machine-learning profanity filter.
- **Formatting:** RGB colors and gradients with [MineDown](https://github.com/Phoenix616/MineDown), LuckPerms prefixes and PlaceholderAPI (through PAPIProxyBridge on proxies).
- **Join and quit messages**, broadcasts and a Discord bridge through webhooks or Spicord.

## What ChatterX changes from HuskChat 3.0.4
- Works on current versions: Paper 26.x and Velocity 4.x, which ship Adventure 5, broke HuskChat's formatting.
- Folia no longer throws an error on every chat message.
- Accents and every alphabet work from the first start, and short messages in capitals are not stopped.
- Muted players cannot talk with shortcut commands, and a nickname cannot hide a command in a click.
- Links are stopped anywhere in a message, and you choose which addresses are allowed.
- Emojis, `/chatterx reload` for the filters, join messages by permission and incomplete names in `/msg` work.
- Messages keep their order, and none disappears when a placeholder fails.
- On BungeeCord and Waterfall, `/msg`, `/reply` and `/channel` work for everyone again without granting permissions by hand.
- Operators are no longer silent when they join or quit unless they are given the silent permission.
- Moving from HuskChat is automatic: its settings, channels, filters, messages and each player's channel are imported the first time ChatterX starts, and `huskchat.` permissions keep working.
- Builds again: dependencies that disappeared from their repositories were replaced.

See the changelogs of [1.0.1](docs/releases/CHANGELOG_1.0.1.md) and [1.0.0](docs/releases/CHANGELOG_1.0.0.md) for the full list.

## Tested on
ChatterX 1.0.1 was tested on real servers, with up to 20 test players talking at once: Paper 1.21.11 and 26.2, Purpur 1.21.3, 1.21.8, 1.21.11 and 26.3, Spigot, CraftBukkit and Folia 1.21.11, Velocity 4.1.0, BungeeCord and Waterfall (26.1 builds), the proxies each with two servers behind them.

The automatic tests also run with the text library of Minecraft 1.17.1, the oldest supported version.

## Installation
1. Download the [latest version](https://github.com/GabiFurBR/ChatterX/releases/latest). The same file works on every platform.
2. Put it in the `plugins` folder of your proxy, or of your server if you have just one. Not both.
3. Start it once to create the config files. Edit them as needed, and use `/chatterx reload`.

Moving from HuskChat? Remove the HuskChat JAR first. See [Moving from HuskChat](docs/Moving-from-HuskChat.md).

## Documentation
The [docs](docs/Home.md) cover setup, config files, commands, channels, formatting, filters, spy, join and quit messages and the Discord hook.

## Building
Requires a JDK 21 or newer, because the tests also run with the libraries of Minecraft 26 (the plugin itself targets Java 17):

```
./gradlew build
```

The plugin is written to `target/ChatterX-<version>.jar`. The profanity filter tests need Python with `jep` and `alt-profanity-check`; without them they are skipped.

## License
ChatterX is licensed under the Apache License 2.0, like HuskChat. See [LICENSE](LICENSE) and [NOTICE](NOTICE). Every source file keeps its original copyright notice together with a notice that it was modified.
