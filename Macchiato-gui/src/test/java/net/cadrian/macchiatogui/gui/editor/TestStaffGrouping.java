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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.gui.editor.StaffGrouping.Group;

public class TestStaffGrouping {

	private static boolean[] flags(final int n, final int... indices) {
		final boolean[] result = new boolean[n];
		for (final int index : indices) {
			result[index] = true;
		}
		return result;
	}

	@Test
	public void simpleBrace() {
		final StaffGrouping grouping = StaffGrouping.compute(flags(4, 1), new boolean[4], new boolean[4],
				new boolean[4]);
		final List<Group> groups = grouping.getBraceGroups();
		assertEquals(1, groups.size());
		assertEquals(new Group(1, 2, 1, 2, 1), groups.get(0));
		assertEquals(1, grouping.getMaxColumn());
	}

	@Test
	public void chainedBraceSpansThreeStaves() {
		final StaffGrouping grouping = StaffGrouping.compute(flags(5, 0, 1, 2), new boolean[5], new boolean[5],
				new boolean[5]);
		final List<Group> groups = grouping.getBraceGroups();
		assertEquals(1, groups.size());
		assertEquals(0, groups.get(0).firstStaff());
		assertEquals(3, groups.get(0).lastStaff());
	}

	@Test
	public void flagOnLastStaffIsIgnored() {
		final StaffGrouping grouping = StaffGrouping.compute(flags(3, 2), new boolean[3], new boolean[3],
				new boolean[3]);
		assertTrue(grouping.getBraceGroups().isEmpty());
		assertTrue(grouping.isEmpty());
	}

	@Test
	public void braceAndBracketOnSameGroup() {
		final StaffGrouping grouping = StaffGrouping.compute(flags(2, 0), flags(2, 0), new boolean[2], new boolean[2]);
		final Group brace = grouping.getBraceGroups().get(0);
		final Group bracket = grouping.getBracketGroups().get(0);
		// brace innermost (column 1), bracket outermost (column 2)
		assertEquals(1, brace.column());
		assertEquals(2, bracket.column());
		assertEquals(2, grouping.getMaxColumn());
	}

	@Test
	public void nestedBraces() {
		// brace 0-1 and brace 0-2 (nested): outer gets column 1
		final StaffGrouping grouping = StaffGrouping.compute(flags(3, 0, 1), new boolean[3], new boolean[3],
				new boolean[3]);
		final List<Group> groups = grouping.getBraceGroups();
		assertEquals(1, groups.size()); // 0,1 chained = single group 0..2
		assertEquals(0, groups.get(0).firstStaff());
		assertEquals(2, groups.get(0).lastStaff());
	}

	@Test
	public void interleavedBraceAndBracket() {
		// bracket 0-1, brace 1-2, bracket 2-3: overlapping groups
		final StaffGrouping grouping = StaffGrouping.compute(flags(4, 1), flags(4, 0, 2), new boolean[4],
				new boolean[4]);
		final List<Group> braces = grouping.getBraceGroups();
		final List<Group> brackets = grouping.getBracketGroups();
		assertEquals(1, braces.size());
		assertEquals(2, brackets.size());

		final Group brace = braces.get(0);
		final Group bracket1 = brackets.get(0);
		final Group bracket2 = brackets.get(1);
		assertEquals(1, brace.firstStaff());
		assertEquals(2, brace.lastStaff());
		assertEquals(0, bracket1.firstStaff());
		assertEquals(1, bracket1.lastStaff());
		assertEquals(2, bracket2.firstStaff());
		assertEquals(3, bracket2.lastStaff());

		// all three overlap the brace vertically: brace innermost (column 1),
		// brackets pushed to an outer column (the brackets do not overlap each
		// other, so they may share the same outer column)
		assertEquals(1, brace.column());
		assertTrue(bracket1.column() != brace.column());
		assertTrue(bracket2.column() != brace.column());
	}

