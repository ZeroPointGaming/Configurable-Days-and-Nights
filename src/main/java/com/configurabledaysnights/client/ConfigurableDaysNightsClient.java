package com.configurabledaysnights.client;

import com.configurabledaysnights.ConfigurableDaysNights;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only half: the two ways to open the settings screen. */
@Mod(value = ConfigurableDaysNights.MOD_ID, dist = Dist.CLIENT)
public class ConfigurableDaysNightsClient {
	public ConfigurableDaysNightsClient(ModContainer container) {
		// Mods > Configurable Days and Nights > Config.
		container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> {
			ConfigurableDaysNights.checkReload(); // With no world open, nothing else notices edits to the file.
			return new DayNightSettingsScreen(parent);
		});
		// Pause menu > Options.
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, OptionsButton::onRender);
	}
}
