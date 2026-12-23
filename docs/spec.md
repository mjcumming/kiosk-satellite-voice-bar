# kiosk-satellite-voice-bar: specification

The design of record. Behavior is whatever this document says. Change it before changing behavior.

## Overview

A voice skin for Kiosk Satellite. When picked under Voice Satellite, Appearance, it draws the voice turn in place of the built-in skin: a bar that shows the state, with the conversation text Kiosk Satellite is set to show.

## Architecture

One Java plugin on SDK 1 with the capabilities `overlay`, `host.read`, `voice.skin` and `voice.text`. It follows `voice.skin` all the time and the turn's other events only while its skin is picked. It draws one native overlay with `onTop(true)` and `touchable(false)`, so the bar shows over the screensaver and touches reach the kiosk. Nothing leaves the kiosk.

`VoiceBar` follows the turn and places the overlay. `BarView` draws the card and the words. Each look is one class that implements `BarStyle`, so a new look needs its own file, a line in `BarStyle.named` and a choice under Style in the manifest.

## Behavior

### States

| State | Bar |
|---|---|
| Listening | Follows the voice when Reactive activity bar is on, otherwise a slow movement |
| Thinking | A band travels along the bar |
| Answering | Follows the answer in the same way as Listening |

### Settings

| Setting | Choices | Default |
|---|---|---|
| Style | Solid bar, Voice lines | Voice lines |
| Position | Top, Middle, Bottom | Middle |
| Distance from the edge | 0 to 400 dp, for Top and Bottom | 48 |
| Width | 20 to 100% of the screen | 50 |
| Thickness | 6 to 160 dp | 72 |
| Behind the bar | Nothing, Card, Dim the screen | Card |
| Colors | Kiosk theme, Kiosk Satellite's four, My colors | Kiosk theme |
| My colors | 1 to 6 colors, and one for the card | |
| State word | Off, On. Shows until there is conversation text to show | On |
| Word while listening, thinking, answering | Any text, for other languages | Listening, Thinking, Answering |
| Speed of movement | Still, Slow, Normal | Normal |

Theme, Background, Text size, Reactive activity bar and the conversation switches come from Kiosk Satellite.

## Limitations

- A plugin can read Kiosk Satellite's app theme but not the colors of a dashboard skin. To match a dashboard skin, its colors have to be entered under My colors.
- Kiosk Satellite picks a voice skin for each assistant. The bar shows only for an assistant that has it picked.
