package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FeedPicturesTest {

	@Test
	public void unsetFeedFollowsGlobalDefault() {
		assertTrue(FeedPictures.showPics(true, null));
		assertFalse(FeedPictures.showPics(false, null));
	}

	@Test
	public void feedOverrideWinsOverGlobalDefault() {
		assertTrue(FeedPictures.showPics(false, Boolean.TRUE));
		assertFalse(FeedPictures.showPics(true, Boolean.FALSE));
	}

	@Test
	public void hiddenPicturesStripImageTagsFromFetchedHtml() {
		String html = "<p>Lead</p><img src=\"https://example.com/photo.jpg\" alt=\"photo\"><p>More</p>";
		assertEquals("<p>Lead</p><p>More</p>", FeedPictures.htmlForDisplay(html, false));
	}

	@Test
	public void shownPicturesKeepImageTags() {
		String html = "<p>Lead</p><img src=\"https://example.com/photo.jpg\"><p>More</p>";
		assertEquals(html, FeedPictures.htmlForDisplay(html, true));
	}

	@Test
	public void hiddenPicturesLeaveNullHtmlAlone() {
		assertNull(FeedPictures.htmlForDisplay(null, false));
	}
}
