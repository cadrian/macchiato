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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class TestSlurTieArc {

	@Test
	public void testForcedDirectionWins() {
		assertTrue(SlurTieArc.computeAbove(Boolean.TRUE, Boolean.TRUE, 5));
		assertFalse(SlurTieArc.computeAbove(Boolean.FALSE, Boolean.FALSE, -5));
	}

	@Test
	public void testOppositeStem() {
		// stem up -> arc below
		assertFalse(SlurTieArc.computeAbove(null, Boolean.TRUE, 5));
		// stem down -> arc above
		assertTrue(SlurTieArc.computeAbove(null, Boolean.FALSE, -5));
	}

	@Test
	public void testStemlessPitchRule() {
		// at or above the middle line -> arc below
		assertFalse(SlurTieArc.computeAbove(null, null, 0));
		assertFalse(SlurTieArc.computeAbove(null, null, 3));
		// below the middle line -> arc above
		assertTrue(SlurTieArc.computeAbove(null, null, -1));
	}

}
