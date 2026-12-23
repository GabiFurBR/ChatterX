ChatterX can show the chat on Discord in two ways. Choose one of them:

* **Webhooks** send the messages of the game to Discord. There is nothing else to install.
* **[Spicord](#spicord)** also brings the messages of Discord to the game. It is another plugin, and it needs a Discord bot.

Both are in the `discord` section of [`config.yml`](config-files), and both need `enabled: true` at the top of it. Use `/chatterx reload` after changing them.

`format_style` is how messages look on Discord. With `INLINE`, they look like messages of the player. With `EMBEDDED`, they are in a colored box.

## Webhooks
You can create a webhook by going to the settings of the Discord channel, then Integrations, then Webhooks. Copy its URL and put it in `channel_webhooks`, next to the ID of the channel in the game:

```yaml
discord:
  enabled: true
  format_style: INLINE
  channel_webhooks:
    global: https://discord.com/api/webhooks/123456789012345678/abcdef
    staff: https://discord.com/api/webhooks/876543210987654321/ghijkl
```

Keep the URL secret: anyone who has it can write in that Discord channel. ChatterX never shows it in the console.

If Spicord is installed, set `spicord.enabled` to `false`. Otherwise, ChatterX uses it and not the webhooks.

### Good to know
* If Discord cannot be reached or refuses a message, the chat of the game goes on, and the console says why once.
* Discord limits how fast a webhook can write. ChatterX waits when Discord asks it to. When more than 100 messages of a channel are waiting, the oldest ones are not sent.
* If you delete a webhook, ChatterX stops using it until the next `/chatterx reload`.
* Discord does not accept some words in the name of a webhook, so with `INLINE` a player called `DiscordFan` is shown as `D*scordFan`.

## Spicord
Spicord is a plugin that allows for two-way communication between Discord and Minecraft. You can find more information about Spicord [here](https://www.spigotmc.org/resources/spicord.64918/). Spicord can be installed on BungeeCord, Velocity, or Paper.

> **Why not support DiscordSRV?** DiscordSRV does not support Velocity/Bungee, and Spicord does :-)

### Installing Spicord
1. Download the Spicord plugin and place it in the plugins folder of your server alongside ChatterX.
2. Start the server.
3. Open the config.toml file located in the `plugins/Spicord` directory using a text editor.
   * Insert your bot token in the designated field (see below how to get a token)
   * Change the value of the enabled option to true
   * Add `chatterx` to the `addons` section of your bot
4. Restart your server.

Your Spicord `config.toml` file should contain a bot like this:
```toml
  name = "Server Chat"
  enabled = true
  token = "[YOUR TOKEN]"
  command_support = true
  command_prefix = "-"
  addons = [
    "spicord::info",
    "spicord::plugins",
    "spicord::players",
    "chatterx"
  ]
```

### Creating a bot
Here's how to create a bot and add it to your Discord server (Taken from [Spicord's documentation](https://github.com/Spicord/Spicord/blob/v5/tutorial/CREATE-A-BOT.md)):

1. Log-in into the [Discord Developer Portal](https://discord.com/developers/applications)
2. Click **New Application** and choose a name for your bot
3. You will see the information of your application and you will need to copy the numbers below **Client ID**, you will need it to invite your bot to your server
4. Switch to the **Bot** tab located at the left of the page, and then click **Add Bot > Yes, do it!**
5. You will see your bot information and there you can change its profile picture and name
6. Click the **Copy** button below the **Token** section, you will need to put it in the Spicord configuration
7. To invite your bot, go to `https://discord.com/oauth2/authorize?scope=bot&permissions=8&client_id=YOUR_ID` but before replace `YOUR_ID` with the ID you copied in the 3rd step, this will generate the invite url for your bot and redirect you to it, the generated url will make your bot have Administrator permission

Note that you are required to enable the following gateway intents for your bot on the developer panel, otherwise it won't boot up:
![Gateway intents](https://raw.githubusercontent.com/GabiFurBR/ChatterX/main/images/spicord-bot-intents.png)

### Configuring ChatterX
Once you have created your bot and invited it to your server, you can configure ChatterX to use it. In the `discord:` section of the config, set `enabled` to `true` and `spicord.enabled` to `true`.

To get the ID of a Discord channel, ensure Developer Mode is enabled in your Discord settings, then right click a channel and select "Copy ID". Then map the channels in both directions:

```yaml
discord:
  enabled: true
  spicord:
    enabled: true
    username_format: '@%discord_handle%'
    # From the game to Discord
    receive_channel_map:
      global: '123456789012345678'
    # From Discord to the game
    send_channel_map:
      '123456789012345678': global
```

Use `/chatterx reload`, and enjoy!

### Messages from Discord
* Anyone who can write in the Discord channel can talk in the game channel, even when it has a send permission. Choose who can see the Discord channel with care.
* They go through the same [filters](filters-and-replacers) as the messages of players. If a filter stops one, the bot answers on Discord.
* They are shown as plain text, in one line. Images and stickers are not shown.
* On a proxy, connect Discord to a channel with a `GLOBAL` scope. Discord users are not on any server, so nobody sees what they write in a `LOCAL` channel.
