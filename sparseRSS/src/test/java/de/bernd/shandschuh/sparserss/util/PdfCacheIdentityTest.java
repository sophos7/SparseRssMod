package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PdfCacheIdentityTest {

	@Test
	public void matchesSameLastModifiedAndLength() {
		assertTrue(PdfCacheIdentity.matchesCheckedFile(true, 1000L, 2048L, true, 1000L, 2048L));
	}

	@Test
	public void rejectsReplacedFileWithDifferentIdentity() {
		assertFalse(PdfCacheIdentity.matchesCheckedFile(true, 1000L, 2048L, true, 2000L, 2048L));
		assertFalse(PdfCacheIdentity.matchesCheckedFile(true, 1000L, 2048L, true, 1000L, 4096L));
	}

	@Test
	public void missingFileAtCheckTimeDoesNotMatchLaterFile() {
		assertFalse(PdfCacheIdentity.matchesCheckedFile(false, 0L, 0L, true, 2000L, 4096L));
		assertFalse(PdfCacheIdentity.matchesCheckedFile(false, 0L, 0L, false, 0L, 0L));
	}

	@Test
	public void deletesOnlyWhenIdentityMatchesAndNoNewerLoad() {
		assertTrue(PdfCacheIdentity.shouldDeleteCheckedFile(true, false, true));
		assertFalse(PdfCacheIdentity.shouldDeleteCheckedFile(true, true, true));
		assertFalse(PdfCacheIdentity.shouldDeleteCheckedFile(true, false, false));
		assertFalse(PdfCacheIdentity.shouldDeleteCheckedFile(false, false, true));
	}

	@Test
	public void skipsDeleteWhenNewerLoadIsInProgress() {
		assertTrue(PdfCacheIdentity.isNewerLoadInProgress(true, 3, 4));
		assertFalse(PdfCacheIdentity.isNewerLoadInProgress(true, 4, 4));
		assertFalse(PdfCacheIdentity.isNewerLoadInProgress(false, 3, 4));
	}
}
