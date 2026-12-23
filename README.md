# Voice Bar for Kiosk Satellite

A plugin for [Kiosk Satellite](https://github.com/jxlarrea/kiosk-satellite) that shows, large enough to see from across the room, that the kiosk is listening, thinking or answering. The built-in bar is a thin strip along the bottom edge. This one can be any size, in the middle, at the top or at the bottom, in your own colors. It then shows the answer in large text, and the forecast when you ask about the weather.

![Voice lines on a card in the middle of a dashboard, with the word Listening](docs/bar.png)

## Install

You need Kiosk Satellite 2026.12.1 or later on Android 7 or later.

1. Build the package with `python3 tools/build.py`. It needs a JDK and an Android SDK.
2. On the kiosk, open Plugin Manager, Developer Tools, Install from ZIP and pick `dist/voice-bar-<version>.zip`.
3. Turn the plugin on.
4. Under Voice Satellite, Appearance, set the assistant's skin to **Voice Bar**, then press Preview.

Turn on **Reactive activity bar** on the same page if you want the lines to follow your voice.

## Answers and weather

Under Voice Satellite, Conversation, turn on **Show the answer** and set **Keep the answer on screen** to a few seconds, so there is time to read it.

For the weather card, also turn on **Show what you said** and pick a weather entity under **Weather card** in the plugin's settings. The plugin needs the question to know that it was about the weather. Turn off **Show the question** if you don't want to see it. The plugin asks Home Assistant for that entity's forecast and calls nothing else there.

## Settings

Choose a look, what sits behind it, its position, width, thickness, speed and colors. The [specification](docs/spec.md#settings) lists every setting with its default. A width of about 85% suits a portrait screen.

Theme, text size, background and which parts of the conversation show stay in Kiosk Satellite's own voice settings, and the bar follows them.

The bar can use the Kiosk Satellite app theme, but it can't read the colors of a dashboard skin. To match one, set Colors to **My colors** and enter them.

## Add a look

Each look is one small Java class. [Architecture](docs/spec.md#architecture) has the steps.

## License

[MIT](LICENSE)
