package de.bernd.shandschuh.sparserss.util;

public final class ReaderModes {

	public static final int FEED = 0;
	public static final int BROWSER = 1;
	public static final int READABILITY_CLASSIC = 4;
	public static final int READABILITY = 7;

	private ReaderModes() {
	}

	public static int migrate(int stored) {
		if (stored == FEED || stored == BROWSER || stored == READABILITY_CLASSIC || stored == READABILITY) {
			return stored;
		}
		return FEED;
	}

	public static int storedFromSpinner(int position) {
		switch (position) {
			case 1:
				return READABILITY;
			case 2:
				return READABILITY_CLASSIC;
			case 3:
				return BROWSER;
			case 0:
			default:
				return FEED;
		}
	}

	public static int spinnerFromStored(int stored) {
		switch (migrate(stored)) {
			case READABILITY:
				return 1;
			case READABILITY_CLASSIC:
				return 2;
			case BROWSER:
				return 3;
			case FEED:
			default:
				return 0;
		}
	}
}
