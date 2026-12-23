# ChatterX v1.0.1

This version has no new features. We went through the whole plugin looking for problems, many of them from the HuskChat days, and fixed what we found.

**If your server is older than Minecraft 1.21.9, you need this version.** With ChatterX 1.0.0, nobody saw any message on Paper, Purpur and Folia 1.21.5 or older, nor on Velocity 3.3. From 1.21.6 to 1.21.8, messages with something to click disappeared. Spigot, BungeeCord and Waterfall never had this problem.

## Before you update
Your files keep everything that you chose. New options are added with their default values. Please check these points:

- **Accents and other alphabets:** the `ASCII` filter stops every message with an accent, an emoji, or a letter that is not English. It was on by default, so it is probably on in your `filters.yml`. Turn it off if your players need more than English.
- **Links are now stopped anywhere in a message.** Before, the advertising filter only noticed messages with nothing but a link. Add the address of your own server to `allowed_addresses`, in `filters.yml`.
- **Channels with `filtered: false` are not filtered anymore.** They were before, although the setting said otherwise.
- **The color at the end of a format now colors the message.** It was ignored before, so a message that was yellow in `&e[Staff] %name%: &7` is now gray, as the format says.
- **New texts:** your `messages-*.yml` files are never changed. To get the corrected texts of a language, delete its file and use `/chatterx reload`.
- **Going back to 1.0.0:** keep a copy of your `filters.yml`. ChatterX 1.0.0 cannot read the new one.

## Security
- A plugin that runs commands as a player could use `/broadcast`, `/socialspy` and `/chatterx reload` without the player having the permission.
- Muted players could still talk with shortcut commands, such as `/g hello`. These messages now go through the chat of the server or proxy, where other plugins can stop them.
- A nickname from another plugin could be a button that runs a command as whoever clicks it. Now only the colors of placeholders are used. Prefixes from LuckPerms and Vault can still have clicks and hovers.
- `/msg ,Name hello` could deliver the message to someone else.
- When another plugin moved a message to the staff channel, players outside the staff received it.
- On Velocity, a modified game could send line breaks and colors to imitate messages of other people.
- A modified game could write 32,767 characters in `/msg` or in a shortcut command and cover the screen of everybody. Commands now have the limit of the chat, 256.
- Hidden players no longer appear in `/msg` or in its suggestions for those who cannot see them.
- When the address of a Discord webhook had a mistake, the console showed the whole address, which is a secret.

## Fixed
**Filters**
- `BOM DIA GENTE`, `KKKKKK` and other short messages in capitals were stopped, and so was saying `gg` twice.
- Emojis were never replaced.
- A message stopped by one filter counted as sent for the others.
- A mistake in the settings of a filter stopped every message. Now that filter is skipped, and the console says why.

**Private messages**
- `/msg` with the beginning of a name failed when two players had similar names, and did not work in lower case.
- `/msg` to someone who is offline answered "You can't message yourself!".
- `/optoutmsg` failed when only one other player of the group was online.
- Messages to and from the console disappeared when PlaceholderAPI was installed.
- When `/socialspy` or `/localspy` had another name in `config.yml`, spies received nothing.

**Chat**
- With several people talking at once, each player could see the conversation in a different order.
- A placeholder that failed made the message disappear.
- Names with `__` were underlined, a web address in a name became a link, and a prefix such as `{VIP}` could break the click of the name.
- On proxies, `/localspy` showed the same message several times. Channels in `excluded_local_channels` were still shown if a letter was in capitals in only one of the files.
- On Velocity, changes that another plugin made to a message were ignored, and the console could show an error when a player left.
- On Velocity, players with original accounts could be disconnected after writing in a channel of the network. There is still a limit, explained below.
- Players whose channel no longer exists go back to the default channel.
- In the `helpop` channel, the message was stuck to the name of the player. If you already have a `channels.yml`, put a space after `%name%:` in the format of that channel.

**Join and quit messages**
- `chatterx.join_message.<text>` and `chatterx.quit_message.<text>` did nothing with LuckPerms.
- On a single server, the message of the game still announced players with a silent permission.

**Settings**
- `/chatterx reload` did not change the filters or Discord. Now it does, and if a file has a mistake, it says which one and where, and nothing changes.
- A mistake in a file when the server starts, even an empty list of command names, is explained in one line.
- Indonesian did not work at all. Spanish and Russian had phrases in the wrong place, and other languages had small mistakes.
- `%current_date_month%` and `%current_date_year%` did nothing.

**Discord**
- Messages that Discord refused disappeared without a warning, such as all of those from players with `discord` or `clyde` in their names.
- When Discord asked ChatterX to slow down, messages were lost. Now it waits.
- One webhook address with a mistake stopped all of them.
- Messages could arrive in a different order, and the time in the `EMBEDDED` style was wrong outside of UTC.
- Messages from Discord skipped the filters, and a line break in one of them could imitate another message. Now they are filtered, and always one line of plain text.

## Faster
- A message is prepared once, not once for every player who receives it, and outside of the main thread of the server. In our tests with 1,000 players online, it takes less than 1 ms instead of 17.
- `/msg` and changing channels wrote a file while the server waited: about 50 ms with 1,000 known players, and more than a second with 100,000. The file is now written in the background.

## Known problem
On a network, a player with an original account who wrote in a channel of the network cannot use `/me` or a `PASSTHROUGH` channel until they reconnect. HuskChat had this problem too. [The wiki](https://github.com/GabiFurBR/ChatterX/wiki/Setup#original-accounts-on-a-network) explains why, and what you can do.

## Tested
We ran this version on real servers, with up to 20 test players talking at once: Paper 1.21.11 and 26.2, Purpur 1.21.3, 1.21.8, 1.21.11 and 26.3, Spigot, CraftBukkit and Folia 1.21.11, Velocity 4.1.0, and the 26.1 builds of BungeeCord and Waterfall. LuckPerms, PlaceholderAPI and EssentialsX were there too.

Not tried on a real server: Minecraft before 1.21.3, Velocity 3.3.0, Spicord, BungeePerms, PAPIProxyBridge and the profanity filter. Original accounts were imitated: the test players signed their messages with keys made for the test. If something is wrong there, please [tell us](https://github.com/GabiFurBR/ChatterX/issues).

## Download
`ChatterX-1.0.1.jar` works on Spigot, Paper, Purpur, Folia, Velocity, BungeeCord and Waterfall.
