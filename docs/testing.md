# Testing kiosk-satellite-voice-bar

## Levels

| Level | What it proves | Command | In CI |
|---|---|---|---|
| Static | The code compiles for Java 8, and every manifest setting is read by the code | `python3 tools/test.py` | On release |
| Automated | Settings, state changes, overlay placement and the height of each look, against a pretend host | `python3 tools/test.py` | On release |
| Acceptance | The bar on a real screen | Manual, see the checklist | No |

## Run everything CI runs

```bash
python3 tools/test.py && python3 tools/build.py
```

Set `JAVA_HOME` and `ANDROID_HOME`, and put `$JAVA_HOME/bin` on the `PATH`.

## Kiosks in use

Version 0.5.0 runs on an Echo Show 8 in landscape and a 15.6" ApoloSign frame in portrait since 2026-12-31, with **Stop the voice assistant** chosen for a tap. The tap was checked by hand on 2026-12-31, but not separately on each kiosk.

## Acceptance checklist

On one landscape and one portrait kiosk:

- [ ] Preview shows the bar over the dashboard and over the screensaver.
- [ ] A spoken request goes through Listening, Thinking and Answering, and the bar goes away afterwards.
- [ ] With Reactive activity bar on, the lines grow with the voice.
- [ ] Each look, position and choice behind the bar draws correctly.
- [ ] With the conversation text turned on in Kiosk Satellite, a long answer fits.
- [ ] The time shows in large text and stays as long as Kiosk Satellite is set to keep it.
- [ ] A question about today's weather adds the hours, and one about tomorrow the days. A question about another place adds nothing.
- [ ] With **Keep the weather card on screen** set, the forecast stays after the answer, closes on time and closes on a tap.
- [ ] A tap on the forecast closes it while the answer is spoken and just after. With **Stop the voice assistant** chosen, the speech stops too.
- [ ] Picking another skin leaves nothing of the bar on screen.
