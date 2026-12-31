/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.parser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class TestRestChordParsing {

	@Test
	public void parsesRestChordFields() throws Exception {
		final Path fixture = Path.of(TestRestChordParsing.class.getResource("/nwc/restchord.nwctxt").toURI());
		final Score score = new NwcModelBuilder(fixture.toString()).read();
		final RestChord restChord = (RestChord) score.getStaff(0).getElement(0);
		final Chord chord = restChord.getChord();
		assertEquals(NoteDuration.QUARTER, chord.getDuration().getDuration());
		assertEquals(1, chord.getDuration().getDotted());
		assertEquals(NoteDuration.HALF, chord.getDuration2().getDuration());
		assertEquals(1, chord.getDuration2().getDotted());
		assertEquals(Accidental.SHARP, chord.getAccidental2(0));
		assertEquals(StemDirection.UP, chord.getStemDirection());
		assertTrue(chord.isArticulationsOnStem());
	}

}
