package de.bernd.shandschuh.sparserss.util;

public final class PdfCacheIdentity {

	private PdfCacheIdentity() {
	}

	/**
	 * True only when the path still holds the same file that was checked.
	 * A missing file at check time never matches a file that appears later.
	 */
	public static boolean matchesCheckedFile(boolean checkedFileExists, long checkedLastModified,
			long checkedLength, boolean currentFileExists, long currentLastModified,
			long currentLength) {
		if (!checkedFileExists || !currentFileExists) {
			return false;
		}
		return checkedLastModified == currentLastModified && checkedLength == currentLength;
	}

	/**
	 * Delete the checked unreadable file only when it is still the same file and
	 * no newer load for that entry is in progress.
	 */
	public static boolean shouldDeleteCheckedFile(boolean confirmedUnreadable,
			boolean newerLoadInProgress, boolean identityMatches) {
		return confirmedUnreadable && !newerLoadInProgress && identityMatches;
	}

	/**
	 * A newer load is in progress when the page is active again under a later
	 * generation.
	 */
	public static boolean isNewerLoadInProgress(boolean pageActive, int failedGeneration,
			int currentGeneration) {
		return pageActive && failedGeneration != currentGeneration;
	}
}
