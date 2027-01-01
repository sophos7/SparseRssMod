package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;

public class PdfCacheDecisionTest {

	@Test
	public void keepsCacheAfterOutOfMemory() {
		assertFalse(PdfCacheDecision.shouldDeleteAfterFailure(new OutOfMemoryError(), true, 1, null));
		assertFalse(PdfCacheDecision.shouldDeleteAfterFailure(new RuntimeException(new OutOfMemoryError()),
				true, 1, null));
	}

	@Test
	public void deletesOnlyForConfirmedUnreadablePdf() {
		assertTrue(PdfCacheDecision.shouldDeleteAfterFailure(new IOException("bad pdf"), true, -1,
				new IOException("cannot open")));
		assertTrue(PdfCacheDecision.shouldDeleteAfterFailure(new RuntimeException("render"), true, 0, null));
	}

	@Test
	public void doesNotDeleteWhenFileMissingAtCheckTime() {
		assertFalse(PdfCacheDecision.shouldDeleteAfterFailure(new IOException("empty"), false, -1, null));
		assertFalse(PdfCacheDecision.shouldDeleteAfterFailure(new RuntimeException("render"), false, 0, null));
	}

	@Test
	public void keepsCacheAfterUnexpectedRuntimeFailure() {
		assertFalse(PdfCacheDecision.shouldDeleteAfterFailure(new IllegalStateException("busy"), true, 3, null));
		assertFalse(PdfCacheDecision.shouldDeleteAfterFailure(new RuntimeException("render"), true, -1,
				new IllegalStateException("renderer")));
	}

	@Test
	public void keepsReadableCacheAfterTransientRenderError() {
		assertFalse(PdfCacheDecision.shouldDeleteAfterFailure(new RuntimeException("draw"), true, 4, null));
	}

	@Test
	public void deletesConfirmedUnreadableCacheEvenWhenPageIsGone() {
		assertTrue(PdfCacheDecision.shouldDeleteCachedPdf(true));
		assertFalse(PdfCacheDecision.shouldDeleteCachedPdf(false));
	}

	@Test
	public void showsErrorUiOnlyWhileLoadIsCurrent() {
		assertTrue(PdfCacheDecision.shouldShowErrorUi(true));
		assertFalse(PdfCacheDecision.shouldShowErrorUi(false));
	}
}
