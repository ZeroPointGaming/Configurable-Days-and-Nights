package com.configurabledaysnights.mixin;

import com.configurabledaysnights.ConfigurableDaysNights;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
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
	@Unique private static final long configurabledaysnights$NIGHT_START = 12000L;
	@Unique private static final int configurabledaysnights$RELOAD_INTERVAL = 100;

	@Shadow private MinecraftServer server;

	// 26.3 removed getTotalTicks(); the clock's ticks are now read from its instance.
	@Shadow public abstract ServerClockManager.ServerClockInstance getInstance(Holder<WorldClock> definition);

	@Shadow public abstract void setRate(Holder<WorldClock> clock, float rate);

	@Unique private float configurabledaysnights$appliedRate = Float.NaN;
	@Unique private int configurabledaysnights$appliedGeneration = -1;
	@Unique private int configurabledaysnights$ticksUntilReloadCheck = configurabledaysnights$RELOAD_INTERVAL;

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
		long timeOfDay = Math.floorMod(this.getInstance(overworld).totalTicks(), configurabledaysnights$DAY_LENGTH_TICKS);
		float wanted = timeOfDay < configurabledaysnights$NIGHT_START ? ConfigurableDaysNights.dayRate() : ConfigurableDaysNights.nightRate();
		if (wanted != this.configurabledaysnights$appliedRate) {
			// setRate saves the value and sends it to every player, so only call it when the rate changes.
			this.setRate(overworld, wanted);
			this.configurabledaysnights$appliedRate = wanted;
		}
	}
}
