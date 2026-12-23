This page contains the configuration structure for ChatterX.

## Configuration structure
📁 `plugins/ChatterX/` (`plugins/chatterx/` on Velocity)
- 📄 `config.yml`: General plugin configuration
- 📄 `channels.yml`: Chat [[Channels]] configuration
- 📄 `filters.yml`: Chat [[Filters and Replacers]] configuration
- 📄 `messages-xx-xx.yml`: Plugin locales, formatted in MineDown (see [[Translations]])
- 📄 `user_cache.yml`: The channel that each player is in, and who is in [[social and local spy]] mode. ChatterX writes this file: you do not need to edit it

## Changing the files
Use `/chatterx reload` after changing `config.yml`, `channels.yml`, `filters.yml` or the messages. Command names and aliases need a restart.

If there is a mistake in a file, ChatterX tells you the file, the line and the problem, and goes on with the settings that it had. If it happens when the server starts, ChatterX does not start until you correct it, and the chat is the one of the server.

Options that are missing in a file are added with their default values, so new versions never change what you chose. Comments of your own are not kept.

ChatterX saves `user_cache.yml` a few seconds after a change and when the server stops. If you want to edit it, stop the server first. If the file is broken, it is kept with another name (`user_cache_broken_<date>.yml`), and the console says so.

## Example files
<details>
<summary>config.yml</summary>

```yaml
# ChatterX - Config
# A maintained fork of HuskChat by William278
# Information: https://modrinth.com/plugin/chatterx
# Config Help: https://github.com/GabiFurBR/ChatterX/wiki/Config-Files
# Documentation: https://github.com/GabiFurBR/ChatterX/wiki

# Locale of the default language file to use. Docs: https://github.com/GabiFurBR/ChatterX/wiki/Translations
language: en-gb
# Whether to automatically check for plugin updates on startup
check_for_updates: true
# Whether to handle chat packets directly for better 1.19+ support (may cause rare compatibility issues)
use_packet_listening: true
# Placeholder settings
placeholder:
  # Use PlaceholderAPI. If you're on Bungee/Velocity, this requires PAPIProxyBridge installed
  use_papi: true
  # If using PAPIProxyBridge, how long to cache placeholders for (in milliseconds)
  cache_time: 3000
  # Expansions whose text only you write, such as prefixes. They can use MineDown, with clicks and hovers.
  # The other placeholders can only have colors, because players may choose their text, as in a nickname
  minedown_expansions:
  - luckperms
  - vault
# Message command settings
message_command:
  # Whether to enable the /msg command
  enabled: true
  # List of command aliases for /msg
  msg_aliases:
  - /msg
  - /m
  - /tell
  - /whisper
  - /w
  - /pm
  # List of command aliases for /reply
  reply_aliases:
  - /reply
  - /r
  # Whether to log private messages to the console
  log_to_console: true
  # Logging format for private messages
  log_format: '[MSG] [%sender% -> %receiver%]: '
  # Group private message settings
  group_messages:
    # Whether to enable group private messages (/msg Player1,Player2,...)
    enabled: true
    # Maximum amount of players in a group message
    max_size: 10
  # Formats for private messages (uses MineDown)
  format:
    inbound: '&e&l%name% &8→ &e&lYou&8: &f'
    outbound: '&e&lYou &8→ &e&l%name%&8: &f'
    group_inbound: '&e&l%name% &8→ &e&lYou[₍₊%group_amount_subscript%₎](gray show_text=&7%group_members%)&8:
      &f'
    group_outbound: '&e&lYou &8→ &e&l%name%[₍₊%group_amount_subscript%₎](gray show_text=&7%group_members%)&8:
      &f'
  # (Bungee/Velocity only) List of servers where private messages cannot be sent
  restricted_servers: []
# Social spy settings (see other users' private messages)
social_spy:
  enabled: true
  format: '&e[Spy] &7%name% &8→ &7%receiver_name%:%spy_color% '
  group_format: '&e[Spy] &7%name% &8→ &7%receiver_name% [₍₊%group_amount_subscript%₎](gray
    show_text=&7%group_members% suggest_command=/msg %group_members_comma_separated%
    ):%spy_color% '
  socialspy_aliases:
  - /socialspy
  - /ss
# (Bungee/Velocity only) Local spy settings (see local messages on other servers)
local_spy:
  enabled: true
  format: '&e[Spy] &7[%channel%] %name%&8:%spy_color% '
  localspy_aliases:
  - /localspy
  - /ls
  # List of channels to exclude from local spy
  excluded_local_channels: []
# Broadcast command settings
broadcast_command:
  enabled: true
  broadcast_aliases:
  - /broadcast
  - /alert
  format: '&6[Broadcast]&e '
  log_to_console: true
  log_format: '[BROADCAST]: '
# Join and quit message settings
join_and_quit_messages:
  # Use the "chatterx.join_message.[text]" permission to override this.
  # Use the "chatterx.silent_join" permission to silence for a user.
  join:
    enabled: true
    format: '&e%name% joined the network'
  # Use the "chatterx.quit_message.[text]" permission to override this.
  # Use the "chatterx.silent_quit" permission to silence for a user.
  quit:
    enabled: true
    format: '&e%name% left the network'
  # Note that on Velocity/Bungee, PASSTHROUGH modes won't cancel local join/quit messages
  broadcast_scope: GLOBAL
# Discord integration settings. Docs: https://github.com/GabiFurBR/ChatterX/wiki/discord-hook
discord:
  # Enable hooking into Discord via Webhooks and/or Spicord
  enabled: false
  # Discord message format style (INLINE or EMBEDDED)
  format_style: INLINE
  # Send messages in channels to a webhook by mapped URL
  channel_webhooks: {}
  # Whether to hook into Spicord for two-way chat
  spicord:
    # Requires Spicord installed and "chatterx" added to the "addons" in config.toml
    enabled: true
    # Format of Discord users in-game. Note this doesn't support other placeholders
    username_format: '@%discord_handle%'
    # Send in-game messages on these channels to a specified Discord channel (by numeric ID)
    receive_channel_map:
      global: '123456789012345678'
    # Send Discord messages on these channels (by numeric ID) to a specified in-game channel
    send_channel_map:
      '123456789012345678': global
# Custom names to display wherever you use the "%server%" placeholder instead of their default name
server_name_replacement:
  very-long-server-name: VLSN
```
</details>

