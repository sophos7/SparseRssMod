package de.bernd.shandschuh.sparserss.util;

public final class PdfPageWindow {

	private PdfPageWindow() {
	}

	public static int pageHeight(int pageWidth, int pageHeight, int targetWidth) {
		int width = Math.max(1, targetWidth);
		int sourceWidth = Math.max(1, pageWidth);
		int sourceHeight = Math.max(1, pageHeight);
		return Math.max(1, (int) ((long) sourceHeight * width / sourceWidth));
	}

	public static boolean shouldKeep(int pageIndex, int firstVisible, int lastVisible) {
		return pageIndex >= 0 && pageIndex >= firstVisible - 1 && pageIndex <= lastVisible + 1;
	}
}
