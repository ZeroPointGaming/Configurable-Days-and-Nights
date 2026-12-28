package com.configurabledaysnights.mixin.fabric;

import com.configurabledaysnights.DayLengthCommand;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registers /daylength next to the vanilla commands, without Fabric API. */
@Mixin(Commands.class)
public abstract class CommandsMixin {
	//? if >=26.4 {
	/*@Inject(method = "registerVanillaCommands", at = @At("TAIL"))
	private static void configurabledaysnights$registerCommands(CommandDispatcher<CommandSourceStack> dispatcher, Commands.CommandSelection selection, CommandBuildContext context, CallbackInfo ci) {
		DayLengthCommand.register(dispatcher);
	}
	*///?} else {
	@Shadow @Final private CommandDispatcher<CommandSourceStack> dispatcher;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void configurabledaysnights$registerCommands(Commands.CommandSelection selection, CommandBuildContext context, CallbackInfo ci) {
		DayLengthCommand.register(this.dispatcher);
	}
	//?}
}
