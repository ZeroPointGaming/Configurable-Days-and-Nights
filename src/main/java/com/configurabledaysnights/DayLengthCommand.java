package com.configurabledaysnights;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.io.IOException;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

/**
 * /daylength query
 * /daylength preset <name>
 * /daylength set <dayMinutes> <nightMinutes>
 *
 * Writes the config file and applies it at once. Needs permission level 2, like /time.
 */
public final class DayLengthCommand {
	private DayLengthCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("daylength")
			.requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
			.then(Commands.literal("query").executes(DayLengthCommand::query))
			.then(Commands.literal("preset")
				.then(Commands.argument("name", StringArgumentType.word())
					.suggests((c, builder) -> SharedSuggestionProvider.suggest(ConfigurableDaysNights.PRESETS.keySet(), builder))
					.executes(DayLengthCommand::preset)))
			.then(Commands.literal("location")
				.then(Commands.literal("clear").executes(c -> location(c.getSource(), Double.NaN, Double.NaN)))
				.then(Commands.argument("latitude", DoubleArgumentType.doubleArg(-90, 90))
					.then(Commands.argument("longitude", DoubleArgumentType.doubleArg(-180, 180))
						.executes(c -> location(c.getSource(), DoubleArgumentType.getDouble(c, "latitude"), DoubleArgumentType.getDouble(c, "longitude"))))))
			.then(Commands.literal("set")
				.then(Commands.argument("dayMinutes", DoubleArgumentType.doubleArg(0, ConfigurableDaysNights.MAX_MINUTES))
					.then(Commands.argument("nightMinutes", DoubleArgumentType.doubleArg(0, ConfigurableDaysNights.MAX_MINUTES))
						.executes(DayLengthCommand::set)))));
	}

	private static int query(CommandContext<CommandSourceStack> c) {
		c.getSource().sendSuccess(() -> Component.literal(summary()), false);
		return 1;
	}

	private static int preset(CommandContext<CommandSourceStack> c) {
		String name = StringArgumentType.getString(c, "name").toLowerCase(Locale.ROOT);
		double[] values = ConfigurableDaysNights.PRESETS.get(name);
		if (!ConfigurableDaysNights.PRESETS.containsKey(name)) {
			c.getSource().sendFailure(Component.literal("Unknown preset \"" + name + "\". Valid: "
				+ String.join(", ", ConfigurableDaysNights.PRESETS.keySet())));
			return 0;
		}
		// "custom" and "real_time" keep the numbers already in the file; other presets store their own numbers too.
		double day = values != null ? values[0] : ConfigurableDaysNights.dayMinutes();
		double night = values != null ? values[1] : ConfigurableDaysNights.nightMinutes();
		return save(c.getSource(), name, day, night);
	}

	private static int set(CommandContext<CommandSourceStack> c) {
		double day = DoubleArgumentType.getDouble(c, "dayMinutes");
		double night = DoubleArgumentType.getDouble(c, "nightMinutes");
		for (String error : new String[] {ConfigurableDaysNights.validateMinutes(day), ConfigurableDaysNights.validateMinutes(night)}) {
			if (error != null) {
				c.getSource().sendFailure(Component.literal("Minutes " + error));
				return 0;
			}
		}
		return save(c.getSource(), "custom", day, night);
	}

	/** Setting a location turns real time on. Clearing it keeps the preset and goes back to the time zone's city. */
	private static int location(CommandSourceStack source, double latitude, double longitude) {
		String preset = Double.isNaN(latitude) ? ConfigurableDaysNights.preset() : ConfigurableDaysNights.REAL_TIME;
		try {
			ConfigurableDaysNights.saveLocation(preset, latitude, longitude);
		} catch (IOException e) {
			source.sendFailure(Component.literal("Could not write the config file: " + e.getMessage()));
			return 0;
		}
		source.sendSuccess(() -> Component.literal(summary()), true);
		return 1;
	}

	private static int save(CommandSourceStack source, String preset, double day, double night) {
		try {
			ConfigurableDaysNights.save(preset, day, night);
		} catch (IOException e) {
			source.sendFailure(Component.literal("Could not write the config file: " + e.getMessage()));
			return 0;
		}
		source.sendSuccess(() -> Component.literal(summary()), true);
		return 1;
	}

	private static String summary() {
		if (ConfigurableDaysNights.isRealTime()) {
			return "Following the real clock: " + ConfigurableDaysNights.realTimeSummary()
				+ (ConfigurableDaysNights.hasLocation() && !ConfigurableDaysNights.locationFromTimeZone() ? ""
					: ". For exact times, use /daylength location <latitude> <longitude>");
		}
		return "Day: " + ConfigurableDaysNights.describe(ConfigurableDaysNights.dayMinutes())
			+ ", night: " + ConfigurableDaysNights.describe(ConfigurableDaysNights.nightMinutes())
			+ " (preset " + ConfigurableDaysNights.preset() + ")";
	}
}
