# Testing

Test notes for Configurable Days and Nights 1.0.0 on Minecraft 26.2, Fabric Loader 0.20.1, Java 25.

All tests were run on 2026-12-02 on a dedicated dev server started with `.\gradlew runServer`, typing commands into the server console. The console output below was copied from the server log. Nothing was added or tidied except `...` where unrelated lines were left out.

Setup: `run\eula.txt` contains `eula=true`, and `run\server.properties` has `online-mode=false`. No player was connected during any test.

How to read the numbers: `time query time` prints the Overworld clock in ticks. At rate 1 the clock gains 20 ticks per second, so the expected gain is `seconds × 20 × rate`. Timestamps are rounded to whole seconds, so expect a few ticks either way.

## Build

`.\gradlew build` reported `BUILD SUCCESSFUL in 7s` and produced `build\libs\configurable-days-and-nights-1.0.0.jar`.

## First start: the config file is created

The first start had no `run\config\configurabledaysnights.json`:

```
[23:44:26] [main/INFO] (Configurable Days and Nights) Configurable Days and Nights: created .\config\configurabledaysnights.json with defaults
[23:44:26] [main/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 40 min, night 10 min (preset custom, rates 0.25 / 1.0)
[23:44:30] [Server thread/INFO] (Minecraft) Done (2.031s)! For help, type "help"
```

The file it wrote:

```json
{
  "preset": "custom",
  "dayMinutes": 40,
  "nightMinutes": 10,
  "_presets": "vanilla, longer_days, long_both, short_nights, long_nights, endless_day, endless_night, custom",
  "_help": "A preset other than custom overrides the two numbers. 0 minutes means never ends."
}
```

**Result: pass.**

## Test 1: default 40-minute day (expected about 300 ticks in 60 s)

### First attempt (not used)

```
[23:44:36] [Server thread/INFO] (Minecraft) Set minecraft:overworld to 1000 tick(s)
[23:44:39] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 1015 tick(s)
[23:45:30] [Server thread/INFO] (Minecraft) Server empty for 60 seconds, pausing
[23:45:38] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 1270 tick(s)
```

The server paused itself after 60 seconds with no players (vanilla `pause-when-empty-seconds=60`), so the clock stopped partway through. The gain of 255 ticks matches the 51 seconds it was running (51 × 20 × 0.25 = 255). I stopped the server, set `pause-when-empty-seconds=0` (which turns the pause off) and ran the test again.

### Second attempt

```
[23:46:19] [main/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 40 min, night 10 min (preset custom, rates 0.25 / 1.0)
[23:46:21] [Server thread/INFO] (Minecraft) Done (0.193s)! For help, type "help"
[23:46:22] [Server thread/INFO] (Minecraft) Set minecraft:overworld to 1000 tick(s)
[23:46:25] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 1015 tick(s)
[23:47:24] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 1313 tick(s)
```

The clock gained 298 ticks in 59 seconds (expected 59 × 20 × 0.25 = 295). **Result: pass.**

## Test 2: live reload to `long_both` (night should also run at 0.25)

With the server running, I changed `"preset": "custom"` to `"preset": "long_both"` in the config file at 23:47:34:

```
[23:47:36] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 40 min, night 40 min (preset long_both, rates 0.25 / 0.25)
[23:47:42] [Server thread/INFO] (Minecraft) Set minecraft:overworld to 13000 tick(s)
[23:47:45] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 13015 tick(s)
[23:48:44] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 13313 tick(s)
```

The change was picked up within 2 seconds. Night gained 298 ticks in 59 seconds, which is rate 0.25 (at the old night rate of 1.0 it would have been about 1180). **Result: pass.**

## Test 3: `endless_night` stops the clock at night

Changed the preset to `endless_night` in the file at 23:48:52:

```
[23:48:56] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 10 min, night never ends (preset endless_night, rates 1.0 / 1.0E-5)
[23:48:59] [Server thread/INFO] (Minecraft) Set minecraft:overworld to 13000 tick(s)
[23:49:01] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 13000 tick(s)
[23:50:01] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 13000 tick(s)
```

A difference of 0 over 60 seconds. **Result: pass.**

"Never ends" uses rate 0.00001, the lowest that `/time rate` accepts, instead of 0. The world save only accepts a clock rate above 0 (`ExtraCodecs.POSITIVE_FLOAT` in `ClockState`), so a rate of 0 would fail to save. At 0.00001, half a day cycle takes about two years of real time. Saving with this rate worked:

```
[23:50:12] [Server thread/INFO] (Minecraft) Saved the game
```

## Test 4: broken JSON

At 23:50:15 I replaced the file with broken JSON:

```
{
  "preset": "long_both",
  "dayMinutes": 40,,
```

