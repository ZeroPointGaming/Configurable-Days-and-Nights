package com.configurabledaysnights;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Works out where the overworld clock should be for the real time right now.
 *
 * Day (clock 0..12000) runs from a sunrise to the next sunset, night (12000..24000) from that sunset to the next sunrise.
 * With a location, sunrise and sunset come from the real sun, so they change through the year and are
 * the right way round in either hemisphere. Without one, the same fixed times are used every day.
 *
 * The sun times use the sunrise equation (the one NOAA's calculator is based on), good to about a minute
 * away from the poles. It needs no internet and no time zone: it works in UTC from the longitude.
 */
public final class RealClock {
	private static final long NIGHT_START = 12000L;
	private static final long NOON = 6000L;
	private static final long MIDNIGHT = 18000L;
	/** Days looked at on each side of today, so a night between two polar days is still found. */
	private static final int SEARCH_DAYS = 2;

	private RealClock() {
	}

	/**
	 * Where the clock should be and how fast it should run (clock ticks per game tick) to keep up with the sun.
	 * A rate of 0 means the sun stays up or down for days, so the clock should hold still.
	 */
	public record Position(long timeOfDay, float rate) {
	}

	/** One day's sunrise and sunset. Both are null when the sun stays up (sunUpAllDay) or down all day. */
	public record SunTimes(Instant sunrise, Instant sunset, boolean sunUpAllDay) {
	}

	private record Event(Instant time, boolean sunrise) {
	}

	public static Position at(Instant now, double latitude, double longitude, int sunriseMinute, int sunsetMinute, ZoneId zone) {
		boolean located = !Double.isNaN(latitude) && !Double.isNaN(longitude);
		LocalDate today = located ? solarDate(now, longitude) : LocalDate.ofInstant(now, zone);
		List<Event> events = new ArrayList<>();
		boolean sunUpToday = false;
		for (int offset = -SEARCH_DAYS; offset <= SEARCH_DAYS; offset++) {
			LocalDate date = today.plusDays(offset);
			SunTimes sun = located ? sunTimes(date, latitude, longitude) : fixedTimes(date, sunriseMinute, sunsetMinute, zone);
			if (offset == 0) {
				sunUpToday = sun.sunUpAllDay();
			}
			if (sun.sunrise() != null) {
				events.add(new Event(sun.sunrise(), true));
			}
			if (sun.sunset() != null) {
				events.add(new Event(sun.sunset(), false));
			}
		}
		events.sort(Comparator.comparing(Event::time));

		Event previous = null;
		Event next = null;
		for (Event event : events) {
			if (event.time().isAfter(now)) {
				next = event;
				break;
			}
			previous = event;
		}
		if (previous != null && next != null && previous.sunrise() != next.sunrise()) {
			long length = Duration.between(previous.time(), next.time()).toMillis();
			double fraction = (double) Duration.between(previous.time(), now).toMillis() / length;
			long start = previous.sunrise() ? 0L : NIGHT_START;
			long ticks = Math.min(start + (long) (fraction * NIGHT_START), start + NIGHT_START - 1);
			// 12000 clock ticks spread over the real length of this day or night, at 20 game ticks a second.
			float rate = (float) (NIGHT_START / (length / 1000.0 * 20.0));
			return new Position(ticks, rate);
		}
		// Midnight sun or polar night: hold the sun at noon or the moon at midnight until it changes.
		boolean sunUp = next != null ? !next.sunrise() : previous != null ? previous.sunrise() : sunUpToday;
		return new Position(sunUp ? NOON : MIDNIGHT, 0F);
	}

	/** Today's sunrise and sunset at a location. */
	public static SunTimes today(Instant now, double latitude, double longitude) {
		return sunTimes(solarDate(now, longitude), latitude, longitude);
	}

	/** The date at the location by the sun, so "today" doesn't flip over at UTC midnight. */
	private static LocalDate solarDate(Instant now, double longitude) {
		return LocalDate.ofInstant(now.plusSeconds((long) (longitude / 15.0 * 3600.0)), ZoneOffset.UTC);
	}

	private static SunTimes fixedTimes(LocalDate date, int sunriseMinute, int sunsetMinute, ZoneId zone) {
		Instant sunrise = ZonedDateTime.of(date, LocalTime.of(sunriseMinute / 60, sunriseMinute % 60), zone).toInstant();
		LocalDate sunsetDate = sunsetMinute > sunriseMinute ? date : date.plusDays(1);
		Instant sunset = ZonedDateTime.of(sunsetDate, LocalTime.of(sunsetMinute / 60, sunsetMinute % 60), zone).toInstant();
		return new SunTimes(sunrise, sunset, false);
	}

	/** Latitude: north is positive. Longitude: east is positive. */
	public static SunTimes sunTimes(LocalDate date, double latitude, double longitude) {
		// Days since noon on 1 January 2000, shifted to local solar noon.
		double days = date.toEpochDay() - 10957 - longitude / 360.0;
		double anomaly = Math.toRadians(normalize(357.5291 + 0.98560028 * days));
		double center = 1.9148 * Math.sin(anomaly) + 0.02 * Math.sin(2 * anomaly) + 0.0003 * Math.sin(3 * anomaly);
		double eclipticLongitude = Math.toRadians(normalize(Math.toDegrees(anomaly) + center + 180.0 + 102.9372));
		double solarNoon = 2451545.0 + days + 0.0053 * Math.sin(anomaly) - 0.0069 * Math.sin(2 * eclipticLongitude);
		double sinDeclination = Math.sin(eclipticLongitude) * Math.sin(Math.toRadians(23.4397));
		double cosDeclination = Math.cos(Math.asin(sinDeclination));
		double lat = Math.toRadians(Math.max(-89.99, Math.min(89.99, latitude)));
		// -0.833 degrees: the sun's edge touching the horizon, with the air bending its light.
		double cosHourAngle = (Math.sin(Math.toRadians(-0.833)) - Math.sin(lat) * sinDeclination) / (Math.cos(lat) * cosDeclination);
		if (cosHourAngle > 1) {
			return new SunTimes(null, null, false);
		}
		if (cosHourAngle < -1) {
			return new SunTimes(null, null, true);
		}
		double halfDay = Math.toDegrees(Math.acos(cosHourAngle)) / 360.0;
		return new SunTimes(fromJulian(solarNoon - halfDay), fromJulian(solarNoon + halfDay), false);
	}

	private static double normalize(double degrees) {
		double result = degrees % 360.0;
		return result < 0 ? result + 360.0 : result;
	}

	private static Instant fromJulian(double julianDay) {
		return Instant.ofEpochMilli(Math.round((julianDay - 2440587.5) * 86400000.0));
	}
}
