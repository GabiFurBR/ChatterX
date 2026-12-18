# ChatterX v1.0.0

The first release of ChatterX, a maintained fork of [HuskChat](https://github.com/WiIIiam278/HuskChat) 3.0.4 by William278, which was discontinued in October 2024.

## Moving from HuskChat
- Remove the HuskChat JAR and add ChatterX. The first time it starts, ChatterX imports HuskChat's config, channels, filters, messages and the channel each player was using. HuskChat's folder is not changed.
- Permissions are now `chatterx.*`, but `huskchat.*` permissions you already gave keep working.
- `/huskchat` is now `/chatterx`. Every other command is the same.
- ChatterX warns in the console when HuskChat is still installed.

## Fixed
- **Paper 26.x and Velocity 4.x:** chat formatting, `/chatterx about` and `/chatterx reload` failed with Adventure 5. ChatterX uses a MineDown build that supports it.
- **Folia:** every chat message threw an `UnsupportedOperationException`.
- **BungeeCord and Waterfall:** `/msg`, `/reply` and `/channel` said "You do not have permission" unless they were granted by hand, and permissions from LuckPerms were ignored.
- **Velocity:** reading chat packets no longer depends on a private copy of Velocity, and falls back to the chat event if a future Velocity changes its internals.
- Operators no longer join and quit silently unless they are given `chatterx.silent_join` or `chatterx.silent_quit`.
- The `black` spy color showed blue.

## Changed
- Update checks and links point to ChatterX on Modrinth and GitHub. Nothing is downloaded automatically.
- HuskChat's anonymous statistics (bStats) were removed: they belonged to the original author.
- Builds with Gradle 9 and current dependencies.

## Download
`ChatterX-1.0.0.jar` works on Spigot, Paper, Purpur, Folia, Velocity, BungeeCord and Waterfall.
