/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TestVisibilityDefaults {

	@Test
	public void instrumentChangeIsInvisibleByDefault() {
		assertEquals(Visibility.NEVER, new InstrumentChange().getVisibility());
	}

	@Test
	public void flowIsTopStaffOnlyByDefault() {
		assertEquals(Visibility.TOP_STAFF, new Flow().getVisibility());
	}

}
