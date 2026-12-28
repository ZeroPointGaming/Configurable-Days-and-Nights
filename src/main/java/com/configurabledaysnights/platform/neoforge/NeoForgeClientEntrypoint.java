package com.configurabledaysnights.platform.neoforge;

import com.configurabledaysnights.ConfigurableDaysNights;
import com.configurabledaysnights.client.DayNightSettingsScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Adds Mods > Configurable Days and Nights > Config. */
@Mod(value = ConfigurableDaysNights.MOD_ID, dist = Dist.CLIENT)
public class NeoForgeClientEntrypoint {
	public NeoForgeClientEntrypoint(ModContainer container) {
		container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> {
			ConfigurableDaysNights.checkReload(); // With no world open, nothing else notices edits to the file.
			return new DayNightSettingsScreen(parent);
		});
	}
}
