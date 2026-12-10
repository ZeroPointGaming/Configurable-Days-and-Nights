package com.configurabledaysnights;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Vanilla: one day cycle is 24000 clock ticks at 20 ticks/second = 20 minutes,
 * split into day (0..12000) and night (12000..24000), 10 minutes each.
 *
 * This changes how fast the overworld clock runs depending on the phase,
 * using the rates from the config file (rate = 10 / minutes).
 *
 * It uses NeoForge's clock speed, which NeoForge saves with the world and syncs to
 * NeoForge clients, so the sun and moon move smoothly even if only the server has this mod.
 */
public final class DayNightClock {
	private static final int RELOAD_INTERVAL = 100;
	private static final int SYNC_INTERVAL = 20;

	private DayNightClock() {
	}

	static void onServerTick(ServerTickEvent.Pre event) {
		if (event.getServer().getTickCount() % RELOAD_INTERVAL == 0) {
			ConfigurableDaysNights.checkReload();
		}
		ServerLevel overworld = event.getServer().overworld();
		// Does nothing unless the speed is different, so it is fine to call every tick.
		overworld.setDayTimePerTick(wantedSpeed(overworld));
		// Real time: the speed above keeps pace with the real clock, and this fixes any drift, sleeping or /time set.
		if (ConfigurableDaysNights.isRealTime() && event.getServer().getTickCount() % SYNC_INTERVAL == 0
			&& overworld.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
			long dayTime = overworld.getDayTime();
			long wanted = ConfigurableDaysNights.realTimeTicks(dayTime);
			if (wanted != dayTime) {
				overworld.setDayTime(wanted);
			}
		}
	}

	/** The speed for the current time of day. ServerLevelMixin also uses it to stop other mods changing the speed. */
	public static float wantedSpeed(ServerLevel overworld) {
		long timeOfDay = Math.floorMod(overworld.getDayTime(), (long) Level.TICKS_PER_DAY);
		return ConfigurableDaysNights.rateAt(timeOfDay);
	}
}
