package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

import de.bernd.shandschuh.sparserss.provider.FeedData;

public class EntryQueriesTest {

	@Test
	public void articleListProjectionOmitsFulltext() {
		assertFalse(Arrays.asList(EntryQueries.LIST_PROJECTION).contains(FeedData.EntryColumns.FULLTEXT));
		assertTrue(Arrays.asList(EntryQueries.LIST_PROJECTION).contains(FeedData.EntryColumns._ID));
		assertTrue(Arrays.asList(EntryQueries.LIST_PROJECTION).contains(FeedData.EntryColumns.TITLE));
		assertTrue(Arrays.asList(EntryQueries.LIST_PROJECTION).contains(FeedData.EntryColumns.ABSTRACT));
	}

	@Test
	public void duplicateScanProjectionOmitsFulltext() {
		assertFalse(Arrays.asList(EntryQueries.DUPLICATE_SCAN_PROJECTION).contains(FeedData.EntryColumns.FULLTEXT));
		assertTrue(Arrays.asList(EntryQueries.DUPLICATE_SCAN_PROJECTION).contains(FeedData.EntryColumns._ID));
		assertTrue(Arrays.asList(EntryQueries.DUPLICATE_SCAN_PROJECTION).contains(FeedData.EntryColumns.LINK));
	}

	@Test
	public void idOnlyProjectionOmitsFulltext() {
		assertFalse(Arrays.asList(EntryQueries.ID_PROJECTION).contains(FeedData.EntryColumns.FULLTEXT));
		assertTrue(Arrays.asList(EntryQueries.ID_PROJECTION).contains(FeedData.EntryColumns._ID));
	}

	@Test
	public void listWithFeedProjectionOmitsFulltextAndKeepsFeedColumns() {
		assertFalse(Arrays.asList(EntryQueries.LIST_WITH_FEED_PROJECTION).contains(FeedData.EntryColumns.FULLTEXT));
		assertTrue(Arrays.asList(EntryQueries.LIST_WITH_FEED_PROJECTION).contains(FeedData.FeedColumns.NAME));
		assertTrue(Arrays.asList(EntryQueries.LIST_WITH_FEED_PROJECTION).contains(FeedData.FeedColumns.ICON));
	}

	@Test
	public void articleWithoutFulltextProjectionOmitsFulltext() {
		assertFalse(Arrays.asList(EntryQueries.ARTICLE_WITHOUT_FULLTEXT_PROJECTION).contains(FeedData.EntryColumns.FULLTEXT));
		assertTrue(Arrays.asList(EntryQueries.ARTICLE_PROJECTION).contains(FeedData.EntryColumns.FULLTEXT));
	}
}
