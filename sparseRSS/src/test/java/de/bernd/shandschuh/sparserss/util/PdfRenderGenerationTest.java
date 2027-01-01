package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PdfRenderGenerationTest {

	@Test
	public void appliesBitmapFromCurrentRenderGeneration() {
		assertTrue(PdfRenderGeneration.shouldApply(3, 3, false, true));
	}

	@Test
	public void ignoresBitmapFromOldRenderGeneration() {
		assertFalse(PdfRenderGeneration.shouldApply(2, 3, false, true));
	}

	@Test
	public void ignoresBitmapWhenClosedOrStaleLoad() {
		assertFalse(PdfRenderGeneration.shouldApply(3, 3, true, true));
		assertFalse(PdfRenderGeneration.shouldApply(3, 3, false, false));
	}

	@Test
	public void clearsRenderingFlagOnlyForMatchingGeneration() {
		assertTrue(PdfRenderGeneration.shouldClearRendering(4, 4));
		assertFalse(PdfRenderGeneration.shouldClearRendering(3, 4));
	}
}
