package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class EntryClipboardTest {

	@Test
	public void copiesCurrentArticleUrl() {
		assertEquals("https://example.com/article", EntryClipboard.urlToCopy("https://example.com/article"));
	}

	@Test
	public void skipsMissingArticleUrl() {
		assertNull(EntryClipboard.urlToCopy(null));
		assertNull(EntryClipboard.urlToCopy(""));
	}
}
