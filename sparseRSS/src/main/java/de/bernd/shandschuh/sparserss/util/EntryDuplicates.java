package de.bernd.shandschuh.sparserss.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class EntryDuplicates {

	private EntryDuplicates() {
	}

	public static Cleanup plan(List<Row> rows) {
		Map<String, List<Row>> groups = new LinkedHashMap<String, List<Row>>();
		for (int i = 0, n = rows.size(); i < n; i++) {
			Row row = rows.get(i);
			if (row.link == null || row.link.length() == 0) {
				continue;
			}
			String key = row.feedId + "\n" + row.link;
			List<Row> group = groups.get(key);
			if (group == null) {
				group = new ArrayList<Row>();
				groups.put(key, group);
			}
			group.add(row);
		}

		List<Long> idsToDelete = new ArrayList<Long>();
		List<KeptUpdate> keptUpdates = new ArrayList<KeptUpdate>();
		for (List<Row> group : groups.values()) {
			if (group.size() < 2) {
				continue;
			}
			Row kept = group.get(0);
			for (int i = 1; i < group.size(); i++) {
				if (group.get(i).id < kept.id) {
					kept = group.get(i);
				}
			}
			boolean favorite = kept.favorite;
			Long readDate = kept.readDate;
			String fulltext = kept.fulltext;
			for (int i = 0; i < group.size(); i++) {
				Row row = group.get(i);
				if (row.id != kept.id) {
					idsToDelete.add(row.id);
				}
				if (row.favorite) {
					favorite = true;
				}
				if (readDate == null && row.readDate != null) {
					readDate = row.readDate;
				}
				if ((fulltext == null || fulltext.length() == 0) && row.fulltext != null && row.fulltext.length() > 0) {
					fulltext = row.fulltext;
				}
			}
			if (favorite != kept.favorite
					|| (readDate == null ? kept.readDate != null : !readDate.equals(kept.readDate))
					|| (fulltext == null ? kept.fulltext != null : !fulltext.equals(kept.fulltext))) {
				keptUpdates.add(new KeptUpdate(kept.id, favorite, readDate, fulltext));
			}
		}
		return new Cleanup(idsToDelete, keptUpdates);
	}

	public static final class Row {
		public final long id;
		public final long feedId;
		public final String link;
		public final boolean favorite;
		public final Long readDate;
		public final String fulltext;

		public Row(long id, long feedId, String link, boolean favorite, Long readDate, String fulltext) {
			this.id = id;
			this.feedId = feedId;
			this.link = link;
			this.favorite = favorite;
			this.readDate = readDate;
			this.fulltext = fulltext;
		}
	}

	public static final class KeptUpdate {
		public final long id;
		public final boolean favorite;
		public final Long readDate;
		public final String fulltext;

		public KeptUpdate(long id, boolean favorite, Long readDate, String fulltext) {
			this.id = id;
			this.favorite = favorite;
			this.readDate = readDate;
			this.fulltext = fulltext;
		}
	}

	public static final class Cleanup {
		public final List<Long> idsToDelete;
		public final List<KeptUpdate> keptUpdates;

		public Cleanup(List<Long> idsToDelete, List<KeptUpdate> keptUpdates) {
			this.idsToDelete = idsToDelete;
			this.keptUpdates = keptUpdates;
		}
	}
}
