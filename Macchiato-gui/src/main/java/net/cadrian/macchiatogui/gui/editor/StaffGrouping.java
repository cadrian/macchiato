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

import java.util.ArrayList;
import java.util.List;

/**
 * Groups of consecutive staves linked by the WithNextStaff flags (bracket,
 * brace, connectBars), computed from the current staff list.
 *
 * <p>
 * A flag set on staff i links it to staff i+1. Consecutive flags chain, so a
 * group i..j is formed when staves i..j-1 all carry the flag (a flag on the
 * last staff is meaningless and ignored).
 *
 * <p>
 * Groups are also described in terms of "bands" (a band is a maximal run of
 * staves layered on the same vertical area; in edit mode every staff is its own
 * band). Column assignment (the horizontal slot in which each brace or bracket
 * symbol is drawn, column 1 being closest to the staves) uses band ranges so
 * that nested <em>and interleaved</em> groups never collide: overlapping groups
 * get distinct columns. Braces are assigned first so that they always end up
 * innermost (closest to the staves), brackets outermost.
 */
public class StaffGrouping {

	/** A chain of staves linked by a WithNextStaff flag. */
	public record Group(int firstStaff, int lastStaff, int firstBand, int lastBand, int column) {

		public boolean overlaps(final Group other) {
			return firstBand <= other.lastBand && other.firstBand <= lastBand;
		}
	}

	private final List<Group> braceGroups;
	private final List<Group> bracketGroups;
	private final List<Group> connectBarsGroups;
	private final int maxColumn;

	private StaffGrouping(final List<Group> braceGroups, final List<Group> bracketGroups,
			final List<Group> connectBarsGroups, final int maxColumn) {
		this.braceGroups = braceGroups;
		this.bracketGroups = bracketGroups;
		this.connectBarsGroups = connectBarsGroups;
		this.maxColumn = maxColumn;
	}

	public static StaffGrouping compute(final List<StaffEditor> staves) {
		final int n = staves.size();
		final boolean[] brace = new boolean[n];
		final boolean[] bracket = new boolean[n];
		final boolean[] connectBars = new boolean[n];
		final boolean[] bandLayer = new boolean[n];
		final boolean[] chainLayer = new boolean[n];
		for (int i = 0; i < n; i++) {
			final StaffEditor staff = staves.get(i);
			brace[i] = staff.isBraceWithNext();
			bracket[i] = staff.isBracketWithNext();
			connectBars[i] = staff.isConnectBarsWithNext();
			bandLayer[i] = staff.isLayeredWithNext();
			chainLayer[i] = staff.isLayerWithNext();
		}
		return compute(brace, bracket, connectBars, bandLayer, chainLayer);
	}

	static StaffGrouping compute(final boolean[] brace, final boolean[] bracket, final boolean[] connectBars,
			final boolean[] layer) {
		return compute(brace, bracket, connectBars, layer, layer);
	}

	static StaffGrouping compute(final boolean[] brace, final boolean[] bracket, final boolean[] connectBars,
			final boolean[] bandLayer, final boolean[] chainLayer) {
		final int n = brace.length;

		// Bands: maximal runs of staves layered on the same vertical area
		final int[] band = new int[n];
		for (int i = 1; i < n; i++) {
			band[i] = bandLayer[i - 1] ? band[i - 1] : band[i - 1] + 1;
		}

		// Layered staves "belong" together: a brace or bracket reaching into a
		// layer chain extends over the whole chain, even when the staves are
		// currently displayed as separate bands (edit mode).
		final List<Group> braceGroups = expandLayerChains(flagGroups(brace, band), chainLayer, band);
		final List<Group> bracketGroups = expandLayerChains(flagGroups(bracket, band), chainLayer, band);
		final List<Group> connectBarsGroups = flagGroups(connectBars, band);

		// Braces first, so they get the innermost columns; then brackets.
		// Within a kind, earlier (then larger) groups are placed first so that
		// an enclosing group takes the column closest to the staves and a
		// nested/interleaved one is pushed further left.
		final List<Group> assigned = new ArrayList<>();
		int maxColumn = 0;
		braceGroups.replaceAll(group -> place(group, assigned));
		maxColumn = Math.max(maxColumn, maxColumn(assigned));
		bracketGroups.replaceAll(group -> place(group, assigned));
		maxColumn = Math.max(maxColumn, maxColumn(assigned));

		return new StaffGrouping(braceGroups, bracketGroups, connectBarsGroups, maxColumn);
	}

	private static Group place(final Group group, final List<Group> assigned) {
		for (final Group other : assigned) {
			if (other.column == 1 && group.overlaps(other)) {
				// column 1 is taken by an overlapping group: try column 2+
				int column = 2;
				boolean collision = true;
				while (collision) {
					collision = false;
					for (final Group again : assigned) {
						if (again.column == column && group.overlaps(again)) {
							column++;
							collision = true;
							break;
						}
					}
				}
				final Group placed = new Group(group.firstStaff, group.lastStaff, group.firstBand, group.lastBand,
						column);
				assigned.add(placed);
				return placed;
			}
		}
		final Group placed = new Group(group.firstStaff, group.lastStaff, group.firstBand, group.lastBand, 1);
		assigned.add(placed);
		return placed;
	}

	private static int maxColumn(final List<Group> assigned) {
		int result = 0;
		for (final Group group : assigned) {
			result = Math.max(result, group.column);
		}
		return result;
	}

	private static List<Group> expandLayerChains(final List<Group> groups, final boolean[] layer, final int[] band) {
		final int n = layer.length;
		final List<Group> result = new ArrayList<>(groups.size());
		for (final Group group : groups) {
			int first = group.firstStaff;
			int last = group.lastStaff;
			while (first > 0 && layer[first - 1]) {
				first--;
			}
			while (last < n - 1 && layer[last]) {
				last++;
			}
			if (first != group.firstStaff || last != group.lastStaff) {
				result.add(new Group(first, last, band[first], band[last], group.column));
			} else {
				result.add(group);
			}
		}
		return result;
	}

	private static List<Group> flagGroups(final boolean[] flag, final int[] band) {
		final int n = flag.length;
		final List<Group> result = new ArrayList<>();
		int i = 0;
		while (i < n) {
			if (i < n - 1 && flag[i]) {
				int j = i;
				while (j < n - 1 && flag[j]) {
					j++;
				}
				result.add(new Group(i, j, band[i], band[j], 0));
				i = j + 1;
			} else {
				i++;
			}
		}
		return result;
	}

	public List<Group> getBraceGroups() {
		return braceGroups;
	}

	public List<Group> getBracketGroups() {
		return bracketGroups;
	}

	public List<Group> getConnectBarsGroups() {
		return connectBarsGroups;
	}

	public int getMaxColumn() {
		return maxColumn;
	}

	public boolean isEmpty() {
		return braceGroups.isEmpty() && bracketGroups.isEmpty() && connectBarsGroups.isEmpty();
	}

	public Group braceGroupOf(final int staffIndex) {
		for (final Group group : braceGroups) {
			if (staffIndex >= group.firstStaff && staffIndex <= group.lastStaff) {
				return group;
			}
		}
		return null;
	}

}
