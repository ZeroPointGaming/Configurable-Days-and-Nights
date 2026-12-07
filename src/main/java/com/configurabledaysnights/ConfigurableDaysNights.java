package com.configurabledaysnights;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loads config/configurabledaysnights.json and turns it into two clock rates.
 *
 * A day cycle is 24000 clock ticks: day 0..12000, night 12000..24000.
 * At rate 1 each half lasts 10 real minutes, so a half lasting M minutes needs rate 10 / M.
 */
@Mod(ConfigurableDaysNights.MOD_ID)
public class ConfigurableDaysNights {
	public static final String MOD_ID = "configurabledaysnights";
	public static final Logger LOGGER = LoggerFactory.getLogger("Configurable Days and Nights");

	/** The slowest and fastest clock speeds, the same as in the Fabric version. */
	public static final float MIN_RATE = 0.00001F;
	public static final float MAX_RATE = 1000.0F;
	public static final double MIN_MINUTES = 0.01;
	public static final double MAX_MINUTES = 100000.0;

	public static final String DEFAULT_PRESET = "custom";
	public static final double DEFAULT_DAY_MINUTES = 40.0;
	public static final double DEFAULT_NIGHT_MINUTES = 10.0;

	/** Preset name to {day minutes, night minutes}. 0 means "never ends". */
	public static final Map<String, double[]> PRESETS = new LinkedHashMap<>();

	static {
		PRESETS.put("vanilla", new double[] {10, 10});
		PRESETS.put("longer_days", new double[] {40, 10});
		PRESETS.put("long_both", new double[] {40, 40});
		PRESETS.put("short_nights", new double[] {20, 5});
		PRESETS.put("long_nights", new double[] {10, 40});
		PRESETS.put("endless_day", new double[] {0, 10});
		PRESETS.put("endless_night", new double[] {10, 0});
		PRESETS.put("custom", null);
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static String preset = DEFAULT_PRESET;
	private static double dayMinutes = DEFAULT_DAY_MINUTES;
	private static double nightMinutes = DEFAULT_NIGHT_MINUTES;
	private static float dayRate = rateFor(DEFAULT_DAY_MINUTES);
	private static float nightRate = rateFor(DEFAULT_NIGHT_MINUTES);

	private static FileTime lastModified;

	public ConfigurableDaysNights() {
		load();
		NeoForge.EVENT_BUS.addListener(DayNightClock::onServerTick);
		NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> DayLengthCommand.register(event.getDispatcher()));
	}

	public static Path configPath() {
		return FMLPaths.CONFIGDIR.get().resolve(MOD_ID + ".json");
	}

	public static float dayRate() {
		return dayRate;
	}

	public static float nightRate() {
		return nightRate;
	}

	public static String preset() {
		return preset;
	}

	public static double dayMinutes() {
		return dayMinutes;
	}

	public static double nightMinutes() {
		return nightMinutes;
	}

	/** Called every 100 server ticks: reloads the file if it changed on disk. */
	public static void checkReload() {
		Path path = configPath();
		try {
			if (!Files.exists(path)) {
				load();
				return;
			}
			FileTime modified = Files.getLastModifiedTime(path);
			if (!modified.equals(lastModified)) {
				load();
			}
		} catch (IOException e) {
			LOGGER.warn("Configurable Days and Nights: could not check {}: {}", path, e.toString());
		}
	}

	/** Reads the config file (creating it with defaults if missing) and applies it. Never throws. */
	public static synchronized void load() {
		Path path = configPath();
		try {
			if (!Files.exists(path)) {
				write(DEFAULT_PRESET, DEFAULT_DAY_MINUTES, DEFAULT_NIGHT_MINUTES);
				LOGGER.info("Configurable Days and Nights: created {} with defaults", path);
			}
			lastModified = Files.getLastModifiedTime(path);
			String text = Files.readString(path, StandardCharsets.UTF_8);
			apply(parse(text));
		} catch (Exception e) {
			LOGGER.warn("Configurable Days and Nights: could not read {} ({}). Using defaults: day {} min, night {} min.",
				path, String.valueOf(e.getMessage()).replaceAll("\\s*[\\r\\n]+\\s*", " "), format(DEFAULT_DAY_MINUTES), format(DEFAULT_NIGHT_MINUTES));
			apply(new Settings(DEFAULT_PRESET, DEFAULT_DAY_MINUTES, DEFAULT_NIGHT_MINUTES));
		}
	}

