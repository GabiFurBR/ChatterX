ChatterX is a fork of HuskChat 3.x, so it can take over a server or network that used HuskChat.

## Steps
1. Turn off your server or proxy.
2. Remove the HuskChat JAR from your `plugins` folder. If both are installed, every chat message is handled twice, and ChatterX warns about it in the console.
3. Add the ChatterX JAR.
4. Start your server or proxy.

The first time it starts, ChatterX copies `config.yml`, `channels.yml`, `filters.yml`, the `messages-*.yml` files and `user_cache.yml` (the channel each player was using, and who is spying) from the HuskChat folder. In the messages, the name HuskChat is replaced with ChatterX. HuskChat's own folder is never changed, so you can go back.

This only happens while ChatterX has no `config.yml` of its own.

## Accents and other alphabets
HuskChat stopped every message with an accent, an emoji or a letter of another alphabet, and the imported `filters.yml` still does. If your players need them, turn `ASCII` off in that file and use `/chatterx reload`. The console reminds you of it on every start.

## Permissions
ChatterX permissions start with `chatterx.` instead of `huskchat.`, for example `chatterx.command.broadcast`.

Permissions you already gave with the HuskChat name keep working: when a `chatterx.` permission is not set for a player, ChatterX checks the same permission with the `huskchat.` name. Setting the `chatterx.` permission always wins.

Channel permissions are written in `channels.yml`, so the imported ones stay exactly as they were.

## Commands
`/huskchat` is now `/chatterx`. All other commands (`/msg`, `/reply`, `/channel`, `/broadcast`, `/socialspy`, `/localspy`, `/optoutmsg` and your shortcut commands) are the same.

## For developers
The API moved from the `net.william278.huskchat` package to `com.chatterx`, and `HuskChatAPI` is now `ChatterXAPI`. Plugins built against the HuskChat API need to be updated.

## Discord
If you use Spicord, replace `huskchat` with `chatterx` in the `addons` list of Spicord's `config.toml`.
