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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Articulation;

public class TestArticulationItem {

	@Test
	public void testDrawableFiltersGraceAndSlur() {
		final Set<Articulation> all = EnumSet.allOf(Articulation.class);
		final List<Articulation> drawable = ArticulationItem.drawable(all);
		assertFalse(drawable.contains(Articulation.GRACE));
		assertFalse(drawable.contains(Articulation.SLUR));
		assertEquals(5, drawable.size());
	}

	@Test
	public void testDrawableStackingOrder() {
		final Set<Articulation> articulations = EnumSet.of(Articulation.ACCENT, Articulation.TENUTO,
				Articulation.STACCATO, Articulation.STACCATISSIMO, Articulation.MARCATO);
		assertEquals(List.of(Articulation.STACCATO, Articulation.STACCATISSIMO, Articulation.TENUTO,
				Articulation.ACCENT, Articulation.MARCATO), ArticulationItem.drawable(articulations));
	}

	@Test
	public void testGlyphNames() {
		assertEquals("articStaccatoAbove", ArticulationItem.glyphName(Articulation.STACCATO, true));
		assertEquals("articStaccatoBelow", ArticulationItem.glyphName(Articulation.STACCATO, false));
		assertEquals("articAccentAbove", ArticulationItem.glyphName(Articulation.ACCENT, true));
		assertEquals("articTenutoBelow", ArticulationItem.glyphName(Articulation.TENUTO, false));
		assertEquals("articStaccatissimoAbove", ArticulationItem.glyphName(Articulation.STACCATISSIMO, true));
		assertEquals("articMarcatoAbove", ArticulationItem.glyphName(Articulation.MARCATO, true));
		assertEquals("articMarcatoBelow", ArticulationItem.glyphName(Articulation.MARCATO, false));
	}

	@Test
	public void testSide() {
		// opposite the stem, near the note head
		assertFalse(ArticulationItem.isAbove(StemPresence.UP, 0));
		assertTrue(ArticulationItem.isAbove(StemPresence.DOWN, 0));
		// two-stem chord: above
		assertTrue(ArticulationItem.isAbove(StemPresence.BOTH, 0));
		// stemless: pitch rule, same as slurs on whole notes
		assertTrue(ArticulationItem.isAbove(StemPresence.NONE, -2));
		assertFalse(ArticulationItem.isAbove(StemPresence.NONE, 0));
		assertFalse(ArticulationItem.isAbove(StemPresence.NONE, 3));
	}

}
