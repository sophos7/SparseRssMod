package de.bernd.shandschuh.sparserss.util;

public final class PdfRenderGeneration {

	private PdfRenderGeneration() {
	}

	public static boolean shouldApply(int startedGeneration, int currentGeneration, boolean closed,
			boolean currentLoad) {
		return !closed && currentLoad && startedGeneration == currentGeneration;
	}

	public static boolean shouldClearRendering(int startedGeneration, int currentGeneration) {
		return startedGeneration == currentGeneration;
	}
}
