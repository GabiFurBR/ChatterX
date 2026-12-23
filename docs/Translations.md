ChatterX supports a number of community-sourced translations of the plugin locales into different languages. The default language is [`en-gb`](https://github.com/GabiFurBR/ChatterX/blob/main/common/src/main/resources/locales/en-gb.yml) (English). The messages file is formatted using [MineDown](https://github.com/Phoenix616/MineDown).

## Choosing a language
Change the top-level `language` setting in the plugin `config.yml` file and use `/chatterx reload`. The languages are:

`bg-bg` Bulgarian, `de-de` German, `en-gb` English, `es-mx` Spanish, `fr-fr` French, `hu-hu` Hungarian, `id-id` Indonesian, `it-it` Italian, `pt-br` Brazilian Portuguese, `ru-ru` Russian, `zh-cn` Simplified Chinese and `zh-tw` Traditional Chinese.

## Changing the messages
The first time a language is used, ChatterX creates its `messages-<language>.yml` file. You can change any message in it.

* To not send a message at all, leave it empty: `channel_switched: ''`
* A message that is not in your file, such as a new one after an update, comes from the plugin.
* Updates never change a file that already exists. To get the new texts of a language, delete its file and use `/chatterx reload`.
* For a language that ChatterX does not have, create a file such as `messages-ja-jp.yml` and set `language: ja-jp`. Messages that you did not translate are in English.

## Contributing Locales
You can contribute locales by submitting a pull request with a yaml file containing translations of the [default locales](https://github.com/GabiFurBR/ChatterX/blob/main/common/src/main/resources/locales/en-gb.yml) into your language. Here's a few pointers for doing this: 
* Do not translate the locale keys themselves (e.g. `channel_switched`)
* Your pull request should be for a file in the [locales folder](https://github.com/GabiFurBR/ChatterX/tree/main/common/src/main/resources/locales)
* Do not translate the [MineDown](https://github.com/Phoenix616/MineDown) syntax itself or commands and their parameters; only the english interface text
* Each locale should be on one line, and the header should be removed.
* Use the correct ISO 639-1 [locale code](https://en.wikipedia.org/wiki/List_of_ISO_639-1_codes) for your language and dialect
* If you are able to, you can add your name to the `AboutMenu` translators credit list yourself, otherwise this can be done for you

Thank you for your interest in making ChatterX more accessible around the world!
