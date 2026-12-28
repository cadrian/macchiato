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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.LyricSyllableMode;
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.LyricsAlignment;
import net.cadrian.macchiatogui.nwc.model.LyricsPlacement;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestLyricsRendering {

	@Test
	public void attachesSyllablesToDefaultNotesAndSkipsRestAndUnderscore() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n"
				+ "|Lyrics|Placement:Bottom|Align:Standard Rules|Offset:0\n"
				+ "|Lyric1|Text:\"La-la _ do\"\n"
				+ "|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Rest|Dur:4th\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final PositionedMusicalElement n1 = findNote(staff, 0);
			final PositionedMusicalElement n2 = findNote(staff, 1);
			final PositionedMusicalElement rest = findRest(staff);
			final PositionedMusicalElement n3 = findNote(staff, 2);
			final PositionedMusicalElement n4 = findNote(staff, 3);
			assertEquals("La", n1.getLyrics().get(0).text());
			assertTrue(n1.getLyrics().get(0).hyphenAfter());
			assertEquals("la", n2.getLyrics().get(0).text());
			assertTrue(rest.getLyrics().isEmpty());
			assertTrue(n3.getLyrics().get(0).skip());
			assertEquals("do", n4.getLyrics().get(0).text());
			assertTrue(staff.getLyricsBottomExtraHeight(editor.getZoom()) > 0);
			assertEquals(0, staff.getLyricsTopExtraHeight(editor.getZoom()), 0.001);
		});
	}

	@Test
	public void respectsNeverAlwaysTieAndSlurRules() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n"
				+ "|Lyrics|Placement:Bottom|Align:Standard Rules|Offset:0\n"
				+ "|Lyric1|Text:\"A B C D E\"\n"
				+ "|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Lyric=Never\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Slur=Upward\n"
				+ "|Note|Dur:4th|Pos:0\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Tie=Upward\n"
				+ "|Note|Dur:4th|Pos:0\n"
				+ "|Rest|Dur:4th|Opts:Lyric=Always\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			assertTrue(findNote(staff, 0).getLyrics().isEmpty());
			assertEquals("A", findNote(staff, 1).getLyrics().get(0).text());
			assertTrue(findNote(staff, 2).getLyrics().isEmpty());
			assertEquals("B", findNote(staff, 3).getLyrics().get(0).text());
			assertTrue(findNote(staff, 4).getLyrics().isEmpty());
			assertEquals("C", findRest(staff).getLyrics().get(0).text());
			assertEquals("D", findNote(staff, 5).getLyrics().get(0).text());
		});
	}

	@Test
	public void hyphenatedSyllableWidthsAreReservedByLayout() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n"
				+ "|Lyrics|Placement:Bottom|Align:Standard Rules|Offset:0\n"
				+ "|Lyric1|Text:\"n'ex-is-tais\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:8th|Pos:0\n|Note|Dur:8th|Pos:0\n|Note|Dur:8th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final PositionedMusicalElement n1 = findNote(staff, 0);
			final PositionedMusicalElement n2 = findNote(staff, 1);
			final PositionedMusicalElement n3 = findNote(staff, 2);
			final double zoom = editor.getZoom();
			assertTrue(n1.getPosition() + n1.getLyricRightExtent(false, zoom)
					<= n2.getPosition() + n2.getLyricLeftExtent(false, zoom) + 0.01);
			assertTrue(n2.getPosition() + n2.getLyricRightExtent(false, zoom)
					<= n3.getPosition() + n3.getLyricLeftExtent(false, zoom) + 0.01);
		});
	}

	@Test
	public void wordSpacingIsReservedBetweenWords() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n"
				+ "|Lyrics|Placement:Bottom|Align:Standard Rules|Offset:0\n"
				+ "|Lyric1|Text:\"tais pas\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:8th|Pos:0\n|Note|Dur:8th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final PositionedMusicalElement n1 = findNote(staff, 0);
			final PositionedMusicalElement n2 = findNote(staff, 1);
			final double zoom = editor.getZoom();
			assertTrue(n1.getLyrics().get(0).spaceAfter());
			assertTrue(n1.getPosition() + n1.getLyricRightExtent(false, zoom)
					< n2.getPosition() + n2.getLyricLeftExtent(false, zoom));
		});
	}

	@Test
	public void negativeBottomOffsetMovesLyricsFurtherBelowBoundary() throws Exception {
		final ScoreEditor zero = build("|AddStaff|Name:\"S\"\n"
				+ "|StaffProperties|Visible:Y|BoundaryTop:20|BoundaryBottom:15|Lines:5\n"
				+ "|Lyrics|Placement:Bottom|Align:Standard Rules|Offset:0\n"
				+ "|Lyric1|Text:\"la\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n");
		final ScoreEditor negative = build("|AddStaff|Name:\"S\"\n"
				+ "|StaffProperties|Visible:Y|BoundaryTop:20|BoundaryBottom:15|Lines:5\n"
				+ "|Lyrics|Placement:Bottom|Align:Standard Rules|Offset:-2\n"
				+ "|Lyric1|Text:\"la\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final double zeroExtra = zero.getStaves().get(0).getLyricsBottomExtraHeight(zero.getZoom());
			final double negativeExtra = negative.getStaves().get(0).getLyricsBottomExtraHeight(negative.getZoom());
			assertTrue(negativeExtra > zeroExtra);
		});
	}

	@Test
	public void editLyricsUndoesAndPersistsLineCount() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Lyrics updated = new Lyrics();
			updated.setPlacement(LyricsPlacement.TOP);
			updated.setAlignment(LyricsAlignment.START);
			updated.setOffset(2);
			updated.setLineCount(2);
			updated.setLyrics(0, "One");
			updated.setLyrics(1, "Two");
			final UndoableEdit edit = editor.editLyrics(updated);
			assertNotNull(edit);
			final Lyrics read = editor.getScore().getStaff(0).getLyrics();
			assertEquals(LyricsPlacement.TOP, read.getPlacement());
			assertEquals(LyricsAlignment.START, read.getAlignment());
			assertEquals(2, read.getOffset());
			assertEquals(2, read.getLyricsCount());
			assertEquals("One", read.getLyrics(0));
			assertEquals("Two", read.getLyrics(1));
			final StaffEditor staff = editor.getStaves().get(0);
			assertTrue(staff.getLyricsTopExtraHeight(editor.getZoom()) > 0);
			edit.undo();
			final Lyrics undone = editor.getScore().getStaff(0).getLyrics();
			assertEquals(0, undone.getLyricsCount());
			assertEquals(LyricsPlacement.BOTTOM, undone.getPlacement());
			edit.redo();
			assertEquals(2, editor.getScore().getStaff(0).getLyrics().getLyricsCount());
		});
	}

	@Test
	public void lyricSyllableModeRoundTrips() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Lyric=Never\n|Rest|Dur:4th|Opts:Lyric=Always\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final Note note = (Note) findNote(staff, 0).getModelElement();
			final Rest rest = (Rest) findRest(staff).getModelElement();
			assertEquals(LyricSyllableMode.NEVER, note.getLyricSyllableMode());
			assertEquals(LyricSyllableMode.ALWAYS, rest.getLyricSyllableMode());
			final Lyrics lyrics = new Lyrics();
			lyrics.setLineCount(1);
			lyrics.setLyrics(0, "no");
			editor.editLyrics(lyrics);
			assertNull(findNote(editor.getStaves().get(0), 0).getLyrics().stream().findFirst().orElse(null));
		});
	}

	private static PositionedMusicalElement findNote(final StaffEditor staff, final int noteIndex) {
		int seen = 0;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final PositionedMusicalElement positioned
					&& positioned.getModelElement() instanceof SoundingElement) {
				if (seen == noteIndex) {
					return positioned;
				}
				seen++;
			}
		}
		throw new AssertionError("note not found: " + noteIndex);
	}

	private static PositionedMusicalElement findRest(final StaffEditor staff) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final PositionedMusicalElement positioned
					&& positioned.getModelElement() instanceof Rest) {
				return positioned;
			}
		}
		throw new AssertionError("rest not found");
	}

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-lyrics", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> {
			editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null);
		});
		editor[0].awaitLayout();
		return editor[0];
	}

}
