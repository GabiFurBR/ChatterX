Channels are what players talk in and can be switched between using the `/channel` command or the shortcut commands of each channel. By default, ChatterX has the following channels, perfect for a typical setup:

* `local` - Local-scoped channel with `/local`, `/l` shortcut commands, for sending messages to players on the same server.
* `global` (default channel) - Global-scoped channel with `/global`, `/g` shortcut commands, for sending messages across the network.
* `staff` - Global-scoped channel with `/staff`, `/sc` shortcut commands. Great for letting staff communicate easily. Players need the `chatterx.channel.staff.send` and `chatterx.channel.staff.receive` permissions to send and receive messages in this channel respectively.
* `helpop` - Global-scoped channel with `/helpop`, `/helpme` shortcut commands. Great for letting players easily contact staff. Players need the `chatterx.channel.helpop.receive` permission to receive messages in this channel.

### Channel config structure
To define custom channels, put them in [`channels.yml`](config-files). Below is the specification for how this should be laid out, using a typical `staff` channel as an example.

```yaml
# Channel definitions
channels:
  # ...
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
  # ...
```

Use `/chatterx reload` after changing a channel. New shortcut commands need a restart.

`filtered` turns every filter on or off in the channel. Each filter also has its own list of channels in `filters.yml`, so a new channel has to be in both places. See [[Filters and Replacers]].

If you remove a channel, the players who were in it go to the default channel the next time they talk. That message is not sent, so what was meant for a few people is not said to everyone.

### Channel scope
Channel scope defines the scope by which messages are broadcast and handled by ChatterX. The following options are
available:

#### Proxy scopes
These scopes are available when running ChatterX on a proxy server (Velocity or BungeeCord/Waterfall)

* `GLOBAL` - Message is broadcast globally to those with permissions via the proxy
* `LOCAL` - Message is broadcast via the proxy to players who have permission and are on the same server as the source
* `PASSTHROUGH` - Message is not handled by the proxy and is instead passed to the backend server
* `GLOBAL_PASSTHROUGH` - Message is broadcast globally to those with permissions via the proxy and is additionally passed to the backend server
* `LOCAL_PASSTHROUGH` - Message is broadcast via the proxy to players who have permission and are on the same server as
  the source and is additionally passed to the backend server

With original accounts, scopes that reach the backend server and scopes that do not should not be mixed: see [Original accounts on a network](setup#original-accounts-on-a-network).

#### Single-server scopes
These scopes are available when running ChatterX on a single-server Spigot server

* `GLOBAL` - Message is broadcast to everyone on the server
* `PASSTHROUGH` - Message is not handled by ChatterX; chat will be delegated to other/the vanilla chat handlers
* `GLOBAL_PASSTHROUGH` - Message is broadcast to everyone on the server and is additionally passed to other/the vanilla chat handlers (the event is not cancelled)

On a single server setup, the `LOCAL` and `LOCAL_PASSTHROUGH` scopes duplicate the `GLOBAL` and `GLOBAL_PASSTHROUGH` scopes.

Shortcut commands cannot send messages to the `PASSTHROUGH` scopes: players have to switch to the channel first.

### Default channels
Players start in the `default_channel` of `channels.yml`, and stay in the channel that they choose after that.

> **Note:** The rest of this page is only used on Bungee/Velocity servers.

You can define server-specific defaults in the `server_default_channels` section. When a player changes to a server with a default channel, the player will automatically switch to it.

```yaml
server_default_channels:
  uhc: minigames
  'bedwars-.*': minigames
```

### Restricted channels
If you'd like to prevent players from using certain channels in certain servers, you can define `restricted_servers` in each channel (see the channel definition above for an example). Players are unable to send or receive any messages in a channel if they are connected to a server where it is restricted.

Additionally, if a player changes server to one where their current channel is restricted, it will change to the `default_channel` unless it has an overriding server default channel as outlined above.

You can also restrict use of the `/msg` and `/r` commands in certain servers through the `restricted_servers` section under `message_command` (in [`config.yml`](config-files)).

### Server names
Wherever you write the name of a server, you can also write a [regular expression](https://regex101.com/) that matches the whole name: `bedwars-.*` is every server that starts with `bedwars-`. Upper and lower case are the same.
