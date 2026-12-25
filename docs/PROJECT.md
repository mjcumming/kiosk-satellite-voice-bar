# How kiosk-satellite-voice-bar is worked on

The project charter. Started 2026-12-22 from project-kit, profile `other`.

## Purpose

A Kiosk Satellite voice skin that shows clearly, from across a room, that the kiosk is listening, thinking or answering. The built-in bar is 6 dp thick at the bottom edge and has no size, position or color settings. This one has all three, for anyone who runs Kiosk Satellite.

## Non-goals

- Timers. [Live Activities](https://github.com/jtscott/ks-live-activities) shows the kiosk's own and shared timers over the screensaver.
- Themed scenes such as LCARS or HAL. Other voice skins do that.
- Its own copies of settings Kiosk Satellite has: theme, text size, what the conversation shows, docked or full screen.
- Anything built in for one house. A house palette is something the user types into the color settings.

## Design of record

[spec.md](spec.md) defines behavior. Decisions and their reasons are in [adr/](adr/README.md).

## Testing

Details and commands are in [testing.md](testing.md).

- Static checks: the Java compiler at `--release 8` and the plugin template's manifest check.
- Automated tests: settings, layout sizes and state changes against a pretend host.
- Acceptance: the checklist in testing.md, on a landscape and a portrait kiosk.
- CI runs: the tests and a build when a GitHub release is published.

## Design guide

[design-guide.md](design-guide.md).

## Definition of done

- [ ] Behavior matches `docs/spec.md`, updated in the same change if behavior changed.
- [ ] Tests cover the change, and every check in testing.md passes.
- [ ] User-facing docs describe the new behavior.
- [ ] `CHANGELOG.md` has an `[Unreleased]` entry for any user-visible change.
- [ ] A decision that future work must respect has an ADR.

## Release and deploy

- Versions are `major.minor.patch`. A release is a GitHub release built by the plugin template's workflow. Never attach files by hand.
- The maintainer makes the repository public, publishes releases and submits to Community Plugins.
- The first public release is 0.3.0.
- The plugin ID `voice-bar` never changes after the first release.

## Environments

- Needs Python 3, a JDK and an Android SDK. The tests need no kiosk.
- The maintainer's kiosks are live. A build goes onto one only when the maintainer asks.

## Open questions

None. The look in `docs/mockup.png` (A) and its settings were approved on 2026-12-23.
