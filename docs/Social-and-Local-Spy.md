ChatterX provides `/socialspy` and `/localspy` commands. Players with permission can toggle `/socialspy` to see the private messages of other users.

On servers running ChatterX on proxy-server setups, the `/localspy` command is also available. This allows players with permission to view messages sent in Local chat channels on other servers, including ones that passthrough messages locally.

Use the command again to stop. `/socialspy <color>`, such as `/socialspy gold`, changes the color of the messages that you see. Someone who loses the permission stops spying.

## Keeping a conversation private
Nobody sees the private messages of a conversation when someone in it has the `chatterx.command.socialspy.bypass` permission. That includes spies who have the same permission. Operators have it, unless you set it to `false`. Spies never see conversations with the console.

To keep a local channel out of `/localspy`, add it to `excluded_local_channels` in the `local_spy` section of [`config.yml`](config-files).
