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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefOctaveShift;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.TimeSig;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.Tonic;

public class TestInsertChoices {

	@Test
	public void clefRowsContainAllNwcChoices() {
		final List<List<InsertChoicePopup.Choice<Clef>>> rows = InsertChoices
				.clefRows(new ApplicationContext());
		assertEquals(5, rows.size());
		assertEquals(ClefType.TREBLE, rows.get(0).get(0).value().getType());
		assertEquals(ClefOctaveShift.OCTAVE_UP, rows.get(0).get(1).value().getOctaveShift());
		assertEquals(ClefType.BASS, rows.get(1).get(0).value().getType());
		assertEquals(ClefType.PERCUSSION, rows.get(2).get(0).value().getType());
		assertNull(rows.get(2).get(1));
		assertEquals(ClefType.ALTO, rows.get(3).get(0).value().getType());
		assertEquals(ClefOctaveShift.OCTAVE_DOWN, rows.get(3).get(1).value().getOctaveShift());
		assertEquals(ClefType.TENOR, rows.get(4).get(0).value().getType());
	}

	@Test
	public void keySignatureRowsContainMajorAndMinorKeys() {
		final List<List<InsertChoicePopup.Choice<KeySignature>>> rows = InsertChoices
				.keySignatureRows(new ApplicationContext());
		assertEquals(8, rows.size());
		final KeySignature c = rows.get(0).get(0).value();
		assertEquals(Tonic.C, c.getTonic());
		final KeySignature bb = rows.get(1).get(1).value();
		assertEquals(Tonic.B, bb.getTonic());
		assertEquals(Accidental.FLAT, bb.get('B'));
		assertEquals(Accidental.FLAT, bb.get('E'));
		final KeySignature cs = rows.get(7).get(0).value();
		assertEquals(Tonic.C, cs.getTonic());
		for (final char letter : new char[] { 'F', 'C', 'G', 'D', 'A', 'E', 'B' }) {
			assertEquals(Accidental.SHARP, cs.get(letter));
		}
		final KeySignature cb = rows.get(6).get(1).value();
		for (final char letter : new char[] { 'B', 'E', 'A', 'D', 'G', 'C', 'F' }) {
			assertEquals(Accidental.FLAT, cb.get(letter));
		}
	}

	@Test
	public void timeSignatureRowsContainPresetsAndCustomChoice() {
		final List<List<InsertChoicePopup.Choice<InsertChoices.TimeChoice>>> rows = InsertChoices
				.timeSignatureRows(new ApplicationContext());
		assertEquals(4, rows.size());
		final TimeSignature fourFour = rows.get(0).get(0).value().element();
		assertEquals(TimeSig.STANDARD, fourFour.getSig());
		assertEquals(4, fourFour.getBeats());
		assertEquals(NoteDuration.QUARTER, fourFour.getBeatValue());
		final TimeSignature common = rows.get(0).get(1).value().element();
		assertEquals(TimeSig.COMMON_TIME, common.getSig());
		final TimeSignature cut = rows.get(1).get(1).value().element();
		assertEquals(TimeSig.ALLA_BREVE, cut.getSig());
		final InsertChoices.TimeChoice custom = rows.get(3).get(2).value();
		assertTrue(custom.custom());
		assertNull(custom.element());
	}

	@Test
	public void popupNavigatesGridWithNullCellsAndConfirms() {
		final List<List<InsertChoicePopup.Choice<String>>> rows = new ArrayList<>();
		rows.add(Arrays.asList(choice("a"), choice("b")));
		rows.add(Arrays.asList(choice("c"), null));
		rows.add(Arrays.asList(choice("d"), choice("e")));
		final List<String> selected = new ArrayList<>();
		final InsertChoicePopup<String> popup = new InsertChoicePopup<>(rows, 10, 10, selected::add);
		assertEquals("a", popup.getSelectedValue());
		popup.moveSelection(1, 0);
		assertEquals("b", popup.getSelectedValue());
		popup.moveSelection(1, 0);
		assertEquals("b", popup.getSelectedValue());
		popup.moveSelection(0, 1);
		assertEquals("e", popup.getSelectedValue());
		popup.moveSelection(-1, 0);
		assertEquals("d", popup.getSelectedValue());
		popup.confirmSelection();
		assertEquals(List.of("d"), selected);
		assertFalse(popup.getSelectedValue() == null);
	}

	private static InsertChoicePopup.Choice<String> choice(final String value) {
		return new InsertChoicePopup.Choice<>(value, (g, width, height, foreground) -> {
		});
	}

}
