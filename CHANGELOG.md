# Changelog

# Minecraft 1.21.1 (NeoForge)

## 0.9.2 for NeoForge 1.21.1 (2026-12-09)

For Minecraft 1.21.1 with NeoForge 21.1. Existing config files keep working.

- New: a `real_time` preset that follows the real sun. When the sun comes up where you live, it comes up in your world, and when it gets dark outside, night falls in game. Sunrise and sunset change through the year like they do outside, and they're the right way round in both hemispheres.
- It works out roughly where you are from your computer's time zone, with no internet. For exact times, set your latitude and longitude on the settings screen or with `/daylength location <latitude> <longitude>`.
- With real time on, sleeping and `/time set` don't stick. The clock goes back to the real time within a second.
- The settings screen has a Real Time preset with boxes for your latitude and longitude. The day and night sliders lock while it's picked, since the sun sets the lengths.

## 0.9.1 for NeoForge 1.21.1 (2026-12-06)

For Minecraft 1.21.1 with NeoForge 21.1. Existing config files keep working.

- Fixed: changing the settings did nothing when another mod also set NeoForge's clock speed, such as MITE: Modern ITE. Your setting now overrides theirs. Tested with the MITE Modern ITE 0.4.3 modpack.
- With MITE: Modern ITE, your setting replaces its longer days before day 32.

## 0.9.0 for NeoForge 1.21.1 (2026-12-06)

First NeoForge version, for Minecraft 1.21.1 with NeoForge 21.1. It uses the same config file as the Fabric versions.

- The same presets, live config reload, `/daylength` command and settings screen as the Fabric versions.
- The settings screen opens from Pause menu → Options → Day and Night Length..., or from the Config button in the Mods list.
- Uses NeoForge's built-in clock speed, so the sky moves smoothly for NeoForge players even if only the server has the mod. Players without NeoForge may see the sky stutter.
