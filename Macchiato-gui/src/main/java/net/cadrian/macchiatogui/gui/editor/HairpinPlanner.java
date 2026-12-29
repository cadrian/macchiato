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

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.element.HairpinElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicVariance;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Derives hairpin spans from model elements. Used by the editor builder and by
 * incremental hairpin edits so both paths share the same run rules.
 */
final class HairpinPlanner {

	private final MusicFont musicFont;
	private final List<HairpinElement> hairpins = new ArrayList<>();
	private HairPin currentHairpin;
	private PositionedMusicalElement hairpinFirst;
	private PositionedMusicalElement hairpinLast;
	private float hairpinPos;
	private Float lastControlPos;

	HairpinPlanner(final MusicFont musicFont) {
		this.musicFont = musicFont;
	}

	void onSounding(final SoundingElement sounding, final PositionedMusicalElement view) {
		final HairPin hairPin = sounding.getHairPin();
		if (hairPin == null) {
			flushHairpin();
			return;
		}
		if (currentHairpin == hairPin) {
			hairpinLast = view;
			return;
		}
		flushHairpin();
		currentHairpin = hairPin;
		hairpinFirst = view;
		hairpinLast = view;
		hairpinPos = lastControlPos != null ? lastControlPos : 0f;
	}

	void onRest() {
		flushHairpin();
	}

	void onControl(final float position) {
		lastControlPos = position;
	}

	List<HairpinElement> finish() {
		flushHairpin();
		return List.copyOf(hairpins);
	}

	private void flushHairpin() {
		if (currentHairpin != null) {
			hairpins.add(new HairpinElement(musicFont, currentHairpin, hairpinFirst, hairpinLast, hairpinPos));
			currentHairpin = null;
			hairpinFirst = null;
			hairpinLast = null;
		}
	}

	static List<HairpinElement> plan(final StaffEditor staff) {
		final HairpinPlanner planner = new HairpinPlanner(staff.getMusicFont());
		final Staff model = staff.getModelStaff();
		if (model != null) {
			final int count = model.getElementsCount();
			for (int i = 0; i < count; i++) {
				final VisibleElement element = model.getElement(i);
				if (element instanceof final SoundingElement sounding) {
					final MusicalElement view = staff.findViewElement(sounding);
					if (view instanceof final PositionedMusicalElement positioned) {
						planner.onSounding(sounding, positioned);
					}
				} else if (element instanceof Rest) {
					planner.onRest();
				} else if (element instanceof final Dynamic dynamic) {
					planner.onControl(dynamic.getPosition(0));
				} else if (element instanceof final Mpc mpc) {
					planner.onControl(mpc.getPosition(0));
				} else if (element instanceof final TempoVariance tempoVariance) {
					planner.onControl(tempoVariance.getPosition(0));
				} else if (element instanceof final DynamicVariance dynamicVariance) {
					planner.onControl(dynamicVariance.getPosition(0));
				}
			}
		}
		return planner.finish();
	}

}
