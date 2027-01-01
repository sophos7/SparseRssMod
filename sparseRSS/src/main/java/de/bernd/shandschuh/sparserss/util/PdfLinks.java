package de.bernd.shandschuh.sparserss.util;

import java.net.URI;
import java.util.Locale;

public final class PdfLinks {

	private PdfLinks() {
	}

	public static boolean isPdfUrl(String url) {
		if (url == null || url.length() == 0) {
			return false;
		}
		try {
			URI uri = URI.create(url.trim());
			String path = uri.getPath();
			if (path == null) {
				return false;
			}
			return path.toLowerCase(Locale.US).endsWith(".pdf");
		} catch (IllegalArgumentException e) {
			String trimmed = url.trim();
			int cut = trimmed.length();
			int query = trimmed.indexOf('?');
			int fragment = trimmed.indexOf('#');
			if (query >= 0 && query < cut) {
				cut = query;
			}
			if (fragment >= 0 && fragment < cut) {
				cut = fragment;
			}
			return trimmed.substring(0, cut).toLowerCase(Locale.US).endsWith(".pdf");
		}
	}

	public static boolean isPdfContentType(String contentType) {
		if (contentType == null) {
			return false;
		}
		String value = contentType.trim().toLowerCase(Locale.US);
		return value.equals("application/pdf") || value.startsWith("application/pdf;");
	}

	public static boolean shouldFetchHtml(String url) {
		return !isPdfUrl(url);
	}

	public static boolean shouldStoreFulltext(String url, String contentType) {
		return shouldFetchHtml(url) && !isPdfContentType(contentType);
	}
}
