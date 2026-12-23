This will walk you through installing ChatterX on your Velocity or BungeeCord/Waterfall-based proxy server, or on a single Spigot or Paper server.

## Requirements
* Java 17+
* A Spigot or Paper server, 1.17.1 or newer (for single-server setups), OR a proxy: Velocity 3.3.0 or newer (recommended), BungeeCord or Waterfall

The same JAR works on every platform. Install it either on your proxy or on a single server, not on both.

Moving from HuskChat? See [[Moving from HuskChat]]: your settings are imported automatically.

> **Warning:** The Spigot plugin "NoChatReports" will not work with ChatterX. Use FreedomChat instead if you wish to eliminate chat report warnings.

## Single-server Setup Instructions
1. Turn off your Spigot server
2. Download the [latest version of ChatterX](https://github.com/GabiFurBR/ChatterX/releases/latest).
3. Add the jar file to your Spigot server's `~/plugins` folder
4. Start your Spigot server. ChatterX creates its [[config files]].
5. Modify them as needed, then use `/chatterx reload`.

## Multi-server Setup Instructions
### Velocity Installation
1. Turn off your Velocity proxy
2. Download the [latest version of ChatterX](https://github.com/GabiFurBR/ChatterX/releases/latest). 
3. Add the jar file to your Velocity proxy server's `~/plugins` folder. 
4. Start your Velocity proxy. ChatterX creates its [[config files]].
5. Modify them as needed, then use `/chatterx reload` in the console of the proxy.

### BungeeCord/Waterfall Installation
> **Warning:** Waterfall is deprecated, and Velocity is recommended for new networks. If your players have original accounts, read [Original accounts on a network](#original-accounts-on-a-network).

1. Turn off your BungeeCord/Waterfall proxy
2. Download the [latest version of ChatterX](https://github.com/GabiFurBR/ChatterX/releases/latest). 
3. Add the jar file to your BungeeCord/Waterfall proxy server's `~/plugins` folder
4. Start your BungeeCord/Waterfall proxy. ChatterX creates its [[config files]].
5. Modify them as needed, then use `/chatterx reload` in the console of the proxy.

New command names and aliases need a restart.

## Original accounts on a network
The game signs and numbers what original accounts write (Minecraft 1.19.1 or newer). On a network, ChatterX sends the messages of its channels from the proxy, so your servers never see them and lose count.

After writing in one of those channels, a player cannot write in a `PASSTHROUGH` [channel](channels#channel-scope) or use commands of the game such as `/me`. The game answers "Chat had an invalid signature. Please try reconnecting", and on BungeeCord and Waterfall the player can be disconnected. The channels and commands of ChatterX keep working.

If your players need both, there are two ways:
* Keep players in the `PASSTHROUGH` channel, and let them write to the network with shortcut commands, such as `/g hello` (Minecraft 1.20.5 or newer).
* Use `GLOBAL_PASSTHROUGH` instead of `GLOBAL`, and `LOCAL_PASSTHROUGH` instead of `LOCAL`, and hide the chat of your servers as explained in [[Backend Chat Entry]]. A message stopped by a filter or by a mute still makes the server lose count.

Single servers do not have this problem.

## Who can do what
On a single server, operators have every permission. Proxies have no operators: give yourself the permissions of [`/chatterx`, `/broadcast`, `/socialspy` and `/localspy`](commands) with a permissions plugin on the proxy, such as LuckPerms.

## Other chat plugins
* **Plugins that mute players** work with ChatterX, also in the shortcut commands of channels. For `/msg` and `/r`, see [Muted players](commands#muted-players).
* **Plugins that format the chat**, such as EssentialsXChat, do not change how the channels of ChatterX look: ChatterX writes those messages itself.
* **Plugins on your backend servers that ask for something in the chat** need a channel of their own when ChatterX is on the proxy. See [[Backend Chat Entry]].

## Next Steps
* [[Channels]]
* [[Formatting]]
* [[Commands]]
