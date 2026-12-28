# Changelog

# All versions

## 1.2.0

One version number for every Minecraft version from now on. Existing config files keep working.
- New: Added support for Minecraft 26.4 and 26.4.1 on Fabric.
- New: Added support for Minecraft 1.20.1 on Forge. The same jar works on NeoForge 1.20.1. The settings screen is at Pause menu → Options → Day and Night Length..., or the Config button in the Mods list.
- On 1.20.1 the sun and moon move smoothly for every player, even if only the server has the mod.
- Minecraft 26.2, 26.3 and 1.21.1 work the same as before.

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

# Minecraft 26.2 (Fabric)

## 1.0.3 (2026-12-09)

For Minecraft 26.2 with Fabric Loader 0.20.1 or newer. Existing config files keep working.

- New: a `real_time` preset that follows the real sun. When the sun comes up where you live, it comes up in your world, and when it gets dark outside, night falls in game. Sunrise and sunset change through the year like they do outside, and they're the right way round in both hemispheres.
- It works out roughly where you are from your computer's time zone, with no internet. For exact times, set your latitude and longitude on the settings screen or with `/daylength location <latitude> <longitude>`.
- With real time on, sleeping and `/time set` don't stick. The clock goes back to the real time within a second.
- The settings screen has a Real Time preset with boxes for your latitude and longitude. The day and night sliders lock while it's picked, since the sun sets the lengths.

## 1.0.2 (2026-12-06)

For Minecraft 26.2 with Fabric Loader 0.20.1 or newer. Existing config files keep working.

- Fixed: another mod's button could cover **Day and Night Length...** on the World Options screen (Soft Foliage did this). The button now has its own row under the others, moves if another mod takes that spot, and comes back if another mod removes it.

## 1.0.1 (2026-12-06)

For Minecraft 26.2 with Fabric Loader 0.20.1 or newer. Existing config files keep working.

- New: the in-game settings screen from 1.1.0, for Minecraft 26.2. Find it at Pause menu → Options → World Options → Day and Night Length.... It has a preset button and Day and Night sliders (1 minute to 24 hours, or never ends). It works with commands turned off and saves to the same config file. Only the world's owner sees it, and it's client-only, so dedicated servers and unmodded clients are unaffected.
- The mod's author is now listed as Zero Development Solutions / Justin Hedrick, with a link to zerodevelopmentsolutions.com.
- Added the MIT license file.

## 1.0.0 (2026-12-02)

First release, for Minecraft 26.2 with Fabric Loader 0.20.1 or newer.

- Set how long day and night last, separately, in minutes (`dayMinutes` and `nightMinutes`, with `0` meaning "never ends").
- Presets: `vanilla`, `longer_days`, `long_both`, `short_nights`, `long_nights`, `endless_day`, `endless_night` and `custom`.
- Config file `config/configurabledaysnights.json`, created with defaults (40-minute day, 10-minute night) on first start.
- Live reload: changes to the config file apply within 5 seconds, with no restart.
- A broken config file or bad values log one warning and fall back to the defaults.
- `/daylength query | preset <name> | set <dayMinutes> <nightMinutes>` (operator permission, level 2).
- Server-side only. Players can join with an unmodded client. No Fabric API needed.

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
