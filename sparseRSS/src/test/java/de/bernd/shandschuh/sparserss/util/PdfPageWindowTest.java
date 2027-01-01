package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PdfPageWindowTest {

	@Test
	public void scalesPageHeightToTargetWidth() {
		assertEquals(200, PdfPageWindow.pageHeight(100, 200, 100));
		assertEquals(100, PdfPageWindow.pageHeight(200, 200, 100));
		assertEquals(1, PdfPageWindow.pageHeight(0, 0, 0));
	}

	@Test
	public void keepsVisiblePagesAndOneNeighbor() {
		assertTrue(PdfPageWindow.shouldKeep(2, 2, 3));
		assertTrue(PdfPageWindow.shouldKeep(1, 2, 3));
		assertTrue(PdfPageWindow.shouldKeep(4, 2, 3));
		assertFalse(PdfPageWindow.shouldKeep(0, 2, 3));
		assertFalse(PdfPageWindow.shouldKeep(5, 2, 3));
	}

	@Test
	public void keepsFirstPageWindow() {
		assertTrue(PdfPageWindow.shouldKeep(0, 0, 0));
		assertTrue(PdfPageWindow.shouldKeep(1, 0, 0));
		assertFalse(PdfPageWindow.shouldKeep(2, 0, 0));
	}

	@Test
	public void neverKeepsNegativePageIndex() {
		assertFalse(PdfPageWindow.shouldKeep(-1, 0, 0));
		assertFalse(PdfPageWindow.shouldKeep(-1, 0, 1));
		assertFalse(PdfPageWindow.shouldKeep(-2, 0, 0));
	}
}
