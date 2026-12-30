package de.bernd.shandschuh.sparserss.util;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FeedRefreshScheduleTest {

	@Test
	public void enforcesMinimumInterval() {
		long interval = FeedRefreshSchedule.parseIntervalMs("60000", "3600000");
		assertTrue(interval >= FeedRefreshSchedule.MIN_INTERVAL_MS);
	}

	@Test
	public void overdueWhenNeverRun() {
		assertTrue(FeedRefreshSchedule.isOverdue(0, 900_000L, 1_000_000L));
	}

	@Test
	public void notOverdueWithinInterval() {
		assertFalse(FeedRefreshSchedule.isOverdue(1_000_000L, 900_000L, 1_500_000L));
	}

	@Test
	public void overdueAtIntervalBoundary() {
		assertTrue(FeedRefreshSchedule.isOverdue(1_000L, 900_000L, 901_000L));
	}
}
