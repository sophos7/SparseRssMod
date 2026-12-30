package de.bernd.shandschuh.sparserss.util;

public final class EntryClipboard {

	private EntryClipboard() {
	}

	public static String urlToCopy(String articleLink) {
		if (articleLink == null || articleLink.isEmpty()) {
			return null;
		}
		return articleLink;
	}
}
