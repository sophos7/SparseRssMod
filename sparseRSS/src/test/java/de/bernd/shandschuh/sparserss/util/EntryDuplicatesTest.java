package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class EntryDuplicatesTest {

	@Test
	public void keepsOldestRowWhenSameFeedAndLinkRepeat() {
		List<EntryDuplicates.Row> rows = Arrays.asList(
				new EntryDuplicates.Row(10, 1, "https://example.com/a", false, 100L, null),
				new EntryDuplicates.Row(11, 1, "https://example.com/a", false, 100L, null),
				new EntryDuplicates.Row(12, 1, "https://example.com/b", false, 100L, null));

		EntryDuplicates.Cleanup cleanup = EntryDuplicates.plan(rows);

		assertEquals(Collections.singletonList(11L), cleanup.idsToDelete);
		assertTrue(cleanup.keptUpdates.isEmpty());
	}

	@Test
	public void copiesFavoriteAndFulltextOntoKeptRow() {
		List<EntryDuplicates.Row> rows = Arrays.asList(
				new EntryDuplicates.Row(20, 4, "https://example.com/c", false, null, null),
				new EntryDuplicates.Row(21, 4, "https://example.com/c", true, 200L, "<p>full</p>"));

		EntryDuplicates.Cleanup cleanup = EntryDuplicates.plan(rows);

		assertEquals(Collections.singletonList(21L), cleanup.idsToDelete);
		assertEquals(1, cleanup.keptUpdates.size());
		EntryDuplicates.KeptUpdate update = cleanup.keptUpdates.get(0);
		assertEquals(20L, update.id);
		assertTrue(update.favorite);
		assertEquals(Long.valueOf(200L), update.readDate);
		assertEquals("<p>full</p>", update.fulltext);
	}

	@Test
	public void treatsSameLinkInDifferentFeedsAsDistinct() {
		List<EntryDuplicates.Row> rows = Arrays.asList(
				new EntryDuplicates.Row(1, 1, "https://example.com/shared", false, 1L, null),
				new EntryDuplicates.Row(2, 2, "https://example.com/shared", false, 1L, null));

		EntryDuplicates.Cleanup cleanup = EntryDuplicates.plan(rows);

		assertTrue(cleanup.idsToDelete.isEmpty());
	}
}
