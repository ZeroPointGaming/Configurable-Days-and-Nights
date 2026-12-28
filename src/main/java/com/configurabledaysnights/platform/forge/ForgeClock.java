package com.configurabledaysnights.platform.forge;

import com.configurabledaysnights.platform.LevelClock;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.DerivedLevelData;

/**
 * Minecraft 1.20.1 has no clock speed: the time of day goes up by 1 every tick, on the server and in every player's game.
 *
 * On the server this adds the speed up until it makes whole ticks. The players' games would still run at
 * normal speed and jump back every second, so while the speed isn't 1 they are told the clock is stopped
 * and get the new time each time it moves. That works for players without the mod too.
 */
public final class ForgeClock {
	private static float speed = 1.0F;
	/** The part of a tick that hasn't been added to the clock yet. */
	private static double partialTick;
	private static long sentTime;
	private static boolean sentStopped;

	private ForgeClock() {
	}

	static void beforeTick(MinecraftServer server) {
		LevelClock.tick(server);
		speed = LevelClock.wantedSpeed(server.overworld());
	}

	/** How many ticks the clock moves this tick. */
	public static long step() {
		partialTick += speed;
		long whole = (long) partialTick;
		partialTick -= whole;
		return whole;
	}

	static void afterTick(MinecraftServer server) {
		long time = server.overworld().getDayTime();
		boolean stopped = speed != 1.0F;
		if (stopped != sentStopped || stopped && time != sentTime) {
			for (ServerLevel level : server.getAllLevels()) {
				if (sharesOverworldTime(level)) {
					server.getPlayerList().broadcastAll(new ClientboundSetTimePacket(level.getGameTime(), level.getDayTime(),
						clientClockRuns(level, level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT))), level.dimension());
				}
			}
		}
		sentTime = time;
		sentStopped = stopped;
	}

	/** What players are told about the clock, instead of just the doDaylightCycle game rule. */
	public static boolean clientClockRuns(ServerLevel level, boolean daylightCycle) {
		return daylightCycle && (speed == 1.0F || !sharesOverworldTime(level));
	}

	/** The Nether and the End do. Another mod's dimension can have its own time, which isn't ours to change. */
	private static boolean sharesOverworldTime(ServerLevel level) {
		return level == level.getServer().overworld() || level.getLevelData() instanceof DerivedLevelData;
	}
}
