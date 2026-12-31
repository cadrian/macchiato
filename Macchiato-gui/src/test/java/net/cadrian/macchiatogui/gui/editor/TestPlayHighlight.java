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

import java.awt.Rectangle;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

public class TestPlayHighlight {

	// -- reminder strip width --

	@Test
	public void reminderStripWidthClefOnly() {
		final double w = PlayHighlight.reminderStripWidth(10, 30, 0, 3);
		Assert.assertEquals(43, w, 1e-9);
	}

	@Test
	public void reminderStripWidthClefAndKey() {
		final double w = PlayHighlight.reminderStripWidth(10, 30, 40, 3);
		Assert.assertEquals(86, w, 1e-9);
	}

	@Test
	public void reminderStripWidthNoClefNoKey() {
		final double w = PlayHighlight.reminderStripWidth(10, 0, 0, 3);
		Assert.assertEquals(13, w, 1e-9);
	}

	@Test
	public void playableWidthSubtractsReminder() {
		Assert.assertEquals(240, PlayHighlight.playableWidth(300, 60));
	}

	// -- reminder visibility --

	@Test
	public void straddlingGlyphIsStillVisible() {
		Assert.assertFalse(PlayHighlight.glyphOffscreenLeft(10, 40, 20));
	}

	@Test
	public void glyphFullyLeftOfViewIsOffscreen() {
		Assert.assertTrue(PlayHighlight.glyphOffscreenLeft(10, 40, 51));
	}

	@Test
	public void glyphRightEdgeAtViewXIsOffscreen() {
		Assert.assertTrue(PlayHighlight.glyphOffscreenLeft(10, 40, 50));
	}

	@Test
	public void glyphToTheRightOfViewIsVisible() {
		Assert.assertFalse(PlayHighlight.glyphOffscreenLeft(60, 40, 50));
	}

	@Test
	public void reminderIsShownWhenEitherGlyphIsOffscreen() {
		Assert.assertFalse(PlayHighlight.shouldShowReminder(false, false));
		Assert.assertTrue(PlayHighlight.shouldShowReminder(true, false));
		Assert.assertTrue(PlayHighlight.shouldShowReminder(false, true));
		Assert.assertTrue(PlayHighlight.shouldShowReminder(true, true));
	}

	@Test
	public void playableWidthFloorZero() {
		Assert.assertEquals(0, PlayHighlight.playableWidth(50, 100));
	}

	// -- jump zone with reminderW --

	@Test
	public void noJumpWhenStartInLeftPlayableTwoThirds() {
		final Rectangle visible = new Rectangle(0, 0, 300, 200);
		Assert.assertFalse(PlayHighlight.inJumpZone(100, visible, 60));
	}

	@Test
	public void jumpUsesPlayableTwoThirds() {
		final Rectangle visible = new Rectangle(0, 0, 300, 200);
		// playable = 240, 2/3 = 160, reminderW = 60 → zone starts at 60+160 = 220
		Assert.assertTrue(PlayHighlight.inJumpZone(220, visible, 60));
		Assert.assertFalse(PlayHighlight.inJumpZone(219, visible, 60));
	}

	@Test
	public void jumpLandsAtReminderEdge() {
		final Rectangle visible = new Rectangle(0, 0, 300, 200);
		final int reminderW = 60;
		final int newViewX = PlayHighlight.advancedViewX(visible, reminderW);
		// advancedViewX = 0 + (240*2)/3 = 160
		Assert.assertEquals(160, newViewX);
		// trigger note at 220 → screen x = 220 - 160 = 60 = reminderW
		Assert.assertEquals(reminderW, 220 - newViewX);
	}

	@Test
	public void insetAppliesEvenAtOrigin() {
		final Rectangle visible = new Rectangle(0, 0, 300, 200);
		final int reminderW = 60;
		// playable = 240 even at origin
		Assert.assertEquals(240, PlayHighlight.playableWidth(visible.width, reminderW));
		// jump uses playable, not full width
		final int newViewX = PlayHighlight.advancedViewX(visible, reminderW);
		Assert.assertEquals(160, newViewX);
	}

