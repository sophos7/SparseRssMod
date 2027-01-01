package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PdfLinksTest {

	@Test
	public void pdfUrlSelectsPdfReader() {
		assertTrue(PdfLinks.isPdfUrl("https://www.csb.gov/assets/1/20/dow_investigation_report-final_(002).pdf"));
	}

	@Test
	public void detectsPdfPathIgnoringCaseQueryAndFragment() {
		assertTrue(PdfLinks.isPdfUrl("https://www.csb.gov/assets/1/20/dow_investigation_report-final_(002).pdf"));
		assertTrue(PdfLinks.isPdfUrl("https://example.com/Report.PDF"));
		assertTrue(PdfLinks.isPdfUrl("https://example.com/file.pdf?download=1"));
		assertTrue(PdfLinks.isPdfUrl("https://example.com/file.pdf#page=2"));
	}

	@Test
	public void rejectsNonPdfLinks() {
		assertFalse(PdfLinks.isPdfUrl(null));
		assertFalse(PdfLinks.isPdfUrl(""));
		assertFalse(PdfLinks.isPdfUrl("https://example.com/article"));
		assertFalse(PdfLinks.isPdfUrl("https://example.com/pdf-guide"));
		assertFalse(PdfLinks.isPdfUrl("https://example.com/file.pdf.html"));
	}

	@Test
	public void detectsPdfContentType() {
		assertTrue(PdfLinks.isPdfContentType("application/pdf"));
		assertTrue(PdfLinks.isPdfContentType("application/pdf; charset=binary"));
		assertFalse(PdfLinks.isPdfContentType(null));
		assertFalse(PdfLinks.isPdfContentType("text/html"));
	}

	@Test
	public void skipsHtmlFetchForPdfLinks() {
		assertFalse(PdfLinks.shouldFetchHtml("https://example.com/report.pdf"));
		assertTrue(PdfLinks.shouldFetchHtml("https://example.com/article"));
	}

	@Test
	public void skipsStoringFulltextForPdfUrlOrContentType() {
		assertFalse(PdfLinks.shouldStoreFulltext("https://example.com/report.pdf", "text/html"));
		assertFalse(PdfLinks.shouldStoreFulltext("https://example.com/article", "application/pdf"));
		assertFalse(PdfLinks.shouldStoreFulltext("https://example.com/article", "application/pdf; charset=binary"));
		assertTrue(PdfLinks.shouldStoreFulltext("https://example.com/article", "text/html"));
		assertTrue(PdfLinks.shouldStoreFulltext("https://example.com/article", null));
	}
}
