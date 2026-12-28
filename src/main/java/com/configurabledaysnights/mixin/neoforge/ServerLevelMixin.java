package com.configurabledaysnights.mixin.neoforge;

import com.configurabledaysnights.platform.LevelClock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Other mods can set the overworld's clock speed too. MITE: Modern ITE does it every tick, right before
 * the clock moves, so our speed never took effect. Whatever speed is asked for, this uses ours instead.
 * NeoForge then sees that nothing changed and sends no extra packets.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
	@ModifyVariable(method = "setDayTimePerTick", at = @At("HEAD"), argsOnly = true)
	private float configurabledaysnights$keepOurSpeed(float requested) {
		ServerLevel level = (ServerLevel) (Object) this;
		return level.dimension() == Level.OVERWORLD ? LevelClock.wantedSpeed(level) : requested;
	}
}
