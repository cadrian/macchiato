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
package net.cadrian.macchiatogui.nwc.parser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicStyle;
import net.cadrian.macchiatogui.nwc.model.DynamicVariance;
import net.cadrian.macchiatogui.nwc.model.DynamicVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestArticulationParsing {

	private static Score parse(final String... content) throws IOException {
		final Path file = Files.createTempFile("macchiato-test", ".nwctxt");
		final StringBuilder text = new StringBuilder("!NoteWorthyComposer(2.751)\n");
		for (final String line : content) {
			text.append(line).append('\n');
		}
		text.append("!NoteWorthyComposer-End\n");
		Files.write(file, text.toString().getBytes(StandardCharsets.UTF_8));
		return new NwcModelBuilder(file.toString()).read();
	}

	private static SoundingElement element(final Score score, final int index) {
		final Staff staff = score.getStaff(0);
		int sounding = 0;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final SoundingElement element) {
				if (sounding == index) {
					return element;
				}
				sounding++;
			}
		}
		throw new IllegalStateException("not enough sounding elements");
	}

	@Test
	public void testDurStaccatoAccent() throws IOException {
		final Score score = parse("|AddStaff|Name:\"T\"", "|Clef|Type:Treble", "|Note|Dur:8th,Staccato,Accent|Pos:0");
		final SoundingElement note = element(score, 0);
		assertTrue(note.isArticulation(Articulation.STACCATO));
		assertTrue(note.isArticulation(Articulation.ACCENT));
		assertFalse(note.isArticulation(Articulation.TENUTO));
	}

	@Test
	public void testDurTenutoStaccatissimo() throws IOException {
		final Score score = parse("|AddStaff|Name:\"T\"", "|Clef|Type:Treble", "|Note|Dur:4th,Tenuto|Pos:0",
				"|Note|Dur:4th,Staccatissimo|Pos:1");
		assertTrue(element(score, 0).isArticulation(Articulation.TENUTO));
		assertTrue(element(score, 1).isArticulation(Articulation.STACCATISSIMO));
	}

	@Test
	public void testDurMarcato() throws IOException {
		final Score score = parse("|AddStaff|Name:\"T\"", "|Clef|Type:Treble", "|Note|Dur:16th,Slur,Marcato|Pos:4");
		final SoundingElement note = element(score, 0);
		assertTrue(note.isArticulation(Articulation.MARCATO));
		assertTrue(note.isSlur());
	}

	@Test
	public void testDottedDoubleDottedAndGrace() throws IOException {
		final Score score = parse("|AddStaff|Name:\"T\"", "|Clef|Type:Treble",
				"|Note|Dur:4th,Dotted,Grace,Accent|Pos:0", "|Rest|Dur:8th,DblDotted",
				"|Note|Dur:16th,DblDotted,Tenuto|Pos:2");
		final SoundingElement first = element(score, 0);
		assertTrue(first.isGrace());
		assertTrue(first.isArticulation(Articulation.ACCENT));
		assertEquals(1, first.getDuration().getDotted());
		final Staff staff = score.getStaff(0);
		final Rest rest = (Rest) staff.getElement(2);
		assertEquals(2, rest.getDuration().getDotted());
		final SoundingElement last = element(score, 1);
		assertEquals(2, last.getDuration().getDotted());
		assertTrue(last.isArticulation(Articulation.TENUTO));
	}

	@Test
	public void testDynamicOverridesAndVariance() throws IOException {
		final Score score = parse("|AddStaff|Name:\"T\"", "|Clef|Type:Treble",
				"|Dynamic|Style:p|Opts:Velocity=55,Volume=80|Pos:2",
				"|DynamicVariance|Style:Crescendo|Pos:5|Visibility:Never",
				"|Note|Dur:4th|Pos:0|Opts:Crescendo",
				"|Note|Dur:4th|Pos:0|Opts:Diminuendo");
		final Staff staff = score.getStaff(0);
		final Dynamic dynamic = (Dynamic) staff.getElement(1);
		assertTrue(dynamic.isVelocityOverridden());
		assertEquals(55, dynamic.getVelocityOverride().intValue());
		assertTrue(dynamic.isVolumeOverridden());
		assertEquals(80, dynamic.getVolumeOverride().intValue());
		final DynamicVariance variance = (DynamicVariance) staff.getElement(2);
		assertEquals(DynamicVarianceStyle.CRESCENDO, variance.getStyle());
		assertEquals(5f, variance.getPosition(0), 0f);
		assertEquals(Visibility.NEVER, variance.getVisibility());
		assertEquals(HairPin.CRESCENDO, ((SoundingElement) element(score, 0)).getHairPin());
		assertEquals(HairPin.DIMINUENDO, ((SoundingElement) element(score, 1)).getHairPin());
	}

	@Test
	public void testChordDurArticulations() throws IOException {
		final Score score = parse("|AddStaff|Name:\"T\"", "|Clef|Type:Treble", "|Chord|Dur:4th,Staccato|Pos:0,2");
		final SoundingElement chord = element(score, 0);
		assertTrue(chord.isArticulation(Articulation.STACCATO));
		assertFalse(chord.isArticulation(Articulation.ACCENT));
	}

}
