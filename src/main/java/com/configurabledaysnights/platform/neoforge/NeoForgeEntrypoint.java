package com.configurabledaysnights.platform.neoforge;

import com.configurabledaysnights.ConfigurableDaysNights;
import com.configurabledaysnights.DayLengthCommand;
import com.configurabledaysnights.platform.LevelClock;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Uses NeoForge's clock speed, which NeoForge saves with the world and syncs to
 * NeoForge clients, so the sun and moon move smoothly even if only the server has this mod.
 */
@Mod(ConfigurableDaysNights.MOD_ID)
public class NeoForgeEntrypoint {
	public NeoForgeEntrypoint() {
		ConfigurableDaysNights.load();
		NeoForge.EVENT_BUS.addListener(NeoForgeEntrypoint::onServerTick);
		NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> DayLengthCommand.register(event.getDispatcher()));
	}

	private static void onServerTick(ServerTickEvent.Pre event) {
		LevelClock.tick(event.getServer());
		ServerLevel overworld = event.getServer().overworld();
		// Does nothing unless the speed is different, so it is fine to call every tick.
		overworld.setDayTimePerTick(LevelClock.wantedSpeed(overworld));
	}
}
