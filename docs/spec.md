# kiosk-satellite-voice-bar: specification

The design of record. Behavior is whatever this document says. Change it before changing behavior.

## Overview

A voice skin for Kiosk Satellite. When picked under Voice Satellite, Appearance, it draws the voice turn in place of the built-in skin: a bar that shows the state, then the answer in large text. A question about the weather can add a forecast.

## Architecture

One Java plugin on SDK 1 with the capabilities `overlay`, `host.read`, `voice.skin`, `voice.text` and `ha`. `ha` is used for one thing: `weather.get_forecasts` on the entity picked for the weather card. It follows `voice.skin` all the time and the turn's other events only while its skin is picked. It draws one native overlay with `onTop(true)` and `touchable(false)`, so the bar shows over the screensaver and touches reach the kiosk. Only a bar that shows a forecast takes touches, so that a tap can close it. Apart from that call to Home Assistant, nothing leaves the kiosk.

`VoiceBar` follows the turn and places the overlay. `BarView` draws the card and the words. Each look is one class that implements `BarStyle`, so a new look needs its own file, a line in `BarStyle.named` and a choice under Style in the manifest.

## Behavior

### States

| State | Bar |
|---|---|
| Listening | Follows the voice when Reactive activity bar is on, otherwise a slow movement |
| Thinking | A band travels along the bar |
| Answering | Follows the answer in the same way as Listening, at half its height once there is text to read |

### The answer

The answer shows as soon as Kiosk Satellite passes it on, and for as long as **Keep the answer on screen** says. Its size depends on its length: 56 sp up to 14 characters, such as the time, then 34, 26 and 20 sp. Tool use lines are never shown.

### The weather card

With a weather entity picked, a question that has one of the weather words adds the forecast under the answer. The forecast is fetched when the question is known, so it is ready with the answer.

- A question about today shows the weather now, today's high and low, and five times about three hours apart.
- A question about another day, the weekend or the week shows five days.
- With **Keep the weather card on screen** above 0, the forecast stays by itself for that many seconds after the answer has gone. It always has a card behind it then, takes the place set under Position, and closes when the next turn starts.
- A tap closes the forecast from the moment it shows with the answer, and the answer goes with it. During the turn it also runs the action chosen under **When the forecast is tapped**. With **Stop the voice assistant**, that ends the spoken answer and any listening that would follow. A plugin can't end a turn by itself. Without an action, the kiosk finishes the turn with nothing on screen, and the bar comes back if it listens again.
- A chance of rain or snow shows from 10%, if the entity has one.
- A question that has one of the words that skip the card, or names another place after "in", "at" or "for", gets no card.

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
| State word | Off, On. Shows until there is an answer to show | On |
| Word while listening, thinking, answering | Any text, for other languages | Listening, Thinking, Answering |
| Show the question | Off, On. Above the answer | On |
| Weather card | A weather entity, or none | None |
| Weather words | Words and phrases, separated by commas | English words for weather |
| Words that skip the card | Words and phrases, separated by commas | None |
| Keep the weather card on screen | 0 to 120 seconds after the answer | 0 |
| When the forecast is tapped | Any action of Kiosk Satellite's action picker, run as well as closing the forecast | None |
| Speed of movement | Still, Slow, Normal | Normal |

Theme, Background, Text size, Reactive activity bar and the conversation switches come from Kiosk Satellite.

## Limitations

- While a forecast shows with the screen dimmed, a tap anywhere closes it and doesn't reach the dashboard.
- A plugin can read Kiosk Satellite's app theme but not the colors of a dashboard skin. To match a dashboard skin, its colors have to be entered under My colors.
- The weather card needs **Show what you said** in Kiosk Satellite, because that setting decides whether a plugin gets the question. Turn off **Show the question** to keep it off the screen.
- Telling another place from a time, as in "in Chicago" and "in the morning", works in English only. In other languages, list the places under Words that skip the card.
- Kiosk Satellite picks a voice skin for each assistant. The bar shows only for an assistant that has it picked.
