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

import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.KeySignature;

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

	@Test
	public void clefKeyCacheEmptyIsNullNull() {
		assertState(StaffEditor.buildClefKeyCache(List.of()).lookupClefKey((double) 10), null, null);
	}

	@Test
	public void clefKeyCacheFindsClefAfterItsPosition() {
		final ClefElement clef = clefAt(10);
		final StaffEditor.ClefKeyCache cache = cacheOf(clef);

		assertState(cache.lookupClefKey((double) 10), clef, null);
		assertState(cache.lookupClefKey((double) 50), clef, null);
	}

	@Test
	public void clefKeyCacheKeepsClefWhenKeyAppears() {
		final ClefElement clef = clefAt(10);
		final KeySignatureElement key = keyAt(20);
		final StaffEditor.ClefKeyCache cache = cacheOf(clef, key);

		assertState(cache.lookupClefKey((double) 15), clef, null);
		assertState(cache.lookupClefKey((double) 20), clef, key);
	}

	@Test
	public void clefKeyCacheClefChangeKeepsPreviousKey() {
		final ClefElement firstClef = clefAt(10);
		final KeySignatureElement key = keyAt(20);
		final ClefElement secondClef = clefAt(100);
		final StaffEditor.ClefKeyCache cache = cacheOf(firstClef, key, secondClef);

		assertState(cache.lookupClefKey((double) 50), firstClef, key);
		assertState(cache.lookupClefKey((double) 100), secondClef, key);
	}

	@Test
	public void clefKeyCacheExactPositionHitsSnapshot() {
		final ClefElement clef = clefAt(42);

		assertState(cacheOf(clef).lookupClefKey((double) 42), clef, null);
	}

	@Test
	public void clefKeyCacheBetweenPositionsUsesFloor() {
		final ClefElement clef = clefAt(10);
		final KeySignatureElement key = keyAt(30);

		assertState(cacheOf(clef, key).lookupClefKey((double) 20), clef, null);
	}

	@Test
	public void clefKeyCacheAfterLastUsesLastSnapshot() {
		final ClefElement clef = clefAt(100);

		assertState(cacheOf(clef).lookupClefKey(1e9), clef, null);
	}

	@Test
	public void clefKeyCacheSamePositionMergesClefAndKey() {
		final ClefElement clef = clefAt(10);
		final KeySignatureElement key = keyAt(10);

		assertState(cacheOf(clef, key).lookupClefKey((double) 10), clef, key);
	}

	@Test
	public void clefKeyCacheBeforeFirstIsNullNull() {
		final ClefElement clef = clefAt(10);

		assertState(cacheOf(clef).lookupClefKey(9.999), null, null);
	}

	@Test
	public void clefKeyCacheKeyOnly() {
		final KeySignatureElement key = keyAt(5);

		assertState(cacheOf(key).lookupClefKey((double) 5), null, key);
	}

	@Test
	public void clefKeyCacheLaterKeyReplaces() {
		final KeySignatureElement firstKey = keyAt(10);
		final KeySignatureElement secondKey = keyAt(40);

		assertState(cacheOf(firstKey, secondKey).lookupClefKey((double) 40), null, secondKey);
	}

	@Test
	public void clefKeyCacheRebuildSeesNewPositions() {
		final ClefElement clef = clefAt(10);
		final StaffEditor.ClefKeyCache initialCache = cacheOf(clef);
		clef.setPosition(80);
		final StaffEditor.ClefKeyCache rebuiltCache = cacheOf(clef);

		assertState(initialCache.lookupClefKey((double) 10), clef, null);
		assertState(rebuiltCache.lookupClefKey((double) 10), null, null);
		assertState(rebuiltCache.lookupClefKey((double) 80), clef, null);
	}

	@Test
	public void clefKeyCacheMatchesLinearScanAtBoundaries() {
		final ClefElement firstClef = clefAt(10);
		final KeySignatureElement key = keyAt(20);
		final ClefElement secondClef = clefAt(30);
		final List<MusicalElement> elements = List.of(firstClef, key, secondClef);
		final StaffEditor.ClefKeyCache cache = StaffEditor.buildClefKeyCache(elements);

		for (final double position : new double[] { 9, 10, 11, 19, 20, 21, 29, 30, 31 }) {
			final StaffEditor.CurrentClefKey expected = linearClefKeyAt(elements, position);
			assertState(cache.lookupClefKey(position), expected.clef(), expected.key());
		}
	}

	private static StaffEditor.ClefKeyCache cacheOf(final MusicalElement... elements) {
		return StaffEditor.buildClefKeyCache(List.of(elements));
	}

	private static ClefElement clefAt(final double position) {
		final ClefElement clef = new ClefElement(0, new ApplicationContext(), new Clef(), false);
		clef.setPosition(position);
		return clef;
	}

	private static KeySignatureElement keyAt(final double position) {
		final KeySignatureElement key = new KeySignatureElement(0, new ApplicationContext(), new KeySignature());
		key.setPosition(position);
		return key;
	}

	private static StaffEditor.CurrentClefKey linearClefKeyAt(final List<MusicalElement> elements,
			final double position) {
		ClefElement clef = null;
		KeySignatureElement key = null;
		for (final MusicalElement element : elements) {
			for (final MusicalEvent event : element.getElementsToDraw()) {
				if (event instanceof final ClefElement candidate && candidate.getPosition() <= position) {
					clef = candidate;
				} else if (event instanceof final KeySignatureElement candidate && candidate.getPosition() <= position) {
					key = candidate;
				}
			}
		}
		return new StaffEditor.CurrentClefKey(clef, key);
	}

	private static void assertState(final StaffEditor.CurrentClefKey actual, final ClefElement clef,
			final KeySignatureElement key) {
		Assert.assertSame(clef, actual.clef());
		Assert.assertSame(key, actual.key());
	}


}
