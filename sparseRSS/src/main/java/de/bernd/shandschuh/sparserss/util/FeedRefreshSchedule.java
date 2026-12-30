package de.bernd.shandschuh.sparserss.util;

/**
 * Interval and overdue checks for {@link de.bernd.shandschuh.sparserss.service.RssJobService} scheduling.
 */
public final class FeedRefreshSchedule {

	public static final long MIN_INTERVAL_MS = 900_000L;

	private FeedRefreshSchedule() {
	}

	public static long parseIntervalMs(String intervalPreference, String defaultMs) {
		try {
			return Math.max(MIN_INTERVAL_MS, Long.parseLong(intervalPreference));
		} catch (Exception ignored) {
			try {
				return Math.max(MIN_INTERVAL_MS, Long.parseLong(defaultMs));
			} catch (Exception ignored2) {
				return MIN_INTERVAL_MS;
			}
		}
	}

	/**
	 * @param lastRefreshMs {@link de.bernd.shandschuh.sparserss.Strings#PREFERENCE_LASTSCHEDULEDREFRESH}; 0 means never completed a run.
	 */
	public static boolean isOverdue(long lastRefreshMs, long intervalMs, long nowMs) {
		if (intervalMs <= 0) {
			return false;
		}
		if (lastRefreshMs <= 0) {
			return true;
		}
		return nowMs - lastRefreshMs >= intervalMs;
	}
}
