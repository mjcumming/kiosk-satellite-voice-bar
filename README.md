![Voice Bar: see your assistant from across the room](docs/logo.png)

# Voice Bar for Kiosk Satellite

A voice skin for [Kiosk Satellite](https://github.com/jxlarrea/kiosk-satellite) that you can read from across the room. It shows when the kiosk is listening, thinking or answering, then shows the answer in large text. Ask about the weather and it adds the forecast.

![Voice lines on a card in the middle of a dashboard, with the word Listening](docs/bar.png)

## Why another voice skin?

Kiosk Satellite comes with a good choice of skins, and you can set their theme, background and text size. Its own bar is a thin strip along the bottom edge, which is easy to miss from the other side of a kitchen. With Voice Bar you also choose:

- how wide and how tall the bar is
- whether it sits in the middle, at the top or at the bottom
- moving voice lines or a solid bar, in your own colors
- what is behind it: a card, a dimmed screen or nothing

Short answers get the largest text, so the time or a temperature reads at a glance. The bar shows over the screensaver too, and touches go through it to the dashboard, except on a forecast, which a tap closes.

Voice Bar is in daily use on an Echo Show 8 in landscape and a 15.6" ApoloSign frame in portrait.

## What you need

- Kiosk Satellite 2026.12.10 or later, on Android 7 or later.
- Voice Satellite set up in Kiosk Satellite.
- For the forecast, a weather entity in Home Assistant.

## Installation

### Community Plugins (Recommended)

Voice Bar is listed in [Community Plugins](https://kiosksatellite.com/plugins/). Use the button below to open it in your Kiosk Satellite and install it.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=mjcumming/kiosk-satellite-voice-bar)

Or search for `Voice Bar` in **Settings > Plugin Manager > Browse plugins** in Kiosk Satellite.

### Manual

1. Open **Settings > Plugin Manager** in Kiosk Satellite and turn on **Enable Plugins**.
2. Choose **Add plugin**, paste `https://github.com/mjcumming/kiosk-satellite-voice-bar` and choose **Preview**.
3. Review the plugin and choose **Trust and install**.

## Turn it on

1. Under **Voice Satellite > Appearance**, set **Assistant 1 skin** to **Voice Bar**. If you use a second assistant, set **Assistant 2 skin** too.
2. Press **Preview** to see it.
3. Turn on **Reactive activity bar** on the same page if you want the lines to follow your voice.

## Answers and weather

Under Voice Satellite, Conversation, turn on **Show the answer** and set **Keep the answer on screen** to a few seconds, so there is time to read it.

For the weather card, also turn on **Show what you said** and pick a weather entity under **Weather card** in the plugin's settings. The plugin needs the question to know that it was about the weather. Turn off **Show the question** if you don't want to see it.

The forecast goes away with the answer. To leave it up longer, set **Keep the weather card on screen** to a number of seconds.

A tap on the forecast closes it. To make the tap also end the spoken answer and any listening that follows, choose **Stop the voice assistant** under **When the forecast is tapped**.

## Settings

Choose a look, what sits behind it, its position, width, thickness, speed and colors. The [specification](docs/spec.md#settings) lists every setting with its default. A width of about 85% suits a portrait screen.

Theme, text size, background and which parts of the conversation show stay in Kiosk Satellite's own voice settings, and the bar follows them.

The bar can use the Kiosk Satellite app theme, but it can't read the colors of a dashboard skin. To match one, set Colors to **My colors** and enter them.

## Where your data goes

The plugin makes no network connection of its own and stores nothing. It reads the question and the answer from Kiosk Satellite to show them. If you pick a weather entity, it asks Home Assistant for that entity's state and forecast through Kiosk Satellite's own connection, and never receives the token.

## Limitations

- The weather words are English to begin with. For another language, enter your own under **Weather words** and list other places under **Words that skip the card**.
- The bar shows only for an assistant that has Voice Bar picked as its skin.

## Build and test

You need Python 3, JDK 17 or newer and an Android SDK with a platform and build-tools. Set `JAVA_HOME` and `ANDROID_HOME` as needed.

```sh
python3 tools/test.py
python3 tools/build.py
```

The build writes `dist/voice-bar-<version>.zip`.

## Add a look

Each look is one small Java class. [Architecture](docs/spec.md#architecture) has the steps.

## License

[MIT](LICENSE). The SDK in `sdk/` and the build tool come from the [Kiosk Satellite plugin template](https://github.com/jxlarrea/kiosk-satellite-plugins) under Apache-2.0; see [NOTICE](NOTICE).
