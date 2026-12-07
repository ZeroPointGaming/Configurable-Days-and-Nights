package com.configurabledaysnights;

import net.minecraft.server.level.ServerLevel;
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
	private static final long NIGHT_START = 12000L;
	private static final int RELOAD_INTERVAL = 100;

	private DayNightClock() {
	}

	static void onServerTick(ServerTickEvent.Pre event) {
		if (event.getServer().getTickCount() % RELOAD_INTERVAL == 0) {
			ConfigurableDaysNights.checkReload();
		}
		ServerLevel overworld = event.getServer().overworld();
		// Does nothing unless the speed is different, so it is fine to call every tick.
		overworld.setDayTimePerTick(wantedSpeed(overworld));
	}

	/** The speed for the current time of day. ServerLevelMixin also uses it to stop other mods changing the speed. */
	public static float wantedSpeed(ServerLevel overworld) {
		long timeOfDay = Math.floorMod(overworld.getDayTime(), (long) Level.TICKS_PER_DAY);
		return timeOfDay < NIGHT_START ? ConfigurableDaysNights.dayRate() : ConfigurableDaysNights.nightRate();
	}
}
