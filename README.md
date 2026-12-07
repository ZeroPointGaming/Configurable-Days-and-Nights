# Configurable Days and Nights

**Your days, your nights, your rules.** Configurable Days and Nights lets you choose how long daytime lasts and how long night lasts, **separately**, in minutes. Pick a preset, drag a slider in game, or set your own numbers, and change them without restarting.

A Fabric mod for Minecraft 26.2 and 26.3 by [Zero Development Solutions](https://zerodevelopmentsolutions.com) / Justin Hedrick.

![The Day and Night Length settings screen](screenshots/settings-screen.png)

| | Vanilla | Default setting |
|---|---|---|
| Daytime | 10 minutes | **40 minutes** |
| Night | 10 minutes | **10 minutes** |
| Full day cycle | 20 minutes | **50 minutes** |

## Features

- **Separate day and night lengths.** Anything from a few seconds to tens of thousands of minutes, or a day or night that never ends.
- **In-game settings screen.** In singleplayer, open **Pause menu → Options → World Options → Day and Night Length...** (on 26.3: **Pause menu → World Options**) to pick a preset or drag two sliders. Commands don't need to be on.
- **Presets.** Eight ready-made setups, from vanilla timing to endless night.
- **`/daylength` command.** Change or check the setting in game or from the server console.
- **Live reload.** Edit the config file while the game or server is running. The new lengths apply within 5 seconds, with no restart.
- **Smooth sky.** The sun and moon glide across the sky with no jumps or stutter.
- **Server-side.** On multiplayer servers, only the server needs the mod. Players can join with an unmodded client.
- **Works with vanilla commands.** `/time set`, sleeping through the night and the `advance_time` game rule all behave as normal.
- **No Fabric API needed.**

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
| `custom` | `dayMinutes` | `nightMinutes` | Your own numbers |

## Three Ways to Change It

### 1. The settings screen (singleplayer)

- **Minecraft 26.2:** press **Esc**, click **Options**, then **World Options**, then **Day and Night Length...** (in its own row under the other buttons).
- **Minecraft 26.3:** press **Esc**, click **World Options**, then **Day and Night Length...** under "Day and Night".

- **Preset** cycles through the presets above.
- **Day** and **Night** sliders go from 1 minute to 24 hours, or **Never ends**. Moving a slider switches the preset to Custom.
- Click **Done** to apply the change right away. **Cancel** leaves everything as it was.

The screen works with commands turned off, because it edits the config file on your own computer. The setting applies to all your singleplayer worlds. The button only appears for the world's owner, so it isn't shown on multiplayer servers. Server admins use the command or the config file instead.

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
  "_presets": "vanilla, longer_days, long_both, short_nights, long_nights, endless_day, endless_night, custom",
  "_help": "A preset other than custom overrides the two numbers. 0 minutes means never ends."
}
```

- **`preset`**: one of the presets above. Any preset other than `custom` ignores the two numbers.
- **`dayMinutes`** and **`nightMinutes`**: used with `custom`. Any value from `0.01` to `100000`, decimals allowed, or `0` for "never ends".
- The `_presets` and `_help` lines are just reminders. The mod doesn't read them.

Save the file and the change applies within 5 seconds. If the file has a mistake in it, the mod writes one warning to the log and uses the default 40/10 until you fix it. It never crashes the game.

For a value the sliders don't offer, such as 7.5 minutes, set it here. The settings screen keeps it as a slider stop.

## Requirements

- Minecraft **26.2** (Configurable Days and Nights 1.0.2) or **26.3** (Configurable Days and Nights 1.1.0)
- Fabric Loader **0.20.1** or newer
- Java 25 (included with the Minecraft launcher)

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) for your Minecraft version.
2. Drop the matching jar (`configurable-days-and-nights-1.0.2.jar` for 26.2, `configurable-days-and-nights-1.1.0.jar` for 26.3) into your `mods` folder.
3. Launch the game. The config file is created on the first start.

For servers, put the jar in the server's `mods` folder. Players don't need to install anything.

## Known Issues

- **Removing the mod leaves the last speed in place.** The mod uses the game's own clock speed, which is saved with the world. If you uninstall it, run `/time rate 1` once in that world to return to normal speed.

## Good to Know

- Only the Overworld's day cycle changes. The End is untouched.
- "Never ends" doesn't stop the clock completely. It runs at the slowest speed the game allows (`/time rate 0.00001`), where half a day takes about two years. The game won't save a speed of exactly 0.
- If you set a speed by hand with `/time rate`, the mod sets its own speed again at the next sunrise or sunset, or when the config changes.
- The settings screen is in English only. Translations would need Fabric API, which this mod doesn't use.

## Building From Source

```
.\gradlew build
```

The jar is written to `build\libs\`. Needs Java 25.

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for details.

### 1.1.0 (Minecraft 26.3)
- Updated for Minecraft 26.3.
- New in-game settings screen for singleplayer (Pause menu → World Options → Day and Night Length...). Commands don't need to be on.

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
