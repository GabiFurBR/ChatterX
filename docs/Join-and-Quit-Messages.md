ChatterX supports displaying special **join and quit messages** whenever a player joins/leaves your network (or single-server setup when installing the plugin standalone).

## Usage
This feature is on by default. To turn it off, set `join_and_quit_messages.join.enabled` and/or `join_and_quit_messages.quit.enabled` to `false` in your `config.yml` file. You can modify the `format` of either, which accepts [placeholders and standard MineDown formatting](formatting).

On a proxy, a player joins the network when they reach a server.

### Broadcast scopes
You can set the `broadcast_scope` of join and quit messages in a similar fashion to how you can do this for [[Channels]]. See [Broadcast Scopes](channels#channel-scope) for more details on the available scopes.

On a single Spigot/Paper server, ChatterX hides the join and quit messages of the game, even when its own are off. To keep the ones of the game, use a scope with `PASSTHROUGH`. On a proxy (Velocity/Bungee), the messages of the game come from your backend servers, so ChatterX cannot hide them.

<details>
<summary>Example config.yml</summary>

```yaml
# Join and quit message settings
join_and_quit_messages:
  # Use the "chatterx.join_message.[text]" permission to override this.
  # Use the "chatterx.silent_join" permission to silence for a user.
  join:
    enabled: true
    format: '&e%name% joined the network'
  # Use the "chatterx.quit_message.[text]" permission to override this.
  # Use the "chatterx.silent_quit" permission to silence for a user.
  quit:
    enabled: true
    format: '&e%name% left the network'
  # Note that on Velocity/Bungee, PASSTHROUGH modes won't cancel local join/quit messages
  broadcast_scope: GLOBAL
```
</details>

## Permission-based formats
With LuckPerms or BungeePerms, you can set specific join/quit messages for a group or a player with the `chatterx.join_message.[text]` and `chatterx.quit_message.[text]` permissions. For example, to give a special join message to the `vip` group in LuckPerms:

```
/lp group vip permission set "chatterx.join_message.&a%name% has arrived with style!"
```

If a player gets more than one text, their own permission comes before those of their groups.

## Silent players
Players with the `chatterx.silent_join` and `chatterx.silent_quit` permissions join and leave without a message. Operators do not have them unless you give them.

Someone with the `*` permission has them too. To announce them again, set both to `false`, for the player or for the group:

```
/lp group owner permission set chatterx.silent_join false
/lp group owner permission set chatterx.silent_quit false
```
