# Changelog

# Minecraft 26.3 (Fabric)

## 1.1.1 (2026-12-09)

For Minecraft 26.3 with Fabric Loader 0.20.1 or newer. Existing config files keep working.

- New: a `real_time` preset that follows the real sun. When the sun comes up where you live, it comes up in your world, and when it gets dark outside, night falls in game. Sunrise and sunset change through the year like they do outside, and they're the right way round in both hemispheres.
- It works out roughly where you are from your computer's time zone, with no internet. For exact times, set your latitude and longitude on the settings screen or with `/daylength location <latitude> <longitude>`.
- With real time on, sleeping and `/time set` don't stick. The clock goes back to the real time within a second.
- The settings screen has a Real Time preset with boxes for your latitude and longitude. The day and night sliders lock while it's picked, since the sun sets the lengths.

## 1.1.0 (2026-12-06)

Updated for Minecraft 26.3 with Fabric Loader 0.20.1 or newer. Existing config files keep working.

- New: an in-game settings screen for singleplayer, at Pause menu → World Options → Day and Night Length.... It has a preset button and Day and Night sliders (1 minute to 24 hours, or never ends). It works with commands turned off and saves to the same config file. Only the world's owner sees it, and it's client-only, so dedicated servers and unmodded clients are unaffected.
- Reads the Overworld clock through the clock instance, because Minecraft 26.3 removed the old way of reading it.
