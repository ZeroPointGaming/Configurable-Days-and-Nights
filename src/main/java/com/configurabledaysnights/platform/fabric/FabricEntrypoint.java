package com.configurabledaysnights.platform.fabric;

import com.configurabledaysnights.ConfigurableDaysNights;
import net.fabricmc.api.ModInitializer;

/** The command and the clock are mixins, because the mod doesn't use Fabric API. */
public class FabricEntrypoint implements ModInitializer {
	@Override
	public void onInitialize() {
		ConfigurableDaysNights.load();
	}
}
