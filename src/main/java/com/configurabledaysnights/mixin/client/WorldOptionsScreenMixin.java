package com.configurabledaysnights.mixin.client;

import com.configurabledaysnights.client.DayNightSettingsScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a "Day and Night" section with one button to Pause menu > World Options,
 * for the owner of a singleplayer world only. Unlike Game Rules, it doesn't need commands.
 */
@Mixin(WorldOptionsScreen.class)
public abstract class WorldOptionsScreenMixin extends Screen {
	@Unique private static final Component configurabledaysnights$SECTION = Component.literal("Day and Night")
		.withStyle(ChatFormatting.UNDERLINE, ChatFormatting.BOLD);
	@Unique private static final Component configurabledaysnights$BUTTON = Component.literal("Day and Night Length...");

	protected WorldOptionsScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "generalOptions", at = @At("TAIL"))
	private void configurabledaysnights$addSection(LinearLayout content, @Nullable IntegratedServer singleplayerServer, CallbackInfo ci) {
		boolean host = singleplayerServer != null && this.minecraft.player != null
			&& singleplayerServer.isSingleplayerOwner(this.minecraft.player.nameAndId());
		if (!host) {
			return; // On someone else's server the local config file does nothing.
		}
		LinearLayout section = content.addChild(LinearLayout.vertical().spacing(4));
		section.defaultCellSetting().alignHorizontallyCenter();
		section.addChild(FocusableTextWidget.builder(configurabledaysnights$SECTION, this.font)
			.alwaysShowBorder(false)
			.backgroundFill(FocusableTextWidget.BackgroundFill.ON_FOCUS)
			.build());
		Screen self = this;
		section.addChild(Button.builder(configurabledaysnights$BUTTON, button -> this.minecraft.gui.setScreen(new DayNightSettingsScreen(self)))
			.width(308)
			.build());
	}
}
