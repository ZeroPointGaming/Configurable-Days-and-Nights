package com.configurabledaysnights.mixin.client;

import com.configurabledaysnights.client.DayNightSettingsScreen;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.WorldOptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a "Day and Night Length..." button to Options > World Options (Minecraft 26.2),
 * next to Restrictions, for the owner of a singleplayer world only.
 * Unlike Game Rules, it doesn't need commands.
 */
@Mixin(WorldOptionsScreen.class)
public abstract class WorldOptionsScreenMixin extends Screen {
	@Unique private static final Component configurabledaysnights$BUTTON = Component.literal("Day and Night Length...");

	protected WorldOptionsScreenMixin(Component title) {
		super(title);
	}

	@Inject(
		method = "init",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/layouts/HeaderAndFooterLayout;addToFooter(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;")
	)
	private void configurabledaysnights$addButton(CallbackInfo ci, @Local GridLayout.RowHelper gridHelper) {
		IntegratedServer singleplayerServer = this.minecraft.getSingleplayerServer();
		boolean host = singleplayerServer != null && this.minecraft.player != null
			&& singleplayerServer.isSingleplayerOwner(this.minecraft.player.nameAndId());
		if (!host) {
			return; // On someone else's server the local config file does nothing.
		}
		Screen self = this;
		gridHelper.addChild(Button.builder(configurabledaysnights$BUTTON, button -> this.minecraft.gui.setScreen(new DayNightSettingsScreen(self))).build());
	}
}
