/*
 * This file is part of Macchiato.
 *
 * Macchiato is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * Macchiato is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.cadrian.macchiatogui.gui.editor;

import org.junit.Assert;
import org.junit.Test;

public class TestStaffReminder {

	@Test
	public void reminderStripWidthInsetOnly() {
		final double w = PlayHighlight.reminderStripWidth(10, 0, 0, 2);
		Assert.assertEquals(12, w, 1e-9);
	}

	@Test
	public void reminderStripWidthClefOnly() {
		final double w = PlayHighlight.reminderStripWidth(10, 50, 0, 2);
		Assert.assertEquals(62, w, 1e-9);
	}

	@Test
	public void reminderStripWidthKeyOnly() {
		final double w = PlayHighlight.reminderStripWidth(10, 0, 30, 2);
		Assert.assertEquals(42, w, 1e-9);
	}

	@Test
	public void reminderStripWidthClefAndKey() {
		final double w = PlayHighlight.reminderStripWidth(10, 50, 30, 2);
		Assert.assertEquals(94, w, 1e-9);
	}

	@Test
	public void playableWidthFullWidth() {
		Assert.assertEquals(300, PlayHighlight.playableWidth(300, 0));
	}

	@Test
	public void playableWidthWithReminder() {
		Assert.assertEquals(240, PlayHighlight.playableWidth(300, 60));
	}

	@Test
	public void playableWidthFloorZero() {
		Assert.assertEquals(0, PlayHighlight.playableWidth(50, 100));
	}

	@Test
	public void inJumpZoneUsesPlayable() {
		final java.awt.Rectangle visible = new java.awt.Rectangle(0, 0, 300, 200);
		// playable = 240, 2/3 = 160, zone starts at 60 + 160 = 220
		Assert.assertFalse(PlayHighlight.inJumpZone(219, visible, 60));
		Assert.assertTrue(PlayHighlight.inJumpZone(220, visible, 60));
	}

	@Test
	public void advancedViewXUsesPlayable() {
		final java.awt.Rectangle visible = new java.awt.Rectangle(0, 0, 300, 200);
		// playable = 240, 2/3 = 160
		Assert.assertEquals(160, PlayHighlight.advancedViewX(visible, 60));
	}

	@Test
	public void noJumpWhenReminderFillsViewport() {
		final java.awt.Rectangle visible = new java.awt.Rectangle(0, 0, 100, 200);
		Assert.assertFalse(PlayHighlight.inJumpZone(50, visible, 100));
	}

	@Test
	public void jumpLandingEqualsReminderW() {
		final java.awt.Rectangle visible = new java.awt.Rectangle(0, 0, 300, 200);
		final int reminderW = 60;
		final int newViewX = PlayHighlight.advancedViewX(visible, reminderW);
		// trigger at 220 → screen x = 220 - 160 = 60 = reminderW
		Assert.assertEquals(60, 220 - newViewX);
	}

	@Test
	public void shouldJumpWithReminder() {
		final PlayHighlight.PlayStart s = new PlayHighlight.PlayStart(250, 16);
		final java.awt.Rectangle visible = new java.awt.Rectangle(0, 0, 300, 200);
		Assert.assertTrue(PlayHighlight.shouldJump(s, visible, 60));
	}

	@Test
	public void noShouldJumpWhenNull() {
		final java.awt.Rectangle visible = new java.awt.Rectangle(0, 0, 300, 200);
		Assert.assertFalse(PlayHighlight.shouldJump(null, visible, 60));
	}

	@Test
	public void noJumpWhenStartInLeftPlayableTwoThirds() {
		final java.awt.Rectangle visible = new java.awt.Rectangle(0, 0, 300, 200);
		Assert.assertFalse(PlayHighlight.inJumpZone(100, visible, 60));
	}

	@Test
	public void shouldJumpWithReminderZero() {
		final PlayHighlight.PlayStart s = new PlayHighlight.PlayStart(210, 16);
		final java.awt.Rectangle visible = new java.awt.Rectangle(0, 0, 300, 200);
		Assert.assertTrue(PlayHighlight.shouldJump(s, visible, 0));
	}

	@Test
	public void maxReminderWidthAcrossStaves() {
		// Just tests the formula, not staff iteration
		final double w1 = PlayHighlight.reminderStripWidth(10, 50, 30, 2);
		final double w2 = PlayHighlight.reminderStripWidth(10, 40, 0, 2);
		Assert.assertEquals(94.0, Math.max(w1, w2), 1e-9);
	}

	@Test
	public void cMajorReminderKeyWidthIsZero() {
		// C major has no accidentals → key width = 0
		final double w = PlayHighlight.reminderStripWidth(10, 50, 0, 2);
		Assert.assertEquals(62, w, 1e-9);
	}

	@Test
	public void nullVisibleNoJump() {
		Assert.assertFalse(PlayHighlight.inJumpZone(100, null, 60));
	}

	@Test
	public void zeroWidthVisibleNoJump() {
		final java.awt.Rectangle visible = new java.awt.Rectangle(0, 0, 0, 200);
		Assert.assertFalse(PlayHighlight.inJumpZone(100, visible, 60));
	}

}
