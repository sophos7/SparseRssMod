package de.bernd.shandschuh.sparserss.util;

public final class FeedRefreshGuard {

	private static final Object LOCK = new Object();

	private FeedRefreshGuard() {
	}

	public static void runExclusive(Runnable work) {
		synchronized (LOCK) {
			work.run();
		}
	}
}
