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
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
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

	/**
	 * Follows the real clock: day runs from sunrise to sunset, night from sunset to the next sunrise.
	 * Those are the real sun's times at the latitude and longitude in the file, or if those are blank, at the time zone's
	 * main city. Only a time zone with no city (like UTC) uses the fixed sunrise and sunset.
	 */
	public static final String REAL_TIME = "real_time";
	public static final String DEFAULT_SUNRISE = "06:00";
	public static final String DEFAULT_SUNSET = "18:00";
	private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("H:mm");
	private static final int MINUTES_PER_DAY = 1440;
	private static final long TICKS_PER_DAY = 24000L;
	private static final long NIGHT_START = 12000L;
	/** In real time the clock is only moved when it is further off than this (about 20 real seconds at 12-hour days). */
	private static final long SYNC_TOLERANCE = 5L;

	/** Preset name to {day minutes, night minutes}. 0 means "never ends". null: real_time and custom work out their own. */
	public static final Map<String, double[]> PRESETS = new LinkedHashMap<>();

	static {
		PRESETS.put("vanilla", new double[] {10, 10});
		PRESETS.put("longer_days", new double[] {40, 10});
		PRESETS.put("long_both", new double[] {40, 40});
		PRESETS.put("short_nights", new double[] {20, 5});
		PRESETS.put("long_nights", new double[] {10, 40});
		PRESETS.put("endless_day", new double[] {0, 10});
		PRESETS.put("endless_night", new double[] {10, 0});
		PRESETS.put(REAL_TIME, null);
		PRESETS.put("custom", null);
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static String preset = DEFAULT_PRESET;
	private static double dayMinutes = DEFAULT_DAY_MINUTES;
	private static double nightMinutes = DEFAULT_NIGHT_MINUTES;
	private static float dayRate = rateFor(DEFAULT_DAY_MINUTES);
	private static float nightRate = rateFor(DEFAULT_NIGHT_MINUTES);
	private static String sunrise = DEFAULT_SUNRISE;
	private static String sunset = DEFAULT_SUNSET;
	/** Blank means the computer's own time zone. */
	private static String timeZone = "";
	private static int sunriseMinute = clockMinute(DEFAULT_SUNRISE);
	private static int sunsetMinute = clockMinute(DEFAULT_SUNSET);
	private static ZoneId zone = ZoneId.systemDefault();
	/** NaN when not set. North and east are positive. */
	private static double latitude = Double.NaN;
	private static double longitude = Double.NaN;
	/** Where real_time puts the sun: the location in the file, or else the time zone's city. NaN if neither. */
	private static double sunLatitude = Double.NaN;
	private static double sunLongitude = Double.NaN;
	private static RealClock.Position position;
	private static long positionTime;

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

	public static boolean isRealTime() {
		return REAL_TIME.equals(preset);
	}

	public static String sunrise() {
		return sunrise;
	}

	public static String sunset() {
		return sunset;
	}

	/** True when real_time follows the real sun, from the file's location or the time zone. */
	public static boolean hasLocation() {
		return !Double.isNaN(sunLatitude);
	}

	/** True when the location is a guess from the time zone, not numbers the player set. */
	public static boolean locationFromTimeZone() {
		return hasLocation() && Double.isNaN(latitude);
	}

	public static double sunLatitude() {
		return sunLatitude;
	}

	public static double sunLongitude() {
		return sunLongitude;
	}

	public static double latitude() {
		return latitude;
	}

	public static double longitude() {
		return longitude;
	}

	/** Where the clock should be for the real time, worked out at most once a second. */
	private static synchronized RealClock.Position position() {
		long now = System.currentTimeMillis();
		if (position == null || now - positionTime >= 1000L || now < positionTime) {
			position = RealClock.at(Instant.ofEpochMilli(now), sunLatitude, sunLongitude, sunriseMinute, sunsetMinute, zone);
			positionTime = now;
		}
		return position;
	}

	/** The clock speed for a time of day: the config's two rates, or in real time the speed that keeps up with the sun. */
	public static float rateAt(long timeOfDay) {
		if (isRealTime()) {
			return Math.max(MIN_RATE, Math.min(MAX_RATE, position().rate()));
		}
		return timeOfDay < NIGHT_START ? dayRate : nightRate;
	}

	/**
	 * The clock's total ticks moved to the real time, or the same value if it is already close.
	 * It moves to the nearest matching time, so sleeping or /time set is undone without skipping a day.
	 */
	public static long realTimeTicks(long totalTicks) {
		long current = Math.floorMod(totalTicks, TICKS_PER_DAY);
		long ahead = Math.floorMod(position().timeOfDay() - current, TICKS_PER_DAY);
		if (ahead <= SYNC_TOLERANCE || ahead >= TICKS_PER_DAY - SYNC_TOLERANCE) {
			return totalTicks;
		}
		long back = TICKS_PER_DAY - ahead;
		// Go back only if that's nearer and doesn't go below 0 (a new world starts at 0), otherwise forward.
		return ahead > TICKS_PER_DAY / 2 && totalTicks >= back ? totalTicks - back : totalTicks + ahead;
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
			apply(new Settings(DEFAULT_PRESET, DEFAULT_DAY_MINUTES, DEFAULT_NIGHT_MINUTES, DEFAULT_SUNRISE, DEFAULT_SUNSET, "", Double.NaN, Double.NaN));
		}
	}

	/** Writes new settings to the file and applies them at once (used by /daylength). */
	public static synchronized void save(String newPreset, double newDay, double newNight) throws IOException {
		write(newPreset, newDay, newNight);
		load();
	}

	/** Saves a location for real_time (NaN for none) along with the other settings. */
	public static synchronized void saveLocation(String newPreset, double newLatitude, double newLongitude) throws IOException {
		latitude = newLatitude;
		longitude = newLongitude;
		write(newPreset, dayMinutes, nightMinutes);
		load();
	}

	private record Settings(String preset, double dayMinutes, double nightMinutes, String sunrise, String sunset, String timeZone,
		double latitude, double longitude) {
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
		String rise = json.has("sunrise") ? json.get("sunrise").getAsString().trim() : DEFAULT_SUNRISE;
		String set = json.has("sunset") ? json.get("sunset").getAsString().trim() : DEFAULT_SUNSET;
		String zoneName = json.has("timeZone") ? json.get("timeZone").getAsString().trim() : "";
		double lat = coordinate(json, "latitude");
		double lon = coordinate(json, "longitude");
		if (REAL_TIME.equals(name)) {
			return realTimeSettings(rise, set, zoneName, lat, lon);
		}
		double[] values = PRESETS.get(name);
		if (values != null) {
			return new Settings(name, values[0], values[1], rise, set, zoneName, lat, lon);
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
		return new Settings(name, day, night, rise, set, zoneName, lat, lon);
	}

	private static Settings realTimeSettings(String rise, String set, String zoneName, double lat, double lon) {
		if (Double.isNaN(lat) != Double.isNaN(lon)) {
			throw new IllegalArgumentException("set both latitude and longitude, or leave both blank");
		}
		if (!Double.isNaN(lat) && (lat < -90 || lat > 90)) {
			throw new IllegalArgumentException("latitude must be between -90 and 90, got " + lat);
		}
		if (!Double.isNaN(lon) && (lon < -180 || lon > 180)) {
			throw new IllegalArgumentException("longitude must be between -180 and 180, got " + lon);
		}
		ZoneId settingsZone = zoneFor(zoneName);
		if (settingsZone == null) {
			throw new IllegalArgumentException("unknown timeZone \"" + zoneName + "\" (use a name like America/Chicago, or leave it blank)");
		}
		double[] sunAt = sunLocation(lat, lon, settingsZone);
		double day;
		if (sunAt != null) {
			// Only for /daylength query and the log: the clock itself follows the sun minute by minute.
			RealClock.SunTimes sun = RealClock.today(Instant.now(), sunAt[0], sunAt[1]);
			day = sun.sunrise() != null ? Duration.between(sun.sunrise(), sun.sunset()).toSeconds() / 60.0 : sun.sunUpAllDay() ? MINUTES_PER_DAY : 0;
		} else {
			int riseMinute = clockMinute(rise);
			int setMinute = clockMinute(set);
			if (riseMinute < 0) {
				throw new IllegalArgumentException("sunrise must be a 24-hour time like 06:30, got \"" + rise + "\"");
			}
			if (setMinute < 0) {
				throw new IllegalArgumentException("sunset must be a 24-hour time like 19:45, got \"" + set + "\"");
			}
			if (riseMinute == setMinute) {
				throw new IllegalArgumentException("sunrise and sunset can't be the same time");
			}
			day = Math.floorMod(setMinute - riseMinute, MINUTES_PER_DAY);
		}
		return new Settings(REAL_TIME, Math.round(day), MINUTES_PER_DAY - Math.round(day), rise, set, zoneName, lat, lon);
	}

	/** The location in the file, or else the time zone's main city, or null if there is neither. */
	private static double[] sunLocation(double lat, double lon, ZoneId zoneId) {
		if (!Double.isNaN(lat) && !Double.isNaN(lon)) {
			return new double[] {lat, lon};
		}
		return TimeZoneLocations.find(zoneId);
	}

	/** A latitude or longitude from the file: a number, or blank/missing for none (NaN). */
	private static double coordinate(JsonObject json, String key) {
		if (!json.has(key) || json.get(key).isJsonNull()) {
			return Double.NaN;
		}
		String text = json.get(key).getAsString().trim();
		if (text.isEmpty()) {
			return Double.NaN;
		}
		try {
			double value = Double.parseDouble(text);
			if (!Double.isFinite(value)) {
				throw new NumberFormatException();
			}
			return value;
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException(key + " must be a number like 40.71 (or blank), got \"" + text + "\"");
		}
	}

	/** Minutes after midnight for a time like 6:30 or 18:00, or -1 if it isn't one. */
	private static int clockMinute(String text) {
		try {
			LocalTime time = LocalTime.parse(text, CLOCK_FORMAT);
			return time.getHour() * 60 + time.getMinute();
		} catch (DateTimeParseException e) {
			return -1;
		}
	}

	/** The time zone for a name, the computer's own for a blank name, or null if the name is unknown. */
	private static ZoneId zoneFor(String name) {
		if (name.isEmpty()) {
			return ZoneId.systemDefault();
		}
		try {
			return ZoneId.of(name);
		} catch (DateTimeException e) {
			return null;
		}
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
		sunrise = settings.sunrise();
		sunset = settings.sunset();
		timeZone = settings.timeZone();
		latitude = settings.latitude();
		longitude = settings.longitude();
		position = null;
		// Only real_time checks these, so other presets keep whatever is in the file and fall back quietly.
		int riseMinute = clockMinute(sunrise);
		int setMinute = clockMinute(sunset);
		sunriseMinute = riseMinute >= 0 ? riseMinute : clockMinute(DEFAULT_SUNRISE);
		sunsetMinute = setMinute >= 0 && setMinute != sunriseMinute ? setMinute : clockMinute(DEFAULT_SUNSET);
		ZoneId found = zoneFor(timeZone);
		zone = found != null ? found : ZoneId.systemDefault();
		double[] sunAt = sunLocation(latitude, longitude, zone);
		sunLatitude = sunAt != null ? sunAt[0] : Double.NaN;
		sunLongitude = sunAt != null ? sunAt[1] : Double.NaN;
		dayRate = rateFor(dayMinutes);
		nightRate = rateFor(nightMinutes);
		LOGGER.info("Configurable Days and Nights: day {}, night {} (preset {}, rates {} / {})",
			describe(dayMinutes), describe(nightMinutes), preset, dayRate, nightRate);
		if (isRealTime()) {
			LOGGER.info("Configurable Days and Nights: following the real clock, {}", realTimeSummary());
		}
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
		json.addProperty("sunrise", sunrise);
		json.addProperty("sunset", sunset);
		json.addProperty("timeZone", timeZone);
		if (Double.isNaN(latitude) || Double.isNaN(longitude)) {
			json.addProperty("latitude", "");
			json.addProperty("longitude", "");
		} else {
			json.addProperty("latitude", latitude);
			json.addProperty("longitude", longitude);
		}
		json.addProperty("_presets", String.join(", ", PRESETS.keySet()));
		json.addProperty("_help", "A preset other than custom overrides the two numbers. 0 minutes means never ends.");
		json.addProperty("_realTimeHelp", "real_time follows the real sun. With latitude and longitude blank it uses your time zone's main city; "
			+ "set them (north and east are positive) for exact times. Leave timeZone blank for the computer's, or use a name like "
			+ "America/New_York. sunrise and sunset (24-hour) are only used for a time zone with no city, like UTC.");
		Path path = configPath();
		Files.createDirectories(path.getParent());
		Files.writeString(path, GSON.toJson(json) + System.lineSeparator(), StandardCharsets.UTF_8);
	}

	private static Number asNumber(double value) {
		return value == Math.rint(value) && Math.abs(value) < 1e15 ? (Number) (long) value : (Number) value;
	}

	/** For example: the sun at 40.71, -74.01: sunrise 07:08, sunset 16:28 today (America/New_York) */
	public static String realTimeSummary() {
		String zoneText = timeZone.isEmpty() ? "computer's time zone, " + zone.getId() : zone.getId();
		if (hasLocation()) {
			RealClock.SunTimes sun = RealClock.today(Instant.now(), sunLatitude, sunLongitude);
			String times = sun.sunrise() != null
				? "sunrise " + clockText(sun.sunrise()) + ", sunset " + clockText(sun.sunset()) + " today"
				: sun.sunUpAllDay() ? "the sun doesn't set today" : "the sun doesn't rise today";
			String where = locationFromTimeZone()
				? "the sun at " + zone.getId() + "'s city, " + coordinates()
				: "the sun at " + coordinates();
			return where + ": " + times + " (" + zoneText + ")";
		}
		return "fixed times, sunrise " + LocalTime.of(sunriseMinute / 60, sunriseMinute % 60)
			+ ", sunset " + LocalTime.of(sunsetMinute / 60, sunsetMinute % 60) + " (" + zoneText + " has no city to follow)";
	}

	/** For example: 40.71, -74.01 */
	public static String coordinates() {
		return String.format(Locale.ROOT, "%.2f, %.2f", sunLatitude, sunLongitude);
	}

	private static String clockText(Instant time) {
		return LocalTime.ofInstant(time, zone).format(DateTimeFormatter.ofPattern("HH:mm"));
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
