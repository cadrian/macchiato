/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.mgz;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestRestChordMgz {

	@Test
	public void restChordRoundTrip() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		final RestChord restChord = new RestChord();
		final Chord chord = restChord.getChord();
		final var primary = new Duration();
		primary.setDuration(NoteDuration.QUARTER);
		chord.setDuration(primary);
		final var secondary = new Duration();
		secondary.setDuration(NoteDuration.HALF);
		chord.setDuration2(secondary);
		chord.setPosition2(0, 2f);
		chord.setAccidental2(0, Accidental.SHARP);
		staff.addElement(restChord);
		score.addStaff(staff);
		final Path path = Files.createTempFile("macchiato-restchord-mgz", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of()), path);
			final RestChord read = (RestChord) new MgzScoreReader().read(path).score().getStaff(0).getElement(0);
			assertEquals(NoteDuration.QUARTER, read.getChord().getDuration().getDuration());
			assertEquals(NoteDuration.HALF, read.getChord().getDuration2().getDuration());
			assertEquals(2f, read.getChord().getPosition2(0), 0.001f);
			assertEquals(Accidental.SHARP, read.getChord().getAccidental2(0));
		} finally {
			Files.deleteIfExists(path);
		}
	}

}