	@Test
	public void noJumpWhenPlayableWidthZero() {
		final Rectangle visible = new Rectangle(0, 0, 50, 200);
		Assert.assertFalse(PlayHighlight.inJumpZone(100, visible, 60));
	}

	@Test
	public void shouldJumpWithReminder() {
		final PlayHighlight.PlayStart s = new PlayHighlight.PlayStart(250, 16);
		final Rectangle visible = new Rectangle(0, 0, 300, 200);
		Assert.assertTrue(PlayHighlight.shouldJump(s, visible, 60));
	}

	@Test
	public void shouldJumpFalseWhenNull() {
		final Rectangle visible = new Rectangle(0, 0, 300, 200);
		Assert.assertFalse(PlayHighlight.shouldJump(null, visible, 60));
	}

	// -- existing tests adapted (reminderW=0) --

	@Test
	public void noteOnDirtiesOnlyThatNote() {
		final double x0 = 100, x1 = 130;
		final Rectangle dirty = PlayHighlight.dirtyRect(x0, x1, 50, 40, 5);
		Assert.assertEquals(95, dirty.x);
		Assert.assertEquals(50, dirty.y);
		Assert.assertEquals(40, dirty.width);
		Assert.assertEquals(40, dirty.height);
		final Rectangle b = PlayHighlight.dirtyRect(200, 230, 50, 40, 5);
		Assert.assertFalse(dirty.intersects(b));
	}

	@Test
	public void dirtyRectBoundsIncludesVerticallyOutsideStaff() {
		final Rectangle dirty = PlayHighlight.dirtyRectBounds(100, 130, 10, 90, 5);
		Assert.assertEquals(95, dirty.x);
		Assert.assertEquals(5, dirty.y);
		Assert.assertEquals(40, dirty.width);
		Assert.assertEquals(90, dirty.height);
	}

	@Test
	public void noteOffDirtiesThatNote() {
		final double x0 = 100, x1 = 130;
		final Rectangle dirty = PlayHighlight.dirtyRect(x0, x1, 50, 40, 5);
		Assert.assertEquals(95, dirty.x);
		Assert.assertEquals(50, dirty.y);
		Assert.assertEquals(40, dirty.width);
		Assert.assertEquals(40, dirty.height);
	}

	@Test
	public void tempoOrCcDoesNotDirty() {
		Assert.assertNull(PlayHighlight.union(null, null));
	}

	@Test
	public void beamGroupExpandsDirtyX() {
		final double firstLeft = 50, lastRight = 200;
		final Rectangle dirty = PlayHighlight.dirtyRect(firstLeft, lastRight, 50, 40, 5);
		Assert.assertTrue(dirty.x <= 45);
		Assert.assertTrue(dirty.x + dirty.width >= 205);
	}

	@Test
	public void stopPlayingDirtiesAllActive() {
		final Rectangle a = PlayHighlight.dirtyRect(100, 130, 50, 40, 5);
		final Rectangle b = PlayHighlight.dirtyRect(200, 230, 50, 40, 5);
		final Rectangle union = PlayHighlight.union(a, b);
		Assert.assertEquals(95, union.x);
		Assert.assertEquals(140, union.width);
	}

	@Test
	public void elementNeededWhenIntersectingClip() {
		final Rectangle clip = new Rectangle(100, 0, 50, 100);
		Assert.assertTrue(PlayHighlight.elementNeeded(90, 110, Double.NaN, Double.NaN, clip));
		Assert.assertTrue(PlayHighlight.elementNeeded(120, 140, Double.NaN, Double.NaN, clip));
		Assert.assertTrue(PlayHighlight.elementNeeded(140, 160, Double.NaN, Double.NaN, clip));
	}

	@Test
	public void skipsElementLeftOfClip() {
		final Rectangle clip = new Rectangle(100, 0, 50, 100);
		Assert.assertFalse(PlayHighlight.elementNeeded(10, 30, Double.NaN, Double.NaN, clip));
	}

