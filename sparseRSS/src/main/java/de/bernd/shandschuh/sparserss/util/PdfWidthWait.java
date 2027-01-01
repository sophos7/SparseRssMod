package de.bernd.shandschuh.sparserss.util;

public final class PdfWidthWait {

	private PdfWidthWait() {
	}

	/**
	 * Start measurement only while the width wait is still active, the load is
	 * current, and the laid-out width is positive.
	 */
	public static boolean shouldStartMeasure(boolean waitListenerActive, boolean currentLoad,
			int pagesWidth) {
		return waitListenerActive && currentLoad && pagesWidth > 0;
	}

	/**
	 * Refuse a second measure for the same generation once measurement has
	 * started or placeholders already exist.
	 */
	public static boolean shouldBeginMeasure(boolean measureStarted, boolean placeholdersReady) {
		return !measureStarted && !placeholdersReady;
	}

	/**
	 * After layout settles, fall back only if the wait is still active and the
	 * load is current.
	 */
	public static boolean shouldFallbackAfterTimeout(boolean waitListenerActive, boolean currentLoad) {
		return waitListenerActive && currentLoad;
	}

	/**
	 * A stale callback may clear the wait only when it still owns the current
	 * wait generation.
	 */
	public static boolean shouldClearStaleWait(boolean waitListenerActive, boolean currentLoad,
			int callbackGeneration, int waitGeneration) {
		return waitListenerActive && !currentLoad && callbackGeneration == waitGeneration;
	}

	/**
	 * After a fallback measure, remeasure as soon as the laid-out width is
	 * positive and differs from the width that was used.
	 */
	public static boolean shouldRemeasureWhenWidthReady(boolean currentLoad, int pagesWidth,
			int measuredWidth) {
		return currentLoad && pagesWidth > 0 && pagesWidth != measuredWidth;
	}
}
