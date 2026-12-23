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

## Acceptance checklist

On one landscape and one portrait kiosk:

- [ ] Preview shows the bar over the dashboard and over the screensaver.
- [ ] A spoken request goes through Listening, Thinking and Answering, and the bar goes away afterwards.
- [ ] With Reactive activity bar on, the lines grow with the voice.
- [ ] Each look, position and choice behind the bar draws correctly.
- [ ] With the conversation text turned on in Kiosk Satellite, a long answer fits.
- [ ] Picking another skin leaves nothing of the bar on screen.
