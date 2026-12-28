package com.configurabledaysnights.mixin.forge;

import com.configurabledaysnights.platform.forge.ForgeClock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Moves the overworld's clock by our speed instead of 1 tick. Sleeping and /time set don't go through here. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
	@ModifyArg(method = "tickTime", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setDayTime(J)V"))
	private long configurabledaysnights$moveClock(long nextTime) {
		ServerLevel level = (ServerLevel) (Object) this;
		return level.dimension() == Level.OVERWORLD ? nextTime - 1L + ForgeClock.step() : nextTime;
	}
}
