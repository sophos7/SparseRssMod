package de.bernd.shandschuh.sparserss.util;

public final class OpmlFeedSettings {

	public static final String TOP_FEED = "topFeed";
	public static final String OFFLINE = "offline";
	public static final String NO_AUTO_REFRESH = "noAutoRefresh";
	public static final String READER_MODE = "readerMode";
	public static final String SHOW_COVER = "showCover";
	public static final String SHOW_PICTURES = "showPictures";

	private OpmlFeedSettings() {
	}

	public static String booleanAttribute(boolean value) {
		return value ? "true" : "false";
	}

	public static Boolean parseBooleanAttribute(String value) {
		if ("true".equals(value)) {
			return Boolean.TRUE;
		}
		if ("false".equals(value)) {
			return Boolean.FALSE;
		}
		return null;
	}

	public static boolean showPicturesLeavesFeedUnset(String value) {
		return parseBooleanAttribute(value) == null;
	}

	public static Integer parseReaderMode(String value) {
		if (value == null || value.length() == 0) {
			return null;
		}
		try {
			return Integer.valueOf(value);
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
