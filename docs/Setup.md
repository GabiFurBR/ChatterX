This will walk you through installing ChatterX on your Velocity or BungeeCord/Waterfall-based proxy server.

## Requirements
* Java 17+
* A Spigot (1.17.1+) Minecraft server (for single-server setups) OR a Velocity (recommended) or BungeeCord/Waterfall-based proxy server

The same JAR works on every platform. Install it either on your proxy or on a single server, not on both.

Moving from HuskChat? See [[Moving from HuskChat]]: your settings are imported automatically.

> **Warning:** The Spigot plugin "NoChatReports" will not work with ChatterX. Use FreedomChat instead if you wish to eliminate chat report warnings.

## Single-server Setup Instructions
1. Turn off your Spigot server
2. Download the [latest version of ChatterX](https://github.com/GabiFurBR/ChatterX/releases/latest).
3. Add the jar file to your Spigot server's `~/plugins` folder
4. Start your Spigot server. Let ChatterX generate its [[config files]], then stop the server again.
5. Modify your ChatterX [[config files]] as needed, then start your Spigot server again.

## Multi-server Setup Instructions
### Velocity Installation
1. Turn off your Velocity proxy
2. Download the [latest version of ChatterX](https://github.com/GabiFurBR/ChatterX/releases/latest). 
3. Add the jar file to your Velocity proxy server's `~/plugins` folder. 
4. Start your Velocity proxy. Let ChatterX generate its [[config files]], then stop the proxy again.
5. Modify your ChatterX config files as needed, then start your Velocity proxy again.

### BungeeCord/Waterfall Installation
> **Warning:** Waterfall is deprecated. Velocity is recommended as the next-generation proxy server software. You may experience issues when using ChatterX with Modern (post-1.19) Minecraft clients on your network.

1. Turn off your BungeeCord/Waterfall proxy
2. Download the [latest version of ChatterX](https://github.com/GabiFurBR/ChatterX/releases/latest). 
3. Add the jar file to your BungeeCord/Waterfall proxy server's `~/plugins` folder
4. Start your BungeeCord/Waterfall proxy. Let ChatterX generate its config files, then stop the proxy again.
5. Modify your ChatterX [[config files]] as needed, then start your BungeeCord/Waterfall proxy again.

## Next Steps
* [[Channels]]
* [[Formatting]]
* [[Commands]]
