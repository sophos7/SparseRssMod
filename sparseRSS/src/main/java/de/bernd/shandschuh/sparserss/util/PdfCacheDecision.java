package de.bernd.shandschuh.sparserss.util;

import java.io.IOException;

public final class PdfCacheDecision {

	private PdfCacheDecision() {
	}

	/**
	 * Delete the cached PDF only for a confirmed unreadable file.
	 * Keep it after OOM, unexpected runtime failures, a successful readability
	 * check, or when the file was already missing at check time.
	 *
	 * @param originalError failure that triggered the check
	 * @param fileExists whether the cache file is present
	 * @param pageCount page count from a background open, or {@code -1} if the open failed
	 * @param checkError error from the background readability open, or {@code null}
	 */
	public static boolean shouldDeleteAfterFailure(Throwable originalError, boolean fileExists,
			int pageCount, Throwable checkError) {
		if (isOutOfMemory(originalError) || isOutOfMemory(checkError)) {
			return false;
		}
		if (!fileExists) {
			return false;
		}
		if (checkError instanceof IOException) {
			return true;
		}
		if (checkError != null) {
			return false;
		}
		return pageCount <= 0;
	}

	public static boolean isOutOfMemory(Throwable error) {
		while (error != null) {
			if (error instanceof OutOfMemoryError) {
				return true;
			}
			error = error.getCause();
		}
		return false;
	}

	/**
	 * Delete a confirmed unreadable cache even if the page is already gone.
	 */
	public static boolean shouldDeleteCachedPdf(boolean confirmedUnreadable) {
		return confirmedUnreadable;
	}

	/**
	 * Show the error UI only while this load is still current.
	 */
	public static boolean shouldShowErrorUi(boolean currentLoad) {
		return currentLoad;
	}
}