```
[23:50:16] [Server thread/WARN] (Configurable Days and Nights) Configurable Days and Nights: could not read .\config\configurabledaysnights.json (com.google.gson.stream.MalformedJsonException: Expected name at line 3 column 20 path $.dayMinutes
See https://github.com/google/gson/blob/main/Troubleshooting.md#malformed-json). Using defaults: day 40 min, night 10 min.
[23:50:16] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 40 min, night 10 min (preset custom, rates 0.25 / 1.0)
[23:50:31] [Server thread/INFO] (Minecraft) Set minecraft:overworld to 1000 tick(s)
[23:50:33] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 1010 tick(s)
[23:50:53] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 1111 tick(s)
```

One warning (the whole log for this run has exactly one `WARN` line from the mod, even though the file was checked again several times while it stayed broken). The defaults were used: day gained 101 ticks in 20 seconds (expected 100 at rate 0.25). The server kept running. **Result: pass.**

The warning above spans two lines because Gson's message contains a line break. After this run I changed the mod to put the message on one line, rebuilt, and used that build for every run below. That was the only code change between runs.

## Extra: the `/daylength` command

Typed into the server console (the config file was still broken at this point):

```
daylength query
daylength preset short_nights
daylength preset nope
daylength set 0.001 5
daylength set 20 0
daylength query
```

```
[23:51:10] [Server thread/INFO] (Minecraft) Day: 40 min, night: 10 min (preset custom)
[23:51:12] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 20 min, night 5 min (preset short_nights, rates 0.5 / 2.0)
[23:51:12] [Server thread/INFO] (Minecraft) Day: 20 min, night: 5 min (preset short_nights)
[23:51:14] [Server thread/INFO] (Minecraft) Unknown preset "nope". Valid: vanilla, longer_days, long_both, short_nights, long_nights, endless_day, endless_night, custom
[23:51:16] [Server thread/INFO] (Minecraft) Minutes must be 0 (never ends) or between 0.01 and 100000, got 0.001
[23:51:18] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 20 min, night never ends (preset custom, rates 0.5 / 1.0E-5)
[23:51:18] [Server thread/INFO] (Minecraft) Day: 20 min, night: never ends (preset custom)
[23:51:20] [Server thread/INFO] (Minecraft) Day: 20 min, night: never ends (preset custom)
```

The file afterwards (the command replaced the broken file):

```json
{
  "preset": "custom",
  "dayMinutes": 20,
  "nightMinutes": 0,
  "_presets": "vanilla, longer_days, long_both, short_nights, long_nights, endless_day, endless_night, custom",
  "_help": "A preset other than custom overrides the two numbers. 0 minutes means never ends."
}
```

**Result: pass.** Only tested from the server console, not from an in-game player.

## Extra: `endless_day`, and a 5-minute night (`short_nights`)

```
[23:51:27] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: day never ends, night 10 min (preset endless_day, rates 1.0E-5 / 1.0)
[23:51:27] [Server thread/INFO] (Minecraft) Day: never ends, night: 10 min (preset endless_day)
[23:51:29] [Server thread/INFO] (Minecraft) Set minecraft:overworld to 1000 tick(s)
[23:51:32] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 1000 tick(s)
[23:52:03] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 1000 tick(s)
[23:52:05] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 20 min, night 5 min (preset short_nights, rates 0.5 / 2.0)
[23:52:05] [Server thread/INFO] (Minecraft) Day: 20 min, night: 5 min (preset short_nights)
[23:52:07] [Server thread/INFO] (Minecraft) Set minecraft:overworld to 13000 tick(s)
[23:52:09] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 13080 tick(s)
[23:52:41] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 14370 tick(s)
```

Endless day: no change in 31 seconds. Short night: 1290 ticks in 32 seconds (expected 32 × 20 × 2 = 1280). **Result: pass.**

## Test 5: clean stop

```
[23:52:47] [Server thread/INFO] (Minecraft) Stopping the server
[23:52:47] [Server thread/INFO] (Minecraft) Stopping server
[23:52:47] [Server thread/INFO] (Minecraft) Saving players
[23:52:47] [Server thread/INFO] (Minecraft) Saving worlds
...
[23:52:47] [Server thread/INFO] (Minecraft) ThreadedAnvilChunkStorage: All dimensions are saved

BUILD SUCCESSFUL in 6m 36s
```

**Result: pass.**

## Extra: restart keeps the setting

Before starting, I set the file's preset to `endless_night`. The world was saved at night.

```
[23:53:22] [main/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 10 min, night never ends (preset endless_night, rates 1.0 / 1.0E-5)
[23:53:24] [Server thread/INFO] (Minecraft) Done (0.567s)! For help, type "help"
[23:53:25] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 14612 tick(s)
[23:53:45] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 14612 tick(s)
[23:53:48] [Server thread/INFO] (Minecraft) Saved the game
[23:53:51] [Server thread/INFO] (Minecraft) Stopping the server
```

