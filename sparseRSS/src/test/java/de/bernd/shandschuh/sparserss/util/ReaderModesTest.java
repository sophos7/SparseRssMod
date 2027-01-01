package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ReaderModesTest {

	@Test
	public void keepsSupportedStoredModes() {
		assertEquals(0, ReaderModes.migrate(0));
		assertEquals(1, ReaderModes.migrate(1));
		assertEquals(4, ReaderModes.migrate(4));
		assertEquals(7, ReaderModes.migrate(7));
	}

	@Test
	public void fallsBackRemovedModesToFeed() {
		assertEquals(0, ReaderModes.migrate(2));
		assertEquals(0, ReaderModes.migrate(3));
		assertEquals(0, ReaderModes.migrate(5));
		assertEquals(0, ReaderModes.migrate(6));
		assertEquals(0, ReaderModes.migrate(99));
	}

	@Test
	public void mapsSpinnerPositionsToStoredValues() {
		assertEquals(0, ReaderModes.storedFromSpinner(0));
		assertEquals(7, ReaderModes.storedFromSpinner(1));
		assertEquals(4, ReaderModes.storedFromSpinner(2));
		assertEquals(1, ReaderModes.storedFromSpinner(3));
	}

	@Test
	public void mapsStoredValuesToSpinnerPositions() {
		assertEquals(0, ReaderModes.spinnerFromStored(0));
		assertEquals(1, ReaderModes.spinnerFromStored(7));
		assertEquals(2, ReaderModes.spinnerFromStored(4));
		assertEquals(3, ReaderModes.spinnerFromStored(1));
		assertEquals(0, ReaderModes.spinnerFromStored(5));
	}
}
