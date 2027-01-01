package de.bernd.shandschuh.sparserss.util;

public final class FeedPictures {

	private FeedPictures() {
	}

	public static boolean showPics(boolean globalShowPics, Boolean feedOverride) {
		if (feedOverride != null) {
			return feedOverride.booleanValue();
		}
		return globalShowPics;
	}

	public static String htmlForDisplay(String html, boolean showPics) {
		if (html == null || showPics) {
			return html;
		}
		return html.replaceAll("<[/]?[ ]?img(.|\n)*?>", "");
	}
}
