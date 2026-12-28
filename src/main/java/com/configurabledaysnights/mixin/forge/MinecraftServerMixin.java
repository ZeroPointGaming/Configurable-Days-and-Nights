package com.configurabledaysnights.mixin.forge;

import com.configurabledaysnights.platform.forge.ForgeClock;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The time every player gets once a second. See ForgeClock. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
	@Redirect(method = "synchronizeTime", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
	private boolean configurabledaysnights$clientClock(GameRules rules, GameRules.Key<GameRules.BooleanValue> rule, ServerLevel level) {
		return ForgeClock.clientClockRuns(level, rules.getBoolean(rule));
	}
}