**Result: pass.** The world was saved and stopped with the clock rate at 0.00001.

## Extra: broken file at startup, with the 0.00001 rate saved in the world

Started with the file containing only `{ "preset": "longer_days", ` (cut off). At 23:54:41, while the server was running, I fixed it to `{ "preset": "longer_days" }`.

```
[23:54:17] [main/WARN] (Configurable Days and Nights) Configurable Days and Nights: could not read .\config\configurabledaysnights.json (java.io.EOFException: End of input at line 1 column 28 path $.preset). Using defaults: day 40 min, night 10 min.
[23:54:17] [main/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 40 min, night 10 min (preset custom, rates 0.25 / 1.0)
[23:54:18] [Server thread/INFO] (Minecraft) Done (0.276s)! For help, type "help"
[23:54:19] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 14626 tick(s)
[23:54:39] [Server thread/INFO] (Minecraft) Clock minecraft:overworld is at 15028 tick(s)
[23:54:43] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 40 min, night 10 min (preset longer_days, rates 0.25 / 1.0)
[23:54:48] [Server thread/INFO] (Minecraft) Day: 40 min, night: 10 min (preset longer_days)
[23:54:50] [Server thread/INFO] (Minecraft) Stopping the server
```

The world with the saved 0.00001 rate loaded without errors. The defaults applied (night gained 402 ticks in 20 seconds, rate 1.0), and fixing the file was picked up live. One mod warning in the whole run. **Result: pass.**

## Extra: bad values, unknown preset, deleted file

Started with `"preset": "custom", "dayMinutes": -5, "nightMinutes": 10`. While the server ran, I changed the file to `{ "preset": "sunny_forever" }` at 23:55:23, then to `"dayMinutes": 30, "nightMinutes": 200000` at 23:55:30, then deleted the file at 23:55:38.

```
[23:55:18] [main/WARN] (Configurable Days and Nights) Configurable Days and Nights: could not read .\config\configurabledaysnights.json (dayMinutes must be 0 (never ends) or between 0.01 and 100000, got -5.0). Using defaults: day 40 min, night 10 min.
[23:55:18] [main/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 40 min, night 10 min (preset custom, rates 0.25 / 1.0)
[23:55:20] [Server thread/INFO] (Minecraft) Done (0.278s)! For help, type "help"
[23:55:25] [Server thread/WARN] (Configurable Days and Nights) Configurable Days and Nights: could not read .\config\configurabledaysnights.json (unknown preset "sunny_forever" (valid: vanilla, longer_days, long_both, short_nights, long_nights, endless_day, endless_night, custom)). Using defaults: day 40 min, night 10 min.
[23:55:25] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 40 min, night 10 min (preset custom, rates 0.25 / 1.0)
[23:55:35] [Server thread/WARN] (Configurable Days and Nights) Configurable Days and Nights: could not read .\config\configurabledaysnights.json (nightMinutes must be 0 (never ends) or between 0.01 and 100000, got 200000.0). Using defaults: day 40 min, night 10 min.
[23:55:35] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 40 min, night 10 min (preset custom, rates 0.25 / 1.0)
[23:55:40] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: created .\config\configurabledaysnights.json with defaults
[23:55:40] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 40 min, night 10 min (preset custom, rates 0.25 / 1.0)
[23:55:46] [Server thread/INFO] (Minecraft) Stopping the server
```

One warning per bad edit (3 in total), defaults each time, and the deleted file was recreated. **Result: pass.**

## Extra: `real_time` preset (1.1.1, 1.0.3, 0.9.2)

Run on 2026-12-09 on Minecraft 26.3 (Fabric), the same way as above: a dedicated dev server with `.\gradlew runServer`, a fresh world each time, commands typed into the console, computer time zone America/New_York. The 26.2 and NeoForge 1.21.1 builds share the same `RealClock` and config code but were only compiled, not run.

How to read the numbers: in 26.3, `time query daytime` no longer works (`Can't find element 'minecraft:daytime' of type 'minecraft:timeline'`), so I read the clock from the save instead. After `save-all flush`, I copied `world\data\minecraft\world_clocks.dat` and read the Overworld's `total_ticks`. The expected value is what `RealClock.at()` gives for the moment of the save.

### Sun times

Before wiring it into the mod, I ran `RealClock.sunTimes()` on its own for 2026-12-09, printing local times:

```
New York: rise 07:08:19.359  set 16:28:40.808  allDayUp=false
Sydney: rise 05:37:24.333  set 19:57:19.866  allDayUp=false
Tromso: rise -  set -  allDayUp=false
McMurdo: rise -  set -  allDayUp=true
```

