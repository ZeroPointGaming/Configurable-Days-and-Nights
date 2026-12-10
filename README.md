# Configurable Days and Nights

**Your days, your nights, your rules.** Configurable Days and Nights lets you choose how long daytime lasts and how long night lasts, **separately**, in minutes. Pick a preset, drag a slider in game, or set your own numbers, and change them without restarting.

This is the **NeoForge version for Minecraft 1.21.1**. Fabric versions are available for Minecraft 26.2 and 26.3. By [Zero Development Solutions](https://zerodevelopmentsolutions.com) / Justin Hedrick.

![The Day and Night Length settings screen](screenshots/settings-screen.png)

| | Vanilla | Default setting |
|---|---|---|
| Daytime | 10 minutes | **40 minutes** |
| Night | 10 minutes | **10 minutes** |
| Full day cycle | 20 minutes | **50 minutes** |

## Features

- **Separate day and night lengths.** Anything from a few seconds to tens of thousands of minutes, or a day or night that never ends.
- **In-game settings screen.** In singleplayer, open **Pause menu → Options → Day and Night Length...** to pick a preset or drag two sliders. Commands don't need to be on.
- **Presets.** Nine ready-made setups, from vanilla timing to endless night, plus one that follows the real clock.
- **`/daylength` command.** Change or check the setting in game or from the server console.
- **Live reload.** Edit the config file while the game or server is running. The new lengths apply within 5 seconds, with no restart.
- **Smooth sky.** The sun and moon glide across the sky with no jumps or stutter for anyone playing on NeoForge.
- **Server-side.** On multiplayer servers, only the server needs the mod.
- **Works with vanilla commands.** `/time set`, sleeping through the night and the `doDaylightCycle` game rule all behave as normal.
- **No other mods needed.**

## Presets

| Preset | Day | Night | Good for |
|---|---|---|---|
| `vanilla` | 10 min | 10 min | Normal Minecraft timing |
| `longer_days` | 40 min | 10 min | More time to build (the same as the [Longer Days](https://github.com/ZeroPointGaming/Longer-Days) mod) |
| `long_both` | 40 min | 40 min | A slower world overall |
| `short_nights` | 20 min | 5 min | Getting through the night quickly |
| `long_nights` | 10 min | 40 min | Horror and survival-challenge servers |
| `endless_day` | never ends | 10 min | Building servers. Sleeping still skips the night |
| `endless_night` | 10 min | never ends | Eternal darkness |
| `real_time` | real sunrise to sunset | real sunset to sunrise | Days that match the ones outside your window. See [Real time](#real-time) |
| `custom` | `dayMinutes` | `nightMinutes` | Your own numbers |

## Three Ways to Change It

### 1. The settings screen (singleplayer)

- **In a world:** press **Esc**, click **Options**, then **Day and Night Length...** (in its own row).
- **From the Mods list:** click **Mods**, choose **Configurable Days and Nights**, then click **Config**. This works from the title screen too.

- **Preset** cycles through the presets above.
- **Day** and **Night** sliders go from 1 minute to 24 hours, or **Never ends**. Moving a slider switches the preset to Custom.
- Click **Done** to apply the change right away. **Cancel** leaves everything as it was.

The screen works with commands turned off, because it edits the config file on your own computer. The setting applies to all your singleplayer worlds. The Options button only appears for the world's owner. The one in the Mods list is always there, but on someone else's server it only changes your own singleplayer setting. Server admins use the command or the config file instead.

### 2. The /daylength command

Needs operator permission (level 2), the same as `/time`. Works in chat and in the server console (without the `/`).

| Command | What it does |
|---|---|
| `/daylength query` | Shows the current day and night lengths |
| `/daylength preset <name>` | Switches to a preset, for example `/daylength preset short_nights` |
| `/daylength set <dayMinutes> <nightMinutes>` | Sets your own lengths, for example `/daylength set 30 5`. `0` means never ends |

![The /daylength command in chat](screenshots/daylength-command.png)

The command saves to the config file, so the setting stays after a restart.

### 3. The config file

The file is `config/configurabledaysnights.json` in your game folder (or your server folder). It is created with the default settings the first time you start the game:

```json
{
  "preset": "custom",
  "dayMinutes": 40,
  "nightMinutes": 10,
  "sunrise": "06:00",
  "sunset": "18:00",
  "timeZone": "",
  "latitude": "",
  "longitude": "",
  "_presets": "vanilla, longer_days, long_both, short_nights, long_nights, endless_day, endless_night, real_time, custom",
  "_help": "A preset other than custom overrides the two numbers. 0 minutes means never ends.",
  "_realTimeHelp": "real_time follows the real sun. With latitude and longitude blank it uses your time zone's main city; set them (north and east are positive) for exact times. Leave timeZone blank for the computer's, or use a name like America/New_York. sunrise and sunset (24-hour) are only used for a time zone with no city, like UTC."
}
```

- **`preset`**: one of the presets above. Any preset other than `custom` ignores the two numbers.
- **`dayMinutes`** and **`nightMinutes`**: used with `custom`. Any value from `0.01` to `100000`, decimals allowed, or `0` for "never ends".
- **`latitude`**, **`longitude`**, **`timeZone`**, **`sunrise`** and **`sunset`**: only used by `real_time`. See below.
- The `_presets`, `_help` and `_realTimeHelp` lines are just reminders. The mod doesn't read them.

Save the file and the change applies within 5 seconds. If the file has a mistake in it, the mod writes one warning to the log and uses the default 40/10 until you fix it. It never crashes the game.

For a value the sliders don't offer, such as 7.5 minutes, set it here. The settings screen keeps it as a slider stop.

### Real time

The `real_time` preset ties your world to the real sun. If the sun is coming up outside, it's coming up in Minecraft too, and when it gets dark where you are, night falls in game. A Minecraft day lasts a real day, so winter brings short days and long nights, summer the other way round, and in Sydney it's summer while New York is in winter.

Turn it on with `/daylength preset real_time` or the Real Time preset on the settings screen.

**Where you are.** Out of the box the mod uses your computer's time zone and follows the sun over that zone's main city (New York for America/New_York, Sydney for Australia/Sydney). Nothing is looked up online. That's usually close enough, but a time zone can be wide, so sunrise might be up to half an hour off. For exact times, give it your own spot:

- On the settings screen, type your latitude and longitude in the two boxes under the sliders.
- Or use `/daylength location 40.71 -74.01`. North and east are positive, south and west negative. Any map app will show you yours.
- `/daylength location clear` goes back to the time zone.

`/daylength query` shows where the mod thinks the sun is and today's sunrise and sunset.

**Servers.** A dedicated server uses its own time zone. If it's hosted somewhere else, set `timeZone` in the config file to your players' zone, like `America/New_York` or `Europe/London`, or set a latitude and longitude.

**Near the poles.** When the sun doesn't set for days, the world stays at noon, and when it doesn't rise, it stays at midnight, until the real sun changes its mind. The `sunrise` and `sunset` times in the config file are only a fallback for a time zone with no city, like `UTC`.

A few things work differently while it's on:

- Sleeping and `/time set` only last a moment. The clock goes back to the real time within a second, so you can't skip the night.
- Turning off the `doDaylightCycle` game rule still stops the clock. When you turn it back on, the clock jumps to the real time.

## Requirements

- Minecraft **1.21.1**
- NeoForge **21.1** (tested with 21.1.259)
- Java 21 (included with the Minecraft launcher)

## Installation

1. Install [NeoForge](https://neoforged.net/) for Minecraft 1.21.1.
2. Drop `configurable-days-and-nights-neoforge-1.21.1-0.9.2.jar` into your `mods` folder.
3. Launch the game. The config file is created on the first start.

For servers, put the jar in the server's `mods` folder. Players don't need to install anything.

## Known Issues

- **Removing the mod leaves the last speed in place.** The mod uses NeoForge's clock speed, which is saved with the world. If you uninstall it, run `/neoforge day speed set default` once in that world to return to normal speed.
- **The sky can stutter for players without NeoForge.** Minecraft 1.21.1 has no clock speed of its own, so only NeoForge clients can follow it smoothly.

## Good to Know

- "Never ends" doesn't stop the clock completely. It runs so slowly (speed 0.00001) that half a day takes about two years. NeoForge ignores a speed of exactly 0.
- The mod always keeps its own speed, so `/neoforge day` has no lasting effect. Use `/daylength` instead. This also overrides other mods that use NeoForge's clock speed, such as the longer early days in MITE: Modern ITE. Mods that move the clock in their own way may still conflict.
- The settings screen is in English only.

## Building From Source

```
.\gradlew build
```

The jar is written to `build\libs\`. Gradle downloads Java 21 if you don't have it.

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for details.

### 0.9.2 (NeoForge, Minecraft 1.21.1)
- New `real_time` preset: day and night follow the real sun where you live, worked out from your time zone or your own latitude and longitude.

### 0.9.1 (NeoForge, Minecraft 1.21.1)
- Fixed: changing the settings did nothing when another mod also set the speed of the day, such as MITE: Modern ITE. Your setting now always wins.

### 0.9.0 (NeoForge, Minecraft 1.21.1)
- First NeoForge version, with the same presets, config file, `/daylength` command and settings screen as the Fabric versions.

### 1.1.1 (Minecraft 26.3)
- New `real_time` preset: day and night follow the real sun where you live, worked out from your time zone or your own latitude and longitude.

### 1.1.0 (Minecraft 26.3)
- Updated for Minecraft 26.3.
- New in-game settings screen for singleplayer (Pause menu → World Options → Day and Night Length...). Commands don't need to be on.

### 1.0.3 (Minecraft 26.2)
- New `real_time` preset: day and night follow the real sun where you live, worked out from your time zone or your own latitude and longitude.

### 1.0.2 (Minecraft 26.2)

- Fixed: another mod's button could cover **Day and Night Length...** on the World Options screen (Soft Foliage did this). The button now has its own row under the others, moves if another mod takes that spot, and comes back if another mod removes it.

### 1.0.1 (Minecraft 26.2)
- The same in-game settings screen as 1.1.0, for Minecraft 26.2 (Pause menu → Options → World Options → Day and Night Length...). Commands don't need to be on.

### 1.0.0
- Initial release: separate day and night lengths, 8 presets, live config reload and the `/daylength` command for Minecraft 26.2.

## License

MIT. See [LICENSE](LICENSE).

---

Made by **[Zero Development Solutions](https://zerodevelopmentsolutions.com)** / Justin Hedrick. Need custom software built? Visit [zerodevelopmentsolutions.com](https://zerodevelopmentsolutions.com).

Found a bug or have a suggestion? [Open an issue](../../issues).

The time zone locations come from the [tz database](https://www.iana.org/time-zones) (public domain).
