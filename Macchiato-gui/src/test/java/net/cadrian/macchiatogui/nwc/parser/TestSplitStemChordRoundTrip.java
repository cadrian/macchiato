/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.parser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.mgz.MgzScoreReader;
import net.cadrian.macchiatogui.nwc.mgz.MgzScoreWriter;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;

public class TestSplitStemChordRoundTrip {

	@Test
	public void nwctxtRoundTripPreservesSecondaryWithAndWithoutDuration2() throws Exception {
		final Path input = Files.createTempFile("macchiato-split-stem", ".nwctxt");
		final Score score;
		try {
			Files.writeString(input, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n"
					+ "|Clef|Type:Treble\n"
					+ "|Chord|Dur:4th|Pos:0|Pos2:-3\n"
					+ "|Chord|Dur:4th|Pos:1|Opts:Stem=Down|Dur2:8th|Pos2:#2^\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(input.toString()).read();
		} finally {
			Files.deleteIfExists(input);
		}

		final Chord first = (Chord) score.getStaff(0).getElement(1);
		assertNull(first.getDuration2());
		assertEquals(1, first.getPosition2Count());
		assertEquals(-3f, first.getPosition2(0), 0.001f);

		final Chord second = (Chord) score.getStaff(0).getElement(2);
		assertNotNull(second.getDuration2());
		assertEquals(NoteDuration.EIGHTH, second.getDuration2().getDuration());
		assertEquals(Accidental.SHARP, second.getAccidental2(0));
		assertTrue(second.isTie2(0));

		final String written = NwctxtModelWriter.writeText(score);
		assertTrue(written.contains("Pos2:-3"));
		assertTrue(written.contains("Dur2:8th"));
		final Path reparsed = Files.createTempFile("macchiato-split-stem-reparse", ".nwctxt");
		final Score roundTripped;
		try {
			Files.writeString(reparsed, written, StandardCharsets.UTF_8);
			roundTripped = new NwcModelBuilder(reparsed.toString()).read();
		} finally {
			Files.deleteIfExists(reparsed);
		}
		final Chord secondRoundTrip = (Chord) roundTripped.getStaff(0).getElement(2);
		assertEquals(NoteDuration.EIGHTH, secondRoundTrip.getDuration2().getDuration());
		assertEquals(Accidental.SHARP, secondRoundTrip.getAccidental2(0));
		assertTrue(secondRoundTrip.isTie2(0));
	}

	@Test
	public void mgzRoundTripPreservesSecondaryWithAndWithoutDuration2() throws Exception {
		final Path input = Files.createTempFile("macchiato-split-stem", ".nwctxt");
		final Score score;
		try {
			Files.writeString(input, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n"
					+ "|Clef|Type:Treble\n"
					+ "|Chord|Dur:4th|Pos:0|Pos2:-3\n"
					+ "|Chord|Dur:4th|Pos:1|Opts:Stem=Down|Dur2:8th|Pos2:#2^\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(input.toString()).read();
		} finally {
			Files.deleteIfExists(input);
		}
		final Path path = Files.createTempFile("macchiato-split-stem", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of()), path);
			final Score read = new MgzScoreReader().read(path).score();
			final Chord first = (Chord) read.getStaff(0).getElement(1);
			assertNull(first.getDuration2());
			assertEquals(1, first.getPosition2Count());
			assertEquals(-3f, first.getPosition2(0), 0.001f);
			final Chord second = (Chord) read.getStaff(0).getElement(2);
			assertEquals(NoteDuration.EIGHTH, second.getDuration2().getDuration());
			assertEquals(Accidental.SHARP, second.getAccidental2(0));
			assertTrue(second.isTie2(0));
		} finally {
			Files.deleteIfExists(path);
		}
	}

}
