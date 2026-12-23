> **Note:** The information of this page does not apply to those running ChatterX on a single-server Spigot setup.

This page provides information on using ChatterX on the proxy with backend plugins or mods that rely on using chat for data entry.

## Background
Plugins that rely on users entering things in chat to set names are not using the chat API in the way it was intended. Data entry should be done through commands, not through chat. Especially with the arrival of Minecraft 1.19.1, plugins should move away from relying on this (even if it is convenient). 

Anvil menus, command entry, sign menus, and other methods of data entry should be used. Some plugins, like *QuickShopReremake* provide command alternatives (`/i <amount>`) for data entry for this reason exactly.

## Things to know
* ChatterX is a proxy plugin. It sits on your proxy (Bungeecord, Waterfall, Velocity, etc) - *not* your "backend" (Spigot, Fabric, etc.) server. This means that when someone types something into chat, ChatterX processes it on behalf of the server the player is connected to; ChatterX on your proxy won't let that message be passed on to the backend server. This means that plugins that rely on chat input won't work.
* However, there is a workaround. ChatterX lets you set the "broadcast scope" of a channel, which affects who sees the chat message sent by players. ChatterX provides three special scopes, ideal for handling situations such as this: `PASSTHROUGH`, `LOCAL_PASSTHROUGH` and `GLOBAL_PASSTHROUGH`.
  1. Create a channel with a `PASSTHROUGH` scope.
  2. Define a convenient shortcut command for this channel (`/i`, for instance). In this scope, it only switches to the channel: `/i 64` does not send `64`
  3. Install [CancelChat](https://github.com/WiIIiam278/CancelChat/releases) (Spigot) or [CancelChat Fabric](https://modrinth.com/mod/cancelchat-fabric) - (it's super light weight, don't worry) on your backend. If you don't do this, then chat messages will be broadcast to players as your backend will process and dispatch the message as it normally would. 
  4. Save your config and restart the proxy. When prompted to enter data, switch to the channel using `/i` and enter the data. Players can then change their channel back as they normally would.
  5. See also: [Channel Specification](https://github.com/GabiFurBR/ChatterX/wiki/Channels)
* With original accounts, a player who wrote in a `GLOBAL` or `LOCAL` channel cannot write in the `PASSTHROUGH` channel until they reconnect. [Original accounts on a network](setup#original-accounts-on-a-network) explains why and what to do.