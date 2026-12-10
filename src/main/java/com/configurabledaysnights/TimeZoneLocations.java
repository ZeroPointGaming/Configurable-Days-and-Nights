package com.configurabledaysnights;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Guesses where the player is from their time zone, with no internet: each zone's main city,
 * from the tz database's zone table (public domain), bundled as timezones.tsv.
 * It's usually within a few hundred kilometers, which puts sunrise and sunset within about half an hour.
 */
public final class TimeZoneLocations {
	private static final String TABLE = "/configurabledaysnights/timezones.tsv";
	private static Map<String, double[]> table;
	private static final Map<String, double[]> found = new HashMap<>();

	private TimeZoneLocations() {
	}

	/** {latitude, longitude} of the zone's main city, or null if the zone has none (like UTC). */
	public static synchronized double[] find(ZoneId zone) {
		return found.computeIfAbsent(zone.getId(), id -> lookUp(zone));
	}

	private static double[] lookUp(ZoneId zone) {
		Map<String, double[]> zones = table();
		double[] exact = zones.get(zone.getId());
		if (exact != null) {
			return exact;
		}
		// Old names like US/Eastern or Asia/Calcutta aren't in the table: find a listed zone with the same rules.
		for (Map.Entry<String, double[]> entry : zones.entrySet()) {
			try {
				if (ZoneId.of(entry.getKey()).getRules().equals(zone.getRules())) {
					return entry.getValue();
				}
			} catch (DateTimeException e) {
				// A zone this Java doesn't know: skip it.
			}
		}
		return null;
	}

	private static Map<String, double[]> table() {
		if (table != null) {
			return table;
		}
		Map<String, double[]> zones = new LinkedHashMap<>();
		try (InputStream in = TimeZoneLocations.class.getResourceAsStream(TABLE)) {
			if (in == null) {
				throw new IOException("missing from the jar");
			}
			BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
			String line;
			while ((line = reader.readLine()) != null) {
				if (line.startsWith("#") || line.isBlank()) {
					continue;
				}
				String[] parts = line.split("\t");
				zones.put(parts[0], new double[] {Double.parseDouble(parts[1]), Double.parseDouble(parts[2])});
			}
		} catch (IOException | RuntimeException e) {
			ConfigurableDaysNights.LOGGER.warn("Configurable Days and Nights: could not read the time zone table: {}", e.toString());
		}
		table = zones;
		return table;
	}
}
