package de.bernd.shandschuh.sparserss.util;

import de.bernd.shandschuh.sparserss.provider.FeedData;

public final class EntryQueries {

	public static final String[] ID_PROJECTION = new String[] {
			FeedData.EntryColumns._ID
	};

	public static final String[] DUPLICATE_SCAN_PROJECTION = new String[] {
			FeedData.EntryColumns._ID,
			FeedData.EntryColumns.FEED_ID,
			FeedData.EntryColumns.LINK,
			FeedData.EntryColumns.FAVORITE,
			FeedData.EntryColumns.READDATE
	};

	public static final String[] LIST_PROJECTION = new String[] {
			FeedData.EntryColumns._ID,
			FeedData.EntryColumns.FEED_ID,
			FeedData.EntryColumns.TITLE,
			FeedData.EntryColumns.ABSTRACT,
			FeedData.EntryColumns.DATE,
			FeedData.EntryColumns.READDATE,
			FeedData.EntryColumns.LINK,
			FeedData.EntryColumns.FAVORITE,
			FeedData.EntryColumns.ENCLOSURE,
			FeedData.EntryColumns.GUID,
			FeedData.EntryColumns.AUTHOR,
			FeedData.EntryColumns.GRAFIKLINK
	};

	public static final String[] LIST_WITH_FEED_PROJECTION = new String[] {
			FeedData.EntryColumns._ID,
			FeedData.EntryColumns.FEED_ID,
			FeedData.EntryColumns.TITLE,
			FeedData.EntryColumns.ABSTRACT,
			FeedData.EntryColumns.DATE,
			FeedData.EntryColumns.READDATE,
			FeedData.EntryColumns.LINK,
			FeedData.EntryColumns.FAVORITE,
			FeedData.EntryColumns.ENCLOSURE,
			FeedData.EntryColumns.GUID,
			FeedData.EntryColumns.AUTHOR,
			FeedData.EntryColumns.GRAFIKLINK,
			FeedData.FeedColumns.NAME,
			FeedData.FeedColumns.ICON
	};

	public static final String[] LINK_AND_FEED_PROJECTION = new String[] {
			FeedData.EntryColumns.LINK,
			FeedData.EntryColumns.FEED_ID
	};

	public static final String[] FEED_ID_PROJECTION = new String[] {
			FeedData.EntryColumns.FEED_ID
	};

	public static final String[] ARTICLE_PROJECTION = new String[] {
			FeedData.EntryColumns._ID,
			FeedData.EntryColumns.FEED_ID,
			FeedData.EntryColumns.TITLE,
			FeedData.EntryColumns.ABSTRACT,
			FeedData.EntryColumns.DATE,
			FeedData.EntryColumns.READDATE,
			FeedData.EntryColumns.LINK,
			FeedData.EntryColumns.FAVORITE,
			FeedData.EntryColumns.GRAFIKLINK,
			FeedData.EntryColumns.FULLTEXT
	};

	public static final String[] ARTICLE_WITHOUT_FULLTEXT_PROJECTION = new String[] {
			FeedData.EntryColumns._ID,
			FeedData.EntryColumns.FEED_ID,
			FeedData.EntryColumns.TITLE,
			FeedData.EntryColumns.ABSTRACT,
			FeedData.EntryColumns.DATE,
			FeedData.EntryColumns.READDATE,
			FeedData.EntryColumns.LINK,
			FeedData.EntryColumns.FAVORITE,
			FeedData.EntryColumns.GRAFIKLINK
	};

	/** Stay under the ~2 MB CursorWindow after UTF-16 expansion. */
	public static final int FULLTEXT_CURSOR_CHAR_LIMIT = 400000;

	public static final String[] TRUNCATED_FULLTEXT_PROJECTION = new String[] {
			"substr(" + FeedData.EntryColumns.FULLTEXT + ",1," + FULLTEXT_CURSOR_CHAR_LIMIT + ") AS " + FeedData.EntryColumns.FULLTEXT
	};

	private EntryQueries() {
	}

	public static String[] listProjection(boolean showFeedInfo) {
		return showFeedInfo ? LIST_WITH_FEED_PROJECTION : LIST_PROJECTION;
	}
}
