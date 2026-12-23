ChatterX provides commands for switching channels, sending broadcasts and messaging players and groups of players. Channels can also be restricted behind send and receive permission nodes.

## List of commands
| Command           | Usage                               | Aliases                                | Description                                                           | Permission                                                  |
|-------------------|-------------------------------------|----------------------------------------|-----------------------------------------------------------------------|-------------------------------------------------------------|
| `/channel`        | `/channel <channel>`                | `/c`                                   | Switch to a chat channel                                              | `chatterx.command.channel`                                  |
| `/chatterx`       | `/chatterx [about\|reload\|update]` | N/A                                    | View plugin information, reload the files and check for updates&dagger; | `chatterx.command.chatterx`                                 |
| `/msg`            | `/msg <player(s)> <message>`        | `/m`, `/tell`, `/whisper`, `/w`, `/pm` | Send a private message                                                | `chatterx.command.msg`                                      |
| `/reply`          | `/reply <message>`                  | `/r`                                   | Quickly reply to a private message                                    | `chatterx.command.msg.reply`                                |
| `/socialspy`      | `/socialspy [color]`                | `/ss`                                  | View other users' private messages&dagger;                            | `chatterx.command.socialspy`                                |
| `/localspy`       | `/localspy [color]`                 | `/ls`                                  | View messages sent in local channels on other servers&dagger;&Dagger; | `chatterx.command.localspy`                                 |
| `/broadcast`      | `/broadcast <message>`              | `/alert`                               | Send a broadcast across the server or network&dagger;                 | `chatterx.command.broadcast`                                |
| `/optoutmsg`      | `/optoutmsg`                        | N/A                                    | Leave the group private message you are in                            | `chatterx.command.optoutmsg`                                |
| Shortcut commands | `/<command> [message]`              | N/A                                    | Send a message in a chat channel, or switch to it                     | Channel send permission, e.g. `chatterx.channel.staff.send` |

&dagger; Only operators have these commands until you give someone the permission. Proxies have no operators, so there you always have to give it. Everyone has the other commands, unless you set the permission to `false` (BungeeCord and Waterfall cannot do that: there, `false` is the same as not set).

&Dagger; `/localspy` is not available when ChatterX is installed on a single server.

The names and aliases can be changed in [`config.yml` and `channels.yml`](config-files). Restart the server or proxy after changing them. A command with a new name accepts both permissions: the one with the new name and the one in this table.

## Reloading
`/chatterx reload` reads `config.yml`, `channels.yml`, `filters.yml` and the messages again, and connects to Discord again. If there is a mistake in one of the files, nothing changes, and it tells you the file, the line and the problem.

## Muted players
What players write with a shortcut command, such as `/g hello`, goes through the chat of the server or proxy like any other message. Plugins that mute players, record the chat or ask for something in it see the message.

`/msg` and `/r` are commands, not chat. To stop muted players from using them, add them, with their aliases, to the commands that your punishment plugin blocks. In EssentialsX, that is the `mute-commands` list of its `config.yml`.

## Channel send and receive permissions
Channels can also have permissions to send and to receive messages. You choose them in [`channels.yml`](channels). Those of the `staff` channel are `chatterx.channel.staff.send` and `chatterx.channel.staff.receive`. Everyone can talk in a channel without a send permission, and see one without a receive permission.

## Chat formatting permission
Players with the `chatterx.formatted_chat` permission can use the colors and styles of [MineDown](formatting) in their messages, such as `&c` and `**bold**`, and web addresses in them can be clicked. For everyone else, the message is shown exactly as it was written.

Broadcasts always have colors, styles and web addresses that can be clicked.
