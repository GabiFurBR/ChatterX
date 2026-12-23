Filters stop messages and replacers change them. Both are set up in [`filters.yml`](config-files), and `/chatterx reload` applies your changes.

A filter only acts where you want it to:
* `channels` is the list of channels it acts in. The channel must also have `filtered: true` in [`channels.yml`](channels).
* `private_messages` is for `/msg` and `/r`.
* `broadcast_messages` is for `/broadcast`.

Operators skip every filter, so test your filters with a normal player.

## Filters
* `ADVERTISING` - Stops web addresses, invites, e-mail addresses and public IP addresses anywhere in a message.
  * Add the addresses that players may send, such as the one of your own server, to `allowed_addresses`. `example.net` also allows `play.example.net` and any page of it, and `discord.gg/abc` allows only that invite.
  * Version numbers (`1.21.4`), file names and addresses of your local network are not stopped. Neither are short names that end like a word, such as `gg.me`: those only count with something else around them, as in `play.server.me` or `t.me/group`.
* `CAPS` - Stops messages with too many capital letters. `max_caps_percentage` is the part that can be in capitals, from 0.0 to 1.0 (`0.4` is 40%). Messages shorter than `minimum_length` can be all in capitals, and laughter such as `HAHAHA` counts as two letters.
* `SPAM` - Stops players from sending messages too fast: at most `messages_per_period` messages every `period_seconds`.
* `REPEAT` - Stops the same message from being sent again. It compares with the last `previous_messages_to_check` messages of the player in the last `period_seconds` (`0` for no time limit). Short answers such as `gg` or `hahaha` can be sent three times.
* `ASCII` - Stops every character that an English keyboard does not have: accents, emojis, and languages such as Russian or Chinese. It is off by default. ChatterX 1.0.0 and HuskChat turned it on, so check your file if you come from them.
* `REGEX` - Stops messages that match one of your `patterns`. See [below](#regex-filter).
* `PROFANITY` - Uses a profanity-check machine learning algorithm to determine if a message contains English profanity. See [below](#profanity-filter) for how to set it up, as it requires a bit more work.

A message only counts for `SPAM` and `REPEAT` when every filter lets it through.

## Replacers
* `EMOJI` - Changes a word on the left side of the `emoji` list into the emoji on the right side: `hi :)` becomes `hi ☺`. The word has to stand on its own, with spaces around it. With `case_insensitive: true`, `:D` and `:d` are the same.

## Bypassing filters
Messages of players with the `chatterx.bypass_filters` permission skip every filter, but not the replacers.

To skip only some of the filters, in every channel, use these permissions:
* `chatterx.ignore_filters.advertising` - Advertising filter
* `chatterx.ignore_filters.caps` - Caps filter
* `chatterx.ignore_filters.spam` - Spam filter, and also the repeat filter unless its own permission is set to `false`
* `chatterx.ignore_filters.profanity` - Profanity filter
* `chatterx.ignore_filters.repeat` - Repeat messages filter
* `chatterx.ignore_filters.ascii` - ASCII filter
* `chatterx.ignore_filters.regex` - Regex filter

Players with `chatterx.ignore_filters.emoji_replacer` do not get emojis. If you gave a group the `*` permission, it has this one too: set it to `false` for that group to get the emojis back.

## Regex filter
Each pattern is a [regular expression](https://regex101.com/) (choose the Java flavor there) that has to match the **whole** message.

```yaml
  REGEX:
    type: regex
    enabled: true
    channels:
    - global
    - local
    private_messages: true
    broadcast_messages: false
    patterns:
    - '(?i).*badword.*'
```

* `badword` only stops a message that is exactly `badword`.
* `.*badword.*` finds it anywhere in the message.
* `(?i)` at the start also finds `BadWord` and `BADWORD`.

Write the patterns between single quotes. If one of them has a mistake, the console says which, and the others go on.

## Profanity filter 
The profanity filter uses a Python machine learning algorithm (alt-profanity-check) that uses Scikit-learn to predict whether messages contain profanity. It's imperfect and unable to catch elongated or modified slurs, but it's quite effective (and let's face it, if people are going to be bad actors and use bad language, they'll find a way around any swear filter). The profanity checker is only trained on English words.

### Shared hosts
If you're on a **shared host**, unfortunately, you probably won't be able to use this feature unless your host is utterly amazing and doesn't mind helping you with this. Due to the complexities of setting it up, this feature is for **advanced users only**, and we can't provide support beyond directing you here.

### Setup
To use it, you'll need to install Python 3.8+ and Jep onto your server and ensure that the Jep driver is correctly present in your Java classpath for your system. You can install Jep with `pip install jep`. In addition to Jep, you will also need to run `pip install alt-profanity-check` to install the profanity checker and prerequisites.

You will then need to make sure ChatterX recognises your Jep driver by specifying the path to it if your system doesn't do so automatically. The name of the Jep driver varies based on platform. It's `libjep.so` on Linux, `libjep.jnilib` on macOS, and `jep.dll` on Windows.

You can do this in one of a few ways:
* Adding Jep's library path to your Java library environment variable
    - On Linux, this is `LD_LIBRARY_PATH`.
    - On macOS, this is `DYLD_LIBRARY_PATH`.
    - On Windows, this is `PATH`.
* Adding Jep's driver to your startup command by adding the `-Djava.library.path=<path>` argument
* Adding Jep's driver path to the `library_path` config option provided by ChatterX.

Your path should point to the folder containing the jep driver, not the driver itself. If the profanity filter cannot start, the console says why and the chat goes on without it. You can try [troubleshooting through Jep's guide](https://github.com/ninia/jep/wiki/FAQ#how-do-i-fix-unsatisfied-link-error-no-jep-in-javalibrarypath).

### Usage
Once you've set up the prerequisites and the server is starting the profanity checker without issue, you can change the
settings. By default, the checker will use `AUTOMATIC` mode to determine if the message contains profanity, but if you'd
like to fine tune how sensitive the checker is, you can set `mode` to `TOLERANCE` and change the `tolerance` value
below. Lower values mean the checker will be more strict.