	@Test
	public void layeredStavesCollapseIntoOneBand() {
		// staff 0 layered with 1 (band 0), staff 2 (band 1), staff 3 (band 2);
		// brace on 0 and on 2: two groups in different bands, same column
		final StaffGrouping grouping = StaffGrouping.compute(flags(4, 0, 2), new boolean[4], new boolean[4],
				flags(4, 0));
		final List<Group> groups = grouping.getBraceGroups();
		assertEquals(2, groups.size());
		assertEquals(new Group(0, 1, 0, 0, 1), groups.get(0));
		assertEquals(new Group(2, 3, 1, 2, 1), groups.get(1));
	}

	@Test
	public void groupEndingOnLayeredStaffSpansBothBands() {
		// staff 0 (band 0), staves 1,2 layered (band 1); brace on staff 0
		// links band 0 to band 1, and since staff 1 is layered with 2 the
		// brace extends over the whole chain
		final StaffGrouping grouping = StaffGrouping.compute(flags(3, 0), new boolean[3], new boolean[3],
				flags(3, 1));
		final Group group = grouping.getBraceGroups().get(0);
		assertEquals(0, group.firstStaff());
		assertEquals(2, group.lastStaff());
		assertEquals(0, group.firstBand());
		assertEquals(1, group.lastBand());
	}

	@Test
	public void braceExtendsOverLayerChainInEditMode() {
		// edit mode: staves 0,1 declare Layer (displayed as separate bands),
		// the brace is on staff 1 — it must still encompass staff 0
		final StaffGrouping grouping = StaffGrouping.compute(flags(3, 1), new boolean[3], new boolean[3],
				new boolean[3], flags(3, 0));
		final Group group = grouping.getBraceGroups().get(0);
		assertEquals(0, group.firstStaff());
		assertEquals(2, group.lastStaff());
		assertEquals(0, group.firstBand());
		assertEquals(2, group.lastBand());
	}

	@Test
	public void bracketExtendsOverLayerChainInEditMode() {
		// staves 0,1,2: layer flags on 0,1 (displayed as separate bands in edit
		// mode); bracket on staff 1 links 1..2 and is pulled up over the chain
		// to staff 0
		final StaffGrouping grouping = StaffGrouping.compute(new boolean[4], flags(4, 1), new boolean[4],
				new boolean[4], flags(4, 0, 1));
		final Group group = grouping.getBracketGroups().get(0);
		assertEquals(0, group.firstStaff());
		assertEquals(2, group.lastStaff());
	}

	@Test
	public void connectBarsDoNotExtendOverLayerChain() {
		// ConnectBars is a display-only link between visible bands: it is not
		// extended through layer chains
		final StaffGrouping grouping = StaffGrouping.compute(new boolean[3], new boolean[3], flags(3, 0),
				new boolean[3], flags(3, 1));
		final Group group = grouping.getConnectBarsGroups().get(0);
		assertEquals(0, group.firstStaff());
		assertEquals(1, group.lastStaff());
	}

	@Test
	public void braceGroupOf() {
		final StaffGrouping grouping = StaffGrouping.compute(flags(3, 0), new boolean[3], new boolean[3],
				new boolean[3]);
		final Group group = grouping.braceGroupOf(0);
		assertEquals(0, group.firstStaff());
		assertEquals(1, group.lastStaff());
		assertEquals(group, grouping.braceGroupOf(1));
		assertNull(grouping.braceGroupOf(2));
	}

	@Test
	public void connectBarsGroupsAreComputedIndependently() {
		final StaffGrouping grouping = StaffGrouping.compute(new boolean[3], new boolean[3], flags(3, 0, 1),
				new boolean[3]);
		final List<Group> groups = grouping.getConnectBarsGroups();
		assertEquals(1, groups.size());
		assertEquals(0, groups.get(0).firstStaff());
		assertEquals(2, groups.get(0).lastStaff());
		assertEquals(0, grouping.getMaxColumn());
	}

}
