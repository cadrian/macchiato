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
package net.cadrian.macchiatogui.gui.editor.element;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

public class TestBeamStraighter {

	private static final double PPS = 10;
	private static final double BEAM_WIDTH = 2;

	private static PositionedMusicalElement.BeamPosition bp(final double posx, final double posy0, final double posy1,
			final boolean defaultStem) {
		return new PositionedMusicalElement.BeamPosition(posx, posx, posx, posy0, posy1, 1, defaultStem);
	}

	@Test
	public void testInteriorOctaveStemUp_flatBeamRaisesToExtremeTip() {
		final List<PositionedMusicalElement.BeamPosition> input = new ArrayList<>();
		input.add(bp(0, 100, 100, true));
		input.add(bp(10, 100, 65, true));
		input.add(bp(20, 100, 65, true));
		input.add(bp(30, 100, 100, true));
		final List<PositionedMusicalElement.BeamPosition> result = PositionedMusicalElement
				.straightenBeamPositions(input, BEAM_WIDTH, true, PPS);
		Assert.assertEquals(4, result.size());
		for (final PositionedMusicalElement.BeamPosition bp : result) {
			Assert.assertEquals(65, bp.posy1(), 1e-9);
			Assert.assertEquals(100, bp.posy0(), 1e-9);
		}
	}

	@Test
	public void testInteriorOctaveStemDown_flatBeamLowersToExtremeTip() {
		final List<PositionedMusicalElement.BeamPosition> input = new ArrayList<>();
		input.add(bp(0, 100, 100, true));
		input.add(bp(10, 135, 100, true));
		input.add(bp(20, 135, 100, true));
		input.add(bp(30, 100, 100, true));
		final List<PositionedMusicalElement.BeamPosition> result = PositionedMusicalElement
				.straightenBeamPositions(input, BEAM_WIDTH, false, PPS);
		Assert.assertEquals(4, result.size());
		for (final PositionedMusicalElement.BeamPosition bp : result) {
			Assert.assertEquals(133, bp.posy0(), 1e-9);
			Assert.assertEquals(100, bp.posy1(), 1e-9);
		}
	}

	@Test
	public void testFirstStemLonger_interceptUnchanged() {
		// Non-default first stem: slope from tips = (100-50)/(30-0) = 1.667.
		// Capped to PPS/dx = 10/30 = 0.333. Envelope binds at first's tip (50).
		// With positive slope, later tips are lower on screen (higher Y).
		final List<PositionedMusicalElement.BeamPosition> input = new ArrayList<>();
		input.add(bp(0, 100, 50, false));
		input.add(bp(10, 100, 100, true));
		input.add(bp(20, 100, 100, true));
		input.add(bp(30, 100, 100, true));
		final List<PositionedMusicalElement.BeamPosition> result = PositionedMusicalElement
				.straightenBeamPositions(input, BEAM_WIDTH, true, PPS);
		Assert.assertEquals(4, result.size());
		Assert.assertEquals(50, result.get(0).posy1(), 1e-9);
		// Each adjusted tip must be <= its original tip (beam clears every notehead).
		final double[] orig = { 50, 100, 100, 100 };
		for (int i = 0; i < 4; i++) {
			Assert.assertTrue(result.get(i).posy1() <= orig[i]);
		}
	}

	@Test
	public void testLastNoteIsExtreme_bindsIntercept() {
		final List<PositionedMusicalElement.BeamPosition> input = new ArrayList<>();
		input.add(bp(0, 100, 100, true));
		input.add(bp(10, 100, 100, true));
		input.add(bp(20, 100, 100, true));
		input.add(bp(30, 100, 60, true));
		final List<PositionedMusicalElement.BeamPosition> result = PositionedMusicalElement
				.straightenBeamPositions(input, BEAM_WIDTH, true, PPS);
		Assert.assertEquals(4, result.size());
		Assert.assertEquals(60, result.get(3).posy1(), 1e-9);
		for (final PositionedMusicalElement.BeamPosition bp : result) {
			Assert.assertTrue(bp.posy1() <= 60);
		}
	}