	@Test
	public void beamMemberLeftOfClipStillNeeded() {
		final Rectangle clip = new Rectangle(100, 0, 50, 100);
		Assert.assertTrue(PlayHighlight.elementNeeded(10, 30, 10, 120, clip));
	}

	@Test
	public void elementRightOfClipCanBreak() {
		final Rectangle clip = new Rectangle(100, 0, 50, 100);
		Assert.assertTrue(PlayHighlight.canBreak(200, Double.NaN, clip));
	}

	@Test
	public void spanningRestNeededWhenClipInMiddle() {
		final Rectangle clip = new Rectangle(200, 0, 50, 100);
		Assert.assertTrue(PlayHighlight.elementNeeded(10, 500, Double.NaN, Double.NaN, clip));
	}

	@Test
	public void staffLineTileRange() {
		final double start = PlayHighlight.staffLineTileStart(50, 20, 10);
		Assert.assertEquals(50, start, 1e-9);
		final double end = PlayHighlight.staffLineTileEnd(90, 20);
		Assert.assertEquals(110, end, 1e-9);
	}

	@Test
	public void staffLineTileStartBeforeMargin() {
		final double start = PlayHighlight.staffLineTileStart(5, 20, 10);
		Assert.assertEquals(10, start, 1e-9);
	}

	@Test
	public void unionNullFirst() {
		final Rectangle b = new Rectangle(10, 20, 30, 40);
		Assert.assertSame(b, PlayHighlight.union(null, b));
	}

	@Test
	public void unionNullSecond() {
		final Rectangle a = new Rectangle(10, 20, 30, 40);
		Assert.assertSame(a, PlayHighlight.union(a, null));
	}

	@Test
	public void unionBothNonNull() {
		final Rectangle a = new Rectangle(10, 20, 30, 40);
		final Rectangle b = new Rectangle(50, 60, 30, 40);
		final Rectangle u = PlayHighlight.union(a, b);
		Assert.assertEquals(10, u.x);
		Assert.assertEquals(20, u.y);
		Assert.assertEquals(70, u.width);
		Assert.assertEquals(80, u.height);
	}

	@Test
	public void clipNullMeansNeeded() {
		Assert.assertTrue(PlayHighlight.elementNeeded(10, 30, Double.NaN, Double.NaN, null));
	}

	@Test
	public void clipNullCanBreakFalse() {
		Assert.assertFalse(PlayHighlight.canBreak(200, Double.NaN, null));
	}

	@Test
	public void noJumpWhenStartInLeftTwoThirds() {
		final Rectangle visible = new Rectangle(0, 0, 300, 200);
		Assert.assertFalse(PlayHighlight.inJumpZone(100, visible, 0));
	}

	@Test
	public void jumpTwoThirdsWhenStartInRightThird() {
		final Rectangle visible = new Rectangle(0, 0, 300, 200);
		Assert.assertTrue(PlayHighlight.inJumpZone(210, visible, 0));
		Assert.assertEquals(200, PlayHighlight.advancedViewX(visible, 0));
	}

	@Test
	public void longestStartingNoteIsAnchor() {
		final PlayHighlight.PlayStart s1 = new PlayHighlight.PlayStart(250, 1);
		final PlayHighlight.PlayStart s2 = new PlayHighlight.PlayStart(240, 16);
		final List<PlayHighlight.PlayStart> list = List.of(s1, s2);
		final PlayHighlight.PlayStart anchor = PlayHighlight.longest(list);
		Assert.assertEquals(240, anchor.x, 1e-9);
		Assert.assertEquals(16, anchor.duration);
	}

	@Test
	public void equalDurationPicksLeftmost() {
		final PlayHighlight.PlayStart s1 = new PlayHighlight.PlayStart(250, 16);
		final PlayHighlight.PlayStart s2 = new PlayHighlight.PlayStart(210, 16);
		final List<PlayHighlight.PlayStart> list = List.of(s1, s2);
		final PlayHighlight.PlayStart anchor = PlayHighlight.longest(list);
		Assert.assertEquals(210, anchor.x, 1e-9);
	}

