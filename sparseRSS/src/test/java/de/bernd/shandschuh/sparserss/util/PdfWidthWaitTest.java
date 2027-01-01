package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PdfWidthWaitTest {

	@Test
	public void startsMeasureOnlyWhileWaitIsActive() {
		assertTrue(PdfWidthWait.shouldStartMeasure(true, true, 1080));
		assertFalse(PdfWidthWait.shouldStartMeasure(false, true, 1080));
	}

	@Test
	public void doesNotStartWhenWidthIsStillZero() {
		assertFalse(PdfWidthWait.shouldStartMeasure(true, true, 0));
		assertFalse(PdfWidthWait.shouldStartMeasure(true, true, -1));
	}

	@Test
	public void doesNotStartWhenLoadIsStale() {
		assertFalse(PdfWidthWait.shouldStartMeasure(true, false, 1080));
	}

	@Test
	public void refusesSecondMeasureStart() {
		assertTrue(PdfWidthWait.shouldBeginMeasure(false, false));
		assertFalse(PdfWidthWait.shouldBeginMeasure(true, false));
		assertFalse(PdfWidthWait.shouldBeginMeasure(false, true));
		assertFalse(PdfWidthWait.shouldBeginMeasure(true, true));
	}

	@Test
	public void fallsBackAfterTimeoutOnlyWhileWaitIsActive() {
		assertTrue(PdfWidthWait.shouldFallbackAfterTimeout(true, true));
		assertFalse(PdfWidthWait.shouldFallbackAfterTimeout(false, true));
		assertFalse(PdfWidthWait.shouldFallbackAfterTimeout(true, false));
	}

	@Test
	public void clearsStaleWaitOnlyWhenCallbackOwnsCurrentWait() {
		assertTrue(PdfWidthWait.shouldClearStaleWait(true, false, 3, 3));
		assertFalse(PdfWidthWait.shouldClearStaleWait(true, false, 3, 4));
		assertFalse(PdfWidthWait.shouldClearStaleWait(true, true, 3, 3));
		assertFalse(PdfWidthWait.shouldClearStaleWait(false, false, 3, 3));
	}

	@Test
	public void remeasuresWhenLaidOutWidthBecomesPositive() {
		assertTrue(PdfWidthWait.shouldRemeasureWhenWidthReady(true, 1080, 720));
		assertFalse(PdfWidthWait.shouldRemeasureWhenWidthReady(true, 0, 720));
		assertFalse(PdfWidthWait.shouldRemeasureWhenWidthReady(true, 720, 720));
		assertFalse(PdfWidthWait.shouldRemeasureWhenWidthReady(false, 1080, 720));
	}
}
