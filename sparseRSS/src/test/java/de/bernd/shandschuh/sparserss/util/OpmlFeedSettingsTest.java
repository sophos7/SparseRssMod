package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OpmlFeedSettingsTest {

	@Test
	public void writesBooleanAttributes() {
		assertEquals("true", OpmlFeedSettings.booleanAttribute(true));
		assertEquals("false", OpmlFeedSettings.booleanAttribute(false));
	}

	@Test
	public void parsesBooleanAttributesAndTreatsMissingAsUnset() {
		assertEquals(Boolean.TRUE, OpmlFeedSettings.parseBooleanAttribute("true"));
		assertEquals(Boolean.FALSE, OpmlFeedSettings.parseBooleanAttribute("false"));
		assertNull(OpmlFeedSettings.parseBooleanAttribute(null));
		assertNull(OpmlFeedSettings.parseBooleanAttribute(""));
		assertNull(OpmlFeedSettings.parseBooleanAttribute("yes"));
	}

	@Test
	public void parsesReaderModeAndTreatsMissingAsUnset() {
		assertEquals(Integer.valueOf(7), OpmlFeedSettings.parseReaderMode("7"));
		assertEquals(Integer.valueOf(0), OpmlFeedSettings.parseReaderMode("0"));
		assertNull(OpmlFeedSettings.parseReaderMode(null));
		assertNull(OpmlFeedSettings.parseReaderMode("Readability"));
	}

	@Test
	public void missingShowPicturesLeavesFeedUnset() {
		assertTrue(OpmlFeedSettings.showPicturesLeavesFeedUnset(null));
		assertTrue(OpmlFeedSettings.showPicturesLeavesFeedUnset(""));
		assertTrue(OpmlFeedSettings.showPicturesLeavesFeedUnset("yes"));
		assertFalse(OpmlFeedSettings.showPicturesLeavesFeedUnset("true"));
		assertFalse(OpmlFeedSettings.showPicturesLeavesFeedUnset("false"));
	}

	@Test
	public void keepsStableAttributeNames() {
		assertEquals("topFeed", OpmlFeedSettings.TOP_FEED);
		assertEquals("offline", OpmlFeedSettings.OFFLINE);
		assertEquals("noAutoRefresh", OpmlFeedSettings.NO_AUTO_REFRESH);
		assertEquals("readerMode", OpmlFeedSettings.READER_MODE);
		assertEquals("showCover", OpmlFeedSettings.SHOW_COVER);
		assertEquals("showPictures", OpmlFeedSettings.SHOW_PICTURES);
		assertTrue(OpmlFeedSettings.SHOW_PICTURES.length() > 0);
	}
}