	@Test
	public void noScrollWhenNothingStarts() {
		final List<PlayHighlight.PlayStart> empty = Collections.emptyList();
		final PlayHighlight.PlayStart anchor = PlayHighlight.longest(empty);
		Assert.assertNull(anchor);
		final Rectangle visible = new Rectangle(0, 0, 300, 200);
		Assert.assertFalse(PlayHighlight.shouldJump(anchor, visible, 0));
	}

	@Test
	public void jumpWhenAlreadyPastRightEdge() {
		final Rectangle visible = new Rectangle(0, 0, 300, 200);
		Assert.assertTrue(PlayHighlight.inJumpZone(400, visible, 0));
	}

	@Test
	public void noScrollAtStartIfAlreadyVisible() {
		final Rectangle visible = new Rectangle(0, 0, 300, 200);
		Assert.assertFalse(PlayHighlight.inJumpZone(10, visible, 0));
	}

	@Test
	public void jumpClampsAtScoreEnd() {
		final Rectangle visible = new Rectangle(800, 0, 300, 200);
		final int prefW = 1000;
		final int visW = visible.width;
		final int newViewX = PlayHighlight.advancedViewX(visible, 0);
		final int clampedX = Math.max(0, Math.min(newViewX, Math.max(0, prefW - visW)));
		Assert.assertEquals(700, clampedX);
	}

	@Test
	public void restoreViewAfterLayeringYChange() {
		final int yInStaff = 20;
		final int newStaffY = 80;
		final int restoredY = PlayHighlight.restoreViewY(yInStaff, newStaffY);
		Assert.assertEquals(100, restoredY);
	}

	@Test
	public void clampViewRespectsBounds() {
		final java.awt.Point pt = PlayHighlight.clampView(new java.awt.Point(1000, 500), new ViewportBounds(1000, 800, 300, 200));
		Assert.assertEquals(700, pt.x);
		Assert.assertEquals(500, pt.y);
	}

	@Test
	public void firstOnScreenBarIsLeftmostVisibleBarline() {
		final List<Double> bars = List.of(0.0, 100.0, 400.0, 800.0);
		final int idx = PlayHighlight.firstOnScreenBarIndex(bars, 350, 300);
		Assert.assertEquals(2, idx);
	}

	@Test
	public void barlineExactlyAtLeftClipIsChosen() {
		final List<Double> bars = List.of(0.0, 100.0, 400.0, 800.0);
		final int idx = PlayHighlight.firstOnScreenBarIndex(bars, 400, 300);
		Assert.assertEquals(2, idx);
	}

	@Test
	public void offRightBarlineIsNotFirstVisible() {
		final List<Double> bars = List.of(0.0, 100.0, 5000.0);
		final int idx = PlayHighlight.firstOnScreenBarIndex(bars, 200, 300);
		Assert.assertEquals(PlayHighlight.NO_BAR, idx);
	}

	@Test
	public void noOnScreenBarFallsBackToOwningBar() {
		final List<Double> bars = List.of(0.0, 100.0, 900.0);
		final int idx = PlayHighlight.pickBarIndex(bars, 400, 200);
		Assert.assertEquals(1, idx);
	}

	@Test
	public void noBarsYieldsNoBarIndex() {
		final List<Double> bars = List.of(0.0, 0.0);
		final int idx = PlayHighlight.pickBarIndex(bars, 100, 300);
		Assert.assertEquals(PlayHighlight.NO_BAR, idx);
	}

	@Test
	public void restoreViewXKeepsBarAtSameScreenX() {
		final int restored = PlayHighlight.restoreViewX(350, 400.0, 450.0);
		Assert.assertEquals(400, restored);
	}

	@Test
	public void restoreViewXIdentityWhenBarDidNotMove() {
		final int restored = PlayHighlight.restoreViewX(800, 800.0, 800.0);
		Assert.assertEquals(800, restored);
	}

	@Test
	public void restoreViewXWhenBarWasAtClip() {
		final int restored = PlayHighlight.restoreViewX(800, 800.0, 860.0);
		Assert.assertEquals(860, restored);
	}

}