sunrise-sunset.org lists New York on that day as 7:08:17 am / 4:28:28 pm and Sydney as 5:37:11 am / 7:57:40 pm. Every time is within 20 seconds. Tromsø is in polar night and McMurdo Station has midnight sun in December, which matches. **Result: pass.**

The same run caught a bug. Where the clock should be at McMurdo:

```
McMurdo: rise -  set -  allDayUp=true
   local noon -> tick 18000 rate 0.0; local midnight -> tick 18000 rate 0.0
```

18000 is midnight, but the sun never sets there. With no sunrise or sunset within two days either side, the code fell back to "night". It now uses that day's "sun up all day" result instead:

```
McMurdo: rise -  set -  allDayUp=true
   local noon -> tick 6000 rate 0.0; local midnight -> tick 6000 rate 0.0
```

**Result: fixed, pass.**

### First server run: `/time set`, then a location (found a bug)

Config: `{ "preset": "real_time", "latitude": "", "longitude": "" }`, so the location comes from the time zone.

```
[19:21:12] [main/INFO] (Configurable Days and Nights) Configurable Days and Nights: day 560 min, night 880 min (preset real_time, rates 0.017857144 / 0.011363637)
[19:21:12] [main/INFO] (Configurable Days and Nights) Configurable Days and Nights: following the real clock, the sun at America/New_York's city, 40.71, -74.01: sunrise 07:08, sunset 16:28 today (computer's time zone, America/New_York)
[19:21:16] [Server thread/INFO] (Minecraft) Done (1.915s)! For help, type "help"
[19:22:46] [Server thread/INFO] (Minecraft) System chat: Set minecraft:overworld to 1000 tick(s)
[19:22:49] [Server thread/INFO] (Minecraft) System chat: Following the real clock: the sun at America/New_York's city, 40.71, -74.01: sunrise 07:08, sunset 16:28 today (computer's time zone, America/New_York). For exact times, use /daylength location <latitude> <longitude>
[19:22:49] [Server thread/INFO] (Minecraft) System chat: Saved the game
```

Saved clock: `total_ticks 0`. Expected: 14373 (evening in New York). **Result: fail.**

The world was only a minute and a half old. The fastest way back to the real time was about 10,600 ticks backward, which would go below 0, so the clock was clamped to 0 (sunrise) and stayed there. Any new world started in the evening would hit this. The fix: go back only if that doesn't go below 0, otherwise go forward.

In the same run, `daylength location -33.87 151.21` (Sydney) did work, because Sydney's time was ahead of the clock:

```
[19:22:52] [Server thread/INFO] (Configurable Days and Nights) Configurable Days and Nights: following the real clock, the sun at -33.87, 151.21: sunrise 13:37, sunset 03:58 today (computer's time zone, America/New_York)
[19:22:55] [Server thread/INFO] (Minecraft) System chat: Saved the game
```

Saved clock: `total_ticks 4815`. Expected: 4816. The times are in the server's time zone: 13:37 and 03:58 EST are 05:37 and 19:58 in Sydney. **Result: pass.**

### Second server run, after the fix: a new world in the evening, then `/time set`

Same config, a new world, nothing typed for 90 seconds:

```
[19:23:40] [main/INFO] (Configurable Days and Nights) Configurable Days and Nights: following the real clock, the sun at America/New_York's city, 40.71, -74.01: sunrise 07:08, sunset 16:28 today (computer's time zone, America/New_York)
[19:23:43] [Server thread/INFO] (Minecraft) Done (1.882s)! For help, type "help"
[19:25:13] [Server thread/INFO] (Minecraft) System chat: Saved the game
```

Saved clock: `total_ticks 14405`. Expected: 14406. The new world caught up to the evening on its own. **Result: pass.**

Then `time set 1000`:

```
[19:25:16] [Server thread/INFO] (Minecraft) System chat: Set minecraft:overworld to 1000 tick(s)
[19:25:20] [Server thread/INFO] (Minecraft) System chat: Saved the game
```

Saved clock: `total_ticks 14406`. Expected: 14407. Within 4 seconds the clock was back to within 1 tick of the sun. **Result: pass.**

Not tested for `real_time`: a connected player (sky, sleeping), the settings screen's Latitude and Longitude boxes, the polar hold on a live server, a `timeZone` set in the config, and the 26.2 and NeoForge builds in game.

## Not tested

- With a player connected: sky movement on the client, sleeping, `/daylength` typed by a player, and the first-night advancement. A dev server with no client can't show these.
- Sleeping: not tested in game. In the 26.2 source, waking up moves the clock with `moveToTimeMarker(..., WAKE_UP_FROM_SLEEP)`, which doesn't depend on the rate.
- Singleplayer (`.\gradlew runClient`).
