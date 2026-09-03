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
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.cadrian.macchiatogui.nwc.model.Articulation;

/**
 * Articulation glyph logic for a sounding element: which articulations are
 * drawable, in which stacking order, which SMuFL glyph to use, and on which
 * side of the note they go. Pure logic, no drawing (see
 * PositionedMusicalElement.drawArticulations).
 */
public class ArticulationItem {

	/** Stacking order from the notehead outward (Gould, Behind Bars). */
	private static final List<Articulation> DRAW_ORDER = List.of(Articulation.STACCATO, Articulation.STACCATISSIMO,
			Articulation.TENUTO, Articulation.ACCENT, Articulation.MARCATO);

	private static final Map<Articulation, String> GLYPHS = new EnumMap<>(Articulation.class);
	static {
		GLYPHS.put(Articulation.STACCATO, "articStaccato");
		GLYPHS.put(Articulation.STACCATISSIMO, "articStaccatissimo");
		GLYPHS.put(Articulation.TENUTO, "articTenuto");
		GLYPHS.put(Articulation.ACCENT, "articAccent");
		GLYPHS.put(Articulation.MARCATO, "articMarcato");
	}

	/**
	 * Drawable articulations in stacking order. GRACE is excluded (grace-note
	 * rendering is a separate feature), SLUR never lands in the articulation
	 * set (the parser diverts it to the slur flag).
	 */
	public static List<Articulation> drawable(final Collection<Articulation> articulations) {
		final List<Articulation> result = new ArrayList<>();
		for (final Articulation articulation : DRAW_ORDER) {
			if (articulations.contains(articulation)) {
				result.add(articulation);
			}
		}
		return result;
	}

	/** SMuFL glyph name for the articulation on the given side. */
	public static String glyphName(final Articulation articulation, final boolean above) {
		return GLYPHS.get(articulation) + (above ? "Above" : "Below");
	}

	/**
	 * Side of the articulation, near the note head: opposite the stem (stem
	 * up → below the note head, stem down → above). Stemless (whole notes):
	 * the pitch rule — a note at or above the middle line gets the articulation
	 * below, a note below the middle line gets it above (same rule as
	 * SlurTieArc.computeAbove for stemless notes).
	 */
	public static boolean isAbove(final boolean stemUp, final boolean stemDown, final int furthestPosition) {
		if (stemDown) {
			return true;
		}
		if (stemUp) {
			return false;
		}
		return furthestPosition < 0;
	}

	private ArticulationItem() {
	}

}
