package com.configurabledaysnights.platform;

import com.configurabledaysnights.ConfigurableDaysNights;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

/**
 * For Minecraft versions from before world clocks (Forge and NeoForge), where the time of day belongs to the overworld.
 *
 * Vanilla: one day cycle is 24000 clock ticks at 20 ticks/second = 20 minutes,
 * split into day (0..12000) and night (12000..24000), 10 minutes each.
 */
public final class LevelClock {
	private static final int RELOAD_INTERVAL = 100;
	private static final int SYNC_INTERVAL = 20;

	private LevelClock() {
	}

	/** Call at the start of every server tick: rereads the config file and keeps real_time on time. */
	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % RELOAD_INTERVAL == 0) {
			ConfigurableDaysNights.checkReload();
		}
		ServerLevel overworld = server.overworld();
		// Real time: the speed keeps pace with the real clock, and this fixes any drift, sleeping or /time set.
		if (ConfigurableDaysNights.isRealTime() && server.getTickCount() % SYNC_INTERVAL == 0
			&& overworld.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
			long dayTime = overworld.getDayTime();
			long wanted = ConfigurableDaysNights.realTimeTicks(dayTime);
			if (wanted != dayTime) {
				overworld.setDayTime(wanted);
			}
		}
	}

	/** The speed for the current time of day (rate = 10 / minutes). */
	public static float wantedSpeed(ServerLevel overworld) {
		long timeOfDay = Math.floorMod(overworld.getDayTime(), (long) Level.TICKS_PER_DAY);
		return ConfigurableDaysNights.rateAt(timeOfDay);
	}
}
