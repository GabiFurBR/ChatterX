The channel `format` defines how messages sent on that channel will be formatted. The content of the message sent by the player itself is always appended after the formatting, in the last color of the format. The format of private messages, group private messages and broadcasts can also be customized.

## MineDown
You can make use of [MineDown formatting](https://github.com/Phoenix616/MineDown) to use modern (1.16+) hexadecimal colors and easily
make use of advanced text effects such as gradients, hover texts and clicks. You can embed this formatting within the prefix and suffix contents of LuckPerms groups as well.

To show a symbol that MineDown uses, such as `_` or `[`, put a `\` before it.

## Placeholders
Within channel formats you can make use of the following placeholders, which will be replaced with the formatted text.

### Regular placeholders
* `%name%` - Username
* `%full_name%` - Role prefix, player username & role suffix
* `%prefix%` - Role prefix
* `%suffix%` - Role suffix
* `%role%` - User's (primary) group name
* `%role_display_name%` - User's (primary) group display name
* `%ping%` - User's ping
* `%uuid%` - User's UUID
* `%server%` - Server the user is on (on single-server setups, this is always `server`). You can give servers another name in `server_name_replacement`, in [`config.yml`](config-files)
* `%local_players_online%` - Number of players on the server the user is on

### Time placeholders
These display the current system time.
* `%timestamp%` - yyyy/MM/dd HH:mm:ss
* `%current_time%` - HH:mm:ss
* `%current_time_short%` - HH:mm
* `%current_date%` - yyyy/MM/dd
* `%current_date_uk%` - dd/MM/yyyy
* `%current_date_day%` - dd
* `%current_date_month%` - MM
* `%current_date_year%` - yyyy

### PlaceholderAPI support
You can use PlaceholderAPI placeholders in channel and message formats. On a single server, install [PlaceholderAPI](https://modrinth.com/plugin/placeholderapi). On a proxy, install [PAPIProxyBridge](https://modrinth.com/plugin/papiproxybridge) on both your proxy (Bungee or Velocity) and backend (Paper or Fabric) servers.

A placeholder that fails or takes more than 3 seconds is left empty, and the console says which one it was. The message is always sent.

#### Colors, clicks and hovers
The text of a placeholder can come from a player, as in a nickname. So that nobody can hide a command behind their name, ChatterX uses the colors of placeholders and shows the rest as plain text.

Expansions whose text only you write can use all of MineDown. They are in `minedown_expansions`, in the `placeholder` section of [`config.yml`](config-files). By default, those are `luckperms` and `vault`, for prefixes. If you let players write their own prefixes, take them out of the list.

### Private message placeholders
In private messages, the placeholders are applied to the sender of the message for inbound messages, and the receiver for outbound messages. You can also say who a placeholder is about, by putting `sender_` or `receiver_` before its name: `%sender_name%`, `%receiver_server%`.

There are additional placeholders for group private messages:
* `%group_amount%` (number of other members in the group private message)
* `%group_amount_subscript%` (number of other members in the group private message, in subscript font)
* `%group_members_comma_separated%` (comma separated list of members in the group private message)
* `%group_members%` (newline separated list of members in the group private message)

The social spy format has the same placeholders. There, the ones without `sender_` or `receiver_` are about the sender. The spy formats also have `%spy_color%`, and the local spy format has `%channel%`.
