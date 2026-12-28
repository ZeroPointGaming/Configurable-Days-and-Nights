package com.configurabledaysnights.mixin.forge;

import com.configurabledaysnights.platform.forge.ForgeClock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The time a player gets when they join or change dimension. See ForgeClock. */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
	@Redirect(method = "sendLevelInfo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
	private boolean configurabledaysnights$clientClock(GameRules rules, GameRules.Key<GameRules.BooleanValue> rule, ServerPlayer player, ServerLevel level) {
		return ForgeClock.clientClockRuns(level, rules.getBoolean(rule));
	}
}