<details>
<summary>channels.yml</summary>

```yaml
# ChatterX - Channels
# A maintained fork of HuskChat by William278
# Information: https://modrinth.com/plugin/chatterx
# Channels Help: https://github.com/GabiFurBR/ChatterX/wiki/Channels

# The default chat channel players are placed in (can be overridden by server_default_channels)
default_channel: global
# Map of server names to a channel players will be automatically moved into when they join that server
server_default_channels:
  example: global
# The format of log messages (applies to channels with logging enabled)
channel_log_format: '[CHAT] [%channel%] %sender%: '
# Aliases for the /channel command
channel_command_aliases:
- channel
- c
# Channel definitions
channels:
- id: local
  format: '%fullname%&r&f: '
  broadcast_scope: LOCAL
  log_to_console: true
  restricted_servers: []
  filtered: true
  permissions: {}
  shortcut_commands:
  - /local
  - /l
- id: global
  format: '&#00fb9a&[G]&r&f %fullname%&r&f: '
  broadcast_scope: GLOBAL
  log_to_console: true
  restricted_servers: []
  filtered: true
  permissions: {}
  shortcut_commands:
  - /global
  - /g
- id: staff
  format: '&e[Staff] %name%: &7'
  broadcast_scope: GLOBAL
  log_to_console: true
  restricted_servers: []
  filtered: false
  permissions:
    send: chatterx.channel.staff.send
    receive: chatterx.channel.staff.receive
  shortcut_commands:
  - /staff
  - /sc
- id: helpop
  format: '&#00fb9a&[HelpOp] %name%: &7'
  broadcast_scope: GLOBAL
  log_to_console: true
  restricted_servers: []
  filtered: false
  permissions:
    receive: chatterx.channel.helpop.receive
  shortcut_commands:
  - /helpop
  - /helpme
```
</details>

<details>
<summary>filters.yml</summary>

```yaml
# ChatterX - Filters
# A maintained fork of HuskChat by William278
# Information: https://modrinth.com/plugin/chatterx
# Filters Help: https://github.com/GabiFurBR/ChatterX/wiki/Filters-and-Replacers

# Filters stop messages. They act in the listed channels, when the channel has "filtered: true"
# ADVERTISING: players can send the allowed_addresses. example.net also allows play.example.net
# CAPS: messages with minimum_length or more can have max_caps_percentage of capitals (0.4 is 40%)
# SPAM: a player can send messages_per_period messages every period_seconds
# PROFANITY: it needs Python, see the link above
# REPEAT: the previous_messages_to_check cannot be sent again for period_seconds (0 for no time limit)
# ASCII: stops accents, emojis and every alphabet other than the English one
# REGEX: patterns have to match the whole message. ".*word.*" finds a word anywhere, and
# "(?i).*word.*" finds it in capitals too
filters:
  ADVERTISING:
    type: advertising
    enabled: true
    channels:
    - global
    - local
    private_messages: true
    broadcast_messages: false
    allowed_addresses: []
  CAPS:
    type: caps
    enabled: true
    channels:
    - global
    - local
    private_messages: true
    broadcast_messages: false
    max_caps_percentage: 0.4
    minimum_length: 20
  SPAM:
    type: spam
    enabled: true
    channels:
    - global
    - local
    private_messages: true
    broadcast_messages: false
    period_seconds: 4
    messages_per_period: 3
  PROFANITY:
    type: profanity
    enabled: false
    channels:
    - global
    - local
    private_messages: true
    broadcast_messages: false
    library_path: ''
    mode: AUTOMATIC
    tolerance: 0.78
  REPEAT:
    type: repeat
    enabled: true
    channels:
    - global
    - local
    private_messages: true
    broadcast_messages: false
    previous_messages_to_check: 5
    period_seconds: 30
  ASCII:
    type: filter
    enabled: false
    channels:
    - global
    - local
    private_messages: true
    broadcast_messages: false
  REGEX:
    type: regex
    enabled: false
    channels:
    - global
    - local
    private_messages: true
    broadcast_messages: false
    patterns: []
# Replacers change messages. EMOJI: a word on the left becomes the emoji on the right
# With "case_insensitive: true", :D and :d are the same
replacers:
  EMOJI:
    type: emoji
    enabled: true
    channels:
    - global
    - local
    private_messages: true
    broadcast_messages: false
    case_insensitive: false
    emoji:
      :(: ☹
      :): ☺
      :-(: ☹
      :-): ☺
      ':fire:': 🔥
      ':frown:': ☹
      ':heart:': ❤
      ':smile:': ☺
      ':star:': ⭐
      <3: ❤
```
</details>
