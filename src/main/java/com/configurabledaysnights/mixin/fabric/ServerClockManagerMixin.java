package com.configurabledaysnights.mixin.fabric;

import com.configurabledaysnights.ConfigurableDaysNights;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla: one day cycle is 24000 clock ticks at 20 ticks/second = 20 minutes,
 * split into day (0..12000) and night (12000..24000), 10 minutes each.
 *
 * This mixin changes how fast the overworld clock runs depending on the phase,
 * using the rates from the config file (rate = 10 / minutes).
 *
 * It uses the clock's built-in rate, which vanilla saves and syncs to clients,
 * so the sun and moon move smoothly on the client without any client-side code.
 */
@Mixin(ServerClockManager.class)
public abstract class ServerClockManagerMixin {
	@Unique private static final long configurabledaysnights$DAY_LENGTH_TICKS = 24000L;
	@Unique private static final int configurabledaysnights$RELOAD_INTERVAL = 100;
	@Unique private static final int configurabledaysnights$SYNC_INTERVAL = 20;

	@Shadow private MinecraftServer server;

	// 26.3 removed getTotalTicks(); the clock's ticks are now read from its instance.
	//? if >=26.3 {
	@Shadow public abstract ServerClockManager.ServerClockInstance getInstance(Holder<WorldClock> definition);
	//?} else {
	/*@Shadow public abstract long getTotalTicks(Holder<WorldClock> definition);
	*///?}

	@Shadow public abstract void setRate(Holder<WorldClock> clock, float rate);

	@Shadow public abstract void setTotalTicks(Holder<WorldClock> clock, long totalTicks);

	@Unique private float configurabledaysnights$appliedRate = Float.NaN;
	@Unique private int configurabledaysnights$appliedGeneration = -1;
	@Unique private int configurabledaysnights$ticksUntilReloadCheck = configurabledaysnights$RELOAD_INTERVAL;
	@Unique private int configurabledaysnights$ticksUntilSync;

	@Inject(method = "tick", at = @At("HEAD"))
	private void configurabledaysnights$adjustRate(CallbackInfo ci) {
		if (this.server == null) {
			return;
		}
		if (--this.configurabledaysnights$ticksUntilReloadCheck <= 0) {
			this.configurabledaysnights$ticksUntilReloadCheck = configurabledaysnights$RELOAD_INTERVAL;
			ConfigurableDaysNights.checkReload();
		}
		int generation = ConfigurableDaysNights.generation();
		if (generation != this.configurabledaysnights$appliedGeneration) {
			// The config changed: forget the last rate so it is applied again right away.
			this.configurabledaysnights$appliedGeneration = generation;
			this.configurabledaysnights$appliedRate = Float.NaN;
		}
		Holder<WorldClock> overworld = this.server.registryAccess().getOrThrow(WorldClocks.OVERWORLD);
		//? if >=26.3 {
		long totalTicks = this.getInstance(overworld).totalTicks();
		//?} else {
		/*long totalTicks = this.getTotalTicks(overworld);
		*///?}
		long timeOfDay = Math.floorMod(totalTicks, configurabledaysnights$DAY_LENGTH_TICKS);
		float wanted = ConfigurableDaysNights.rateAt(timeOfDay);
		if (wanted != this.configurabledaysnights$appliedRate) {
			// setRate saves the value and sends it to every player, so only call it when the rate changes.
			this.setRate(overworld, wanted);
			this.configurabledaysnights$appliedRate = wanted;
		}
		// Real time: the rate above keeps pace with the real clock, and this fixes any drift, sleeping or /time set.
		// setTotalTicks sends a packet to every player, so it only runs once a second and only when the clock is off.
		if (ConfigurableDaysNights.isRealTime() && --this.configurabledaysnights$ticksUntilSync <= 0) {
			this.configurabledaysnights$ticksUntilSync = configurabledaysnights$SYNC_INTERVAL;
			if (this.server.getGlobalGameRules().get(GameRules.ADVANCE_TIME)) {
				long synced = ConfigurableDaysNights.realTimeTicks(totalTicks);
				if (synced != totalTicks) {
					this.setTotalTicks(overworld, synced);
				}
			}
		}
	}
}
