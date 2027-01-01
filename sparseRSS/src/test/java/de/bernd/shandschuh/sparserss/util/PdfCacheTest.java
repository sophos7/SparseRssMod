package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.file.Files;

import org.junit.Test;

public class PdfCacheTest {

	@Test
	public void namesCacheAndTempFilesByEntryId() {
		assertEquals("11405.pdf", PdfCache.fileName("11405"));
		assertEquals("11405.pdf.part", PdfCache.tempFileName("11405"));
	}

	@Test
	public void deletesCachedPdfAndTempFileFromFolder() throws Exception {
		File dir = Files.createTempDirectory("pdfs").toFile();
		File pdf = new File(dir, "11405.pdf");
		File part = new File(dir, "11405.pdf.part");
		File other = new File(dir, "999.pdf");
		assertTrue(pdf.createNewFile());
		assertTrue(part.createNewFile());
		assertTrue(other.createNewFile());

		PdfCache.deleteForEntry(dir, "11405");

		assertFalse(pdf.exists());
		assertFalse(part.exists());
		assertTrue(other.exists());
	}

	@Test
	public void deleteFromMissingFolderDoesNothing() {
		PdfCache.deleteForEntry(new File("missing-pdfs-folder"), "11405");
		PdfCache.deleteForEntry((File) null, "11405");
	}
}
