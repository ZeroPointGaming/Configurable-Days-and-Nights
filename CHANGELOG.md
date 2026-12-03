# Changelog

## 1.0.0 (2026-12-02)

First release, for Minecraft 26.2 with Fabric Loader 0.20.1 or newer.

- Set how long day and night last, separately, in minutes (`dayMinutes` and `nightMinutes`, with `0` meaning "never ends").
- Presets: `vanilla`, `longer_days`, `long_both`, `short_nights`, `long_nights`, `endless_day`, `endless_night` and `custom`.
- Config file `config/configurabledaysnights.json`, created with defaults (40-minute day, 10-minute night) on first start.
- Live reload: changes to the config file apply within 5 seconds, with no restart.
- A broken config file or bad values log one warning and fall back to the defaults.
- `/daylength query | preset <name> | set <dayMinutes> <nightMinutes>` (operator permission, level 2).
- Server-side only. Players can join with an unmodded client. No Fabric API needed.