	/** Writes new settings to the file and applies them at once (used by /daylength). */
	public static synchronized void save(String newPreset, double newDay, double newNight) throws IOException {
		write(newPreset, newDay, newNight);
		load();
	}

	private record Settings(String preset, double dayMinutes, double nightMinutes) {
	}

	private static Settings parse(String text) {
		JsonElement root = JsonParser.parseString(text);
		if (!root.isJsonObject()) {
			throw new IllegalArgumentException("the file must contain a JSON object");
		}
		JsonObject json = root.getAsJsonObject();

		String name = json.has("preset") ? json.get("preset").getAsString().trim().toLowerCase(Locale.ROOT) : DEFAULT_PRESET;
		if (!PRESETS.containsKey(name)) {
			throw new IllegalArgumentException("unknown preset \"" + name + "\" (valid: " + String.join(", ", PRESETS.keySet()) + ")");
		}
		double[] values = PRESETS.get(name);
		if (values != null) {
			return new Settings(name, values[0], values[1]);
		}
		double day = json.has("dayMinutes") ? json.get("dayMinutes").getAsDouble() : DEFAULT_DAY_MINUTES;
		double night = json.has("nightMinutes") ? json.get("nightMinutes").getAsDouble() : DEFAULT_NIGHT_MINUTES;
		String error = validateMinutes(day);
		if (error != null) {
			throw new IllegalArgumentException("dayMinutes " + error);
		}
		error = validateMinutes(night);
		if (error != null) {
			throw new IllegalArgumentException("nightMinutes " + error);
		}
		return new Settings(name, day, night);
	}

	/** Returns null if the value is fine, otherwise what is wrong with it. */
	public static String validateMinutes(double minutes) {
		if (minutes == 0) {
			return null;
		}
		if (!Double.isFinite(minutes) || minutes < MIN_MINUTES || minutes > MAX_MINUTES) {
			return "must be 0 (never ends) or between " + format(MIN_MINUTES) + " and " + format(MAX_MINUTES) + ", got " + minutes;
		}
		return null;
	}

	private static void apply(Settings settings) {
		preset = settings.preset();
		dayMinutes = settings.dayMinutes();
		nightMinutes = settings.nightMinutes();
		dayRate = rateFor(dayMinutes);
		nightRate = rateFor(nightMinutes);
		LOGGER.info("Configurable Days and Nights: day {}, night {} (preset {}, rates {} / {})",
			describe(dayMinutes), describe(nightMinutes), preset, dayRate, nightRate);
	}

	/**
	 * 0 minutes ("never ends") uses a very slow rate instead of 0:
	 * NeoForge ignores a clock speed of 0. At 0.00001 half a day takes about two years.
	 */
	public static float rateFor(double minutes) {
		if (minutes <= 0) {
			return MIN_RATE;
		}
		double rate = 10.0 / minutes;
		return (float) Math.max(MIN_RATE, Math.min(MAX_RATE, rate));
	}

	private static void write(String newPreset, double newDay, double newNight) throws IOException {
		JsonObject json = new JsonObject();
		json.addProperty("preset", newPreset);
		json.addProperty("dayMinutes", asNumber(newDay));
		json.addProperty("nightMinutes", asNumber(newNight));
		json.addProperty("_presets", String.join(", ", PRESETS.keySet()));
		json.addProperty("_help", "A preset other than custom overrides the two numbers. 0 minutes means never ends.");
		Path path = configPath();
		Files.createDirectories(path.getParent());
		Files.writeString(path, GSON.toJson(json) + System.lineSeparator(), StandardCharsets.UTF_8);
	}

	private static Number asNumber(double value) {
		return value == Math.rint(value) && Math.abs(value) < 1e15 ? (Number) (long) value : (Number) value;
	}

	public static String describe(double minutes) {
		return minutes == 0 ? "never ends" : format(minutes) + " min";
	}

	public static String format(double value) {
		if (value == Math.rint(value) && Math.abs(value) < 1e15) {
			return Long.toString((long) value);
		}
		return Double.toString(value);
	}
}
