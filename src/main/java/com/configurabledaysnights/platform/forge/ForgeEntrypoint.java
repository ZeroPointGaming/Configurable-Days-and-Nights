package com.configurabledaysnights.platform.forge;

import com.configurabledaysnights.ConfigurableDaysNights;
import com.configurabledaysnights.DayLengthCommand;
import com.configurabledaysnights.client.DayNightSettingsScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** NeoForge 1.20.1 loads this one too: it hadn't renamed anything yet. */
@Mod(ConfigurableDaysNights.MOD_ID)
public class ForgeEntrypoint {
	public ForgeEntrypoint() {
		ConfigurableDaysNights.load();
		MinecraftForge.EVENT_BUS.addListener(ForgeEntrypoint::onServerTick);
		MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> DayLengthCommand.register(event.getDispatcher()));
		if (FMLEnvironment.dist == Dist.CLIENT) {
			Client.init();
		}
	}

	private static void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			ForgeClock.beforeTick(event.getServer());
		} else {
			ForgeClock.afterTick(event.getServer());
		}
	}

	private static final class Client {
		/** Adds Mods > Configurable Days and Nights > Config. */
		static void init() {
			ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
				() -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> {
					ConfigurableDaysNights.checkReload(); // With no world open, nothing else notices edits to the file.
					return new DayNightSettingsScreen(parent);
				}));
		}
	}
}