	@Test
	public void testSlopedGroup_interiorPushesParallelNotPivot() {
		// noteheadSlope = (85-100)/(30-0) = -0.5. Default stems, no middle
		// non-default → slope = noteheadSlope = -0.5. Cap: PPS/dx = 10/30 ≈ 0.333.
		// |slope| = 0.5 > 0.333 → capped to -0.333.
		// Envelope on capped slope: intercept = min(posy1 - slope*(posx-x0)):
		// bp0: 100 - (-0.333)*0 = 100
		// bp1: 95 - (-0.333)*10 ≈ 98.333
		// bp2: 60 - (-0.333)*20 ≈ 66.667 ← binds
		// bp3: 85 - (-0.333)*30 ≈ 95
		// intercept ≈ 66.667.
		final List<PositionedMusicalElement.BeamPosition> input = new ArrayList<>();
		input.add(bp(0, 100, 100, true));
		input.add(bp(10, 95, 95, true));
		input.add(bp(20, 90, 60, true));
		input.add(bp(30, 85, 85, true));
		final List<PositionedMusicalElement.BeamPosition> result = PositionedMusicalElement
				.straightenBeamPositions(input, BEAM_WIDTH, true, PPS);
		Assert.assertEquals(4, result.size());
		final double slope = -PPS / 30.0;
		final double intercept = 60 - slope * 20;
		final double[] expected = { intercept + slope * 0, intercept + slope * 10, intercept + slope * 20,
				intercept + slope * 30 };
		for (int i = 0; i < 4; i++) {
			Assert.assertEquals(expected[i], result.get(i).posy1(), 1e-9);
			Assert.assertEquals(input.get(i).posy0(), result.get(i).posy0(), 1e-9);
		}
	}

	@Test
	public void testSlopeCap_appliedBeforeEnvelope() {
		final List<PositionedMusicalElement.BeamPosition> input = new ArrayList<>();
		input.add(bp(0, 100, 100, true));
		input.add(bp(10, 55, 5, true));
		input.add(bp(30, 10, 10, true));
		final List<PositionedMusicalElement.BeamPosition> result = PositionedMusicalElement
				.straightenBeamPositions(input, BEAM_WIDTH, true, PPS);
		Assert.assertEquals(3, result.size());
		final double slope = -PPS / 30.0;
		final double intercept = 5 - slope * 10;
		final double[] expected = { intercept + slope * 0, intercept + slope * 10, intercept + slope * 30 };
		for (int i = 0; i < 3; i++) {
			Assert.assertEquals(expected[i], result.get(i).posy1(), 1e-9);
		}
	}

	@Test
	public void testEmpty_passthrough() {
		final List<PositionedMusicalElement.BeamPosition> empty = new ArrayList<>();
		final List<PositionedMusicalElement.BeamPosition> result = PositionedMusicalElement
				.straightenBeamPositions(empty, BEAM_WIDTH, true, PPS);
		Assert.assertTrue(result.isEmpty());
	}

	@Test
	public void testUniformHeights_unchangedFromFirstTip() {
		final List<PositionedMusicalElement.BeamPosition> input = new ArrayList<>();
		input.add(bp(0, 100, 100, true));
		input.add(bp(10, 100, 100, true));
		input.add(bp(20, 100, 100, true));
		final List<PositionedMusicalElement.BeamPosition> result = PositionedMusicalElement
				.straightenBeamPositions(input, BEAM_WIDTH, true, PPS);
		Assert.assertEquals(3, result.size());
		for (final PositionedMusicalElement.BeamPosition bp : result) {
			Assert.assertEquals(100, bp.posy1(), 1e-9);
			Assert.assertEquals(100, bp.posy0(), 1e-9);
		}
	}

}
