package de.bernd.shandschuh.sparserss.util;

import android.content.Context;

import java.io.File;
import java.util.Collection;

import de.bernd.shandschuh.sparserss.Util;

public final class PdfCache {

	private PdfCache() {
	}

	public static String fileName(String entryId) {
		return entryId + ".pdf";
	}

	public static String tempFileName(String entryId) {
		return entryId + ".pdf.part";
	}

	public static File folder(Context context) {
		return Util.getPdfFolderFile(context);
	}

	public static File fileForEntry(Context context, String entryId) {
		File dir = folder(context);
		if (dir == null) {
			return null;
		}
		return new File(dir, fileName(entryId));
	}

	public static File tempFileForEntry(Context context, String entryId) {
		File dir = folder(context);
		if (dir == null) {
			return null;
		}
		return new File(dir, tempFileName(entryId));
	}

	public static boolean isCached(Context context, String entryId) {
		File file = fileForEntry(context, entryId);
		return file != null && file.isFile();
	}

	public static void deleteForEntry(Context context, String entryId) {
		deleteForEntry(Util.getPdfFolderFile(context), entryId);
	}

	static void deleteForEntry(File dir, String entryId) {
		if (dir == null || !dir.exists()) {
			return;
		}
		deleteIfPresent(new File(dir, fileName(entryId)));
		deleteIfPresent(new File(dir, tempFileName(entryId)));
	}

	public static void deleteForEntries(Context context, Collection<String> entryIds) {
		if (entryIds == null) {
			return;
		}
		for (String entryId : entryIds) {
			deleteForEntry(context, entryId);
		}
	}

	private static void deleteIfPresent(File file) {
		if (file.exists()) {
			file.delete();
		}
	}
}
