package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class FeedRefreshGuardTest {

	@Test
	public void overlappingRefreshRunsDoNotOverlap() throws Exception {
		final AtomicInteger inFlight = new AtomicInteger();
		final AtomicInteger maxInFlight = new AtomicInteger();
		final CountDownLatch firstInside = new CountDownLatch(1);
		final CountDownLatch releaseFirst = new CountDownLatch(1);
		final CountDownLatch secondFinished = new CountDownLatch(1);

		Thread first = new Thread(new Runnable() {
			@Override
			public void run() {
				FeedRefreshGuard.runExclusive(new Runnable() {
					@Override
					public void run() {
						int now = inFlight.incrementAndGet();
						maxInFlight.accumulateAndGet(now, Math::max);
						firstInside.countDown();
						try {
							releaseFirst.await(2, TimeUnit.SECONDS);
						} catch (InterruptedException e) {
							Thread.currentThread().interrupt();
						}
						inFlight.decrementAndGet();
					}
				});
			}
		});
		first.start();
		assertTrue(firstInside.await(2, TimeUnit.SECONDS));

		Thread second = new Thread(new Runnable() {
			@Override
			public void run() {
				FeedRefreshGuard.runExclusive(new Runnable() {
					@Override
					public void run() {
						int now = inFlight.incrementAndGet();
						maxInFlight.accumulateAndGet(now, Math::max);
						inFlight.decrementAndGet();
					}
				});
				secondFinished.countDown();
			}
		});
		second.start();
		secondFinished.await(300, TimeUnit.MILLISECONDS);
		releaseFirst.countDown();
		first.join(2000);
		second.join(2000);

		assertEquals(1, maxInFlight.get());
	}
}
