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
package net.cadrian.macchiatogui.gui.print;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.MusicalElement;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.UserObjectClass;

/**
 * Builds synthetic running clef/key/time elements for system starts and
 * computes their reserved width.
 */
public final class SystemStartElements {

	/** Gap between the bare left system barline and the system-start clef. */
	private static final double START_GAP_FACTOR = 0.25;

	public record Starts(Map<Integer, List<MusicalElement>> elementsByStaff, Map<Integer, Double> widthByStaff,
			double maxWidth) {
	}

	private SystemStartElements() {
		// utility class
	}

	public static double startGap(final double zoom) {
		return zoom * START_GAP_FACTOR;
	}

	public static Starts build(final List<StaffEditor> staves, final SystemStartState startState,
			final long startTick, final double zoom) {
		return build(staves, startState, startTick, zoom, null);
	}

	public static Starts build(final List<StaffEditor> staves, final SystemStartState startState,
			final long startTick, final double zoom, final BarStyle openRepeatAtStart) {
		final Map<Integer, List<MusicalElement>> elementsByStaff = new HashMap<>();
		final Map<Integer, Double> widthByStaff = new HashMap<>();
		final double leftGap = startGap(zoom);
		double maxWidth = leftGap;
		for (final StaffEditor staff : staves) {
			final int index = staff.getIndex();
			final StaffStartState state = startState == null || index < 0 || index >= startState.staves().size()
					? null : startState.staves().get(index);
			final MusicFont musicFont = staff.getMusicFont();
			final List<MusicalElement> elements = new ArrayList<>();
			double width = leftGap;
			final ClefElement clefElement = new ClefElement(startTick, musicFont,
					state == null ? new net.cadrian.macchiatogui.nwc.model.Clef() : state.clef(), false);
			clefElement.setStaff(staff);
			if (state != null && state.clefSeen() && !state.clefAuthoredAtStart()) {
				elements.add(clefElement);
				width += clefElement.getPreferredWidth(true, zoom) + zoom * 0.1;
			}
			if (state != null && state.keySeen() && !state.keyAuthoredAtStart()) {
				final KeySignatureElement keyElement = new KeySignatureElement(startTick, musicFont,
						state.keySignature());
				keyElement.setStaff(staff);
				keyElement.setClef(clefElement);
				final double keyWidth = keyElement.getPreferredWidth(true, zoom);
				if (keyWidth > 0) {
					elements.add(keyElement);
					width += keyWidth + zoom * 0.1;
				}
			}
			if (state != null && state.timeSeen() && startState.firstSystem() && !state.timeAuthoredAtStart()) {
				final TimeSignatureElement timeElement = new TimeSignatureElement(startTick, musicFont,
						state.timeSignature());
				timeElement.setStaff(staff);
				final double timeWidth = timeElement.getPreferredWidth(true, zoom);
				if (timeWidth > 0) {
					elements.add(timeElement);
					width += timeWidth + zoom * 0.1;
				}
			}
			if (openRepeatAtStart != null) {
				final Bar openRepeatBar = new Bar();
				openRepeatBar.setStyle(openRepeatAtStart);
				final BarElement barElement = new BarElement(startTick, musicFont, openRepeatBar);
				barElement.setStaff(staff);
				elements.add(barElement);
				width += barElement.getPreferredWidth(true, zoom) + zoom * 0.1;
			}
			final UserObjectElement staffSig = staffSignatureAt(staff, startTick);
			if (staffSig != null) {
				elements.add(staffSig);
				width += staffSig.getPreferredWidth(true, zoom) + zoom * 0.1;
			}
			elements.addAll(activeSpansAt(staff, startTick));
			if (!elements.isEmpty()) {
				elementsByStaff.put(index, elements);
			}
			widthByStaff.put(index, width);
			maxWidth = Math.max(maxWidth, width);
		}
		return new Starts(elementsByStaff, widthByStaff, maxWidth);
	}

	private static List<UserObjectElement> activeSpansAt(final StaffEditor staff, final long startTick) {
		final List<UserObjectElement> result = new ArrayList<>();
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final UserObjectElement user
					&& user.getModelElement().getObjectClass() == UserObjectClass.SPAN
					&& user.getStartTime() < startTick) {
				final long endTick = user.getSpanEndTick();
				if (endTick >= startTick) {
					final UserObjectElement copy = user.copyAt(startTick);
					copy.setStaff(staff);
					result.add(copy);
				}
			}
		}
		return result;
	}

	private static UserObjectElement staffSignatureAt(final StaffEditor staff, final long startTick) {
		UserObjectElement latest = null;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final UserObjectElement user
					&& user.getModelElement().getObjectClass() == UserObjectClass.STAFF_SIG
					&& user.getStartTime() <= startTick) {
				if (latest == null || user.getStartTime() >= latest.getStartTime()) {
					latest = user;
				}
			}
		}
		if (latest == null || latest.getStartTime() == startTick) {
			return null;
		}
		final UserObjectElement copy = latest.copyAt(startTick);
		copy.setStaff(staff);
		return copy;
	}

}
