Group Messages are a unique feature of ChatterX that lets you send messages to a group of players, instead of just a single player. This is really useful for parties of players working together on group projects.

## Configuring Group Messages
To enable Group Messages, ensure the `group_messages` feature is enabled in the `message_command` section of the `config.yml` file. You can also set a maximum number of players that can be included in a group message, to prevent players from messaging the entire server!


<details>
  <summary>config.yml</summary>

```yaml
  # Group private message settings
  group_messages:
    # Whether to enable group private messages (/msg Player1,Player2,...)
    enabled: true
    # Maximum amount of players in a group message
    max_size: 10
```
</details>

## Sending and replying in a group
To send a group message, simply use the `/msg` command with a list of players to send to, separated by commas and without spaces. For example, `/msg User1,User2,User3 Hello!` will send the message `Hello!` to `User1`, `User2` and `User3`. A name that is not online is left out. The message sent in chat will have a small number next to the recipient name to indicate how many other players are in the group. Hover over it to see the full list of players in the group.

The `/r` (reply) command also supports replying to a group message. If you receive a group message from `User1` that was also sent to `User2` and `User3`, you can reply to all of them by using `/r Hello!`.

If you're stuck in a long or spammy chain of `/r` messages, you can use `/optoutmsg` to silently leave the conversation. The replies of the others no longer reach you.
