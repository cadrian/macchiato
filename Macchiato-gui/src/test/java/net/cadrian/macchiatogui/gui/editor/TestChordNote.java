package net.cadrian.macchiatogui.gui.editor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem.StemPosition;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestChordNote {

	@Test
	public void addNoteheadToChordAtLeft() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Chord|Dur:4th|Pos:0,1\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			// [startBar, clef, chord(0,1), note(0), closingbar]
			// cursor just left of the single note (index 3) -> chord at index 2
			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			cursor.setPos(2, scoreEditor.getZoom());

			final var edit = staff.enterChord(cursor, Accidental.NATURAL, scoreEditor.getZoom());
			Assert.assertNotNull(edit);

			final PositionedMusicalElement chord = (PositionedMusicalElement) staff.getElement(2);
			Assert.assertEquals(3, chord.getNoteHeads().size());
			Assert.assertTrue(chord.hasNoteHeadAt(2));
		});
	}

	@Test
	public void addNoteheadWithTieArmTiesOnlyThatMember() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Chord|Dur:4th|Pos:0,1\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			// [startBar, clef, chord(0,1), note(0), closingbar]
			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			cursor.setPos(2, scoreEditor.getZoom());

			final var edit = staff.enterChord(cursor, Accidental.NATURAL, scoreEditor.getZoom(), false, true);
			Assert.assertNotNull(edit);

			final Chord chord = (Chord) scoreEditor.getScore().getStaff(0).getElement(1);
			Assert.assertTrue(chord.isTie(2));
			Assert.assertFalse(chord.isTie(0));
			Assert.assertFalse(chord.isTie(1));
			Assert.assertFalse(chord.isTie());
		});
	}

	@Test
	public void addNoteheadWithSlurArmToSingleNoteConvertsToChord() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			// [startBar, clef, note(0), closingbar] — cursor left of the closing bar
			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			cursor.setPos(2, scoreEditor.getZoom());

			final var edit = staff.enterChord(cursor, Accidental.NATURAL, scoreEditor.getZoom(), true, false);
			Assert.assertNotNull(edit);

			final Chord chord = (Chord) scoreEditor.getScore().getStaff(0).getElement(1);
			Assert.assertTrue(chord.isSlur());
			Assert.assertEquals(2, chord.getPositionCount());

			final StaffEditor rebuilt = scoreEditor.getStaves().get(0);
			Assert.assertEquals(2, ((PositionedMusicalElement) rebuilt.getElement(2)).getNoteHeads().size());
		});
	}

	@Test
	public void addNoteheadWithSlurArmPreservesExistingNoteheads() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Chord|Dur:4th|Pos:0,1\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			cursor.setPos(2, scoreEditor.getZoom());

			final var edit = staff.enterChord(cursor, Accidental.NATURAL, scoreEditor.getZoom(), true, false);
			Assert.assertNotNull(edit);

			final Chord chord = (Chord) scoreEditor.getScore().getStaff(0).getElement(1);
			Assert.assertTrue(chord.isSlur());
			Assert.assertEquals(3, chord.getPositionCount());
			Assert.assertEquals(0.0f, chord.getPosition(0), 0.001f);
			Assert.assertEquals(1.0f, chord.getPosition(1), 0.001f);
			Assert.assertEquals(2.0f, chord.getPosition(2), 0.001f);
		});
	}

	@Test
	public void addNoteheadDoesNothingWhenPitchExists() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Chord|Dur:4th|Pos:0,1\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			cursor.setPos(1, scoreEditor.getZoom()); // pitch 1 already present

			Assert.assertNull(staff.enterChord(cursor, Accidental.NATURAL, scoreEditor.getZoom()));
		});
	}

	@Test
	public void removeNoteheadFromChordAtLeft() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Chord|Dur:4th|Pos:0,1,2\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			cursor.setPos(1, scoreEditor.getZoom()); // remove notehead at pitch 1

			final var edit = staff.removeChordNote(cursor, scoreEditor.getZoom());
			Assert.assertNotNull(edit);

			final PositionedMusicalElement chord = (PositionedMusicalElement) staff.getElement(2);
			Assert.assertEquals(2, chord.getNoteHeads().size());
			Assert.assertFalse(chord.hasNoteHeadAt(1));
		});
	}

	@Test
	public void removeDoesNothingWhenNotAChord() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			// single note (not a chord) -> remove does nothing
			cursor.setPosition(staff, staff.getElement(2).getPosition(), scoreEditor.getZoom());
			Assert.assertNull(staff.removeChordNote(cursor, scoreEditor.getZoom()));
		});
	}

	@Test
	public void oppositeEntryStemDirectionCreatesSplitStemVoice() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Stem=Up\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);
			editor.context.getToolBarActions().setStemDirection(StemDirection.DOWN);

			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			cursor.setPos(2, scoreEditor.getZoom());
			final var edit = staff.enterChord(cursor, Accidental.NATURAL, false, scoreEditor.getZoom(), false, false, StemDirection.DOWN);
			Assert.assertNotNull(edit);

			final Chord model = (Chord) scoreEditor.getScore().getStaff(0).getElement(1);
			Assert.assertEquals(1, model.getPositionCount());
			Assert.assertEquals(1, model.getPosition2Count());
			Assert.assertEquals(2f, model.getPosition2(0), 0.001f);
			final PositionedMusicalElement chordView = (PositionedMusicalElement) staff.getElement(2);
			Assert.assertEquals(2, chordView.getNoteHeads().size());
			Assert.assertEquals(StemPosition.RIGHT, chordView.getNoteHeads().get(0).getStemPosition());
			Assert.assertEquals(StemPosition.LEFT, chordView.getNoteHeads().get(1).getStemPosition());

			edit.undo();
			Assert.assertTrue(scoreEditor.getScore().getStaff(0).getElement(1) instanceof net.cadrian.macchiatogui.nwc.model.Note);
		});
	}

	@Test
	public void differentEntryDurationCreatesSplitStemVoice() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			cursor.setPos(2, scoreEditor.getZoom());
			final var edit = staff.enterChord(cursor, Accidental.NATURAL, false, scoreEditor.getZoom(), false, false,
					StemDirection.AUTO, NoteDuration.HALF);
			Assert.assertNotNull(edit);

			final Chord model = (Chord) scoreEditor.getScore().getStaff(0).getElement(1);
			Assert.assertEquals(1, model.getPositionCount());
			Assert.assertEquals(1, model.getPosition2Count());
			Assert.assertEquals(NoteDuration.HALF, model.getDuration2().getDuration());
			final PositionedMusicalElement chordView = (PositionedMusicalElement) staff.getElement(2);
			Assert.assertEquals(2, chordView.getNoteHeads().size());
			Assert.assertEquals(NoteDuration.HALF,
					chordView.getNoteHeads().get(1).getItemDuration().getDuration());
			Assert.assertEquals(StemPosition.LEFT, chordView.getNoteHeads().get(0).getStemPosition());
			Assert.assertEquals(StemPosition.RIGHT, chordView.getNoteHeads().get(1).getStemPosition());

			edit.undo();
			Assert.assertTrue(scoreEditor.getScore().getStaff(0).getElement(1) instanceof Note);
		});
	}

	@Test
	public void addSecondaryNoteheadToChordAndUndoRedo() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Chord|Dur:4th|Pos:0,1|Opts:Stem=Up\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			cursor.setPos(-3, scoreEditor.getZoom());

			final var edit = staff.enterSecondaryChord(cursor, Accidental.NATURAL, false, scoreEditor.getZoom());
			Assert.assertNotNull(edit);
			final PositionedMusicalElement chordView = (PositionedMusicalElement) staff.getElement(2);
			Assert.assertEquals(3, chordView.getNoteHeads().size());
			Assert.assertEquals(StemPosition.LEFT, chordView.getNoteHeads().get(2).getStemPosition());
			final Chord model = (Chord) scoreEditor.getScore().getStaff(0).getElement(1);
			Assert.assertEquals(1, model.getPosition2Count());
			Assert.assertEquals(-3f, model.getPosition2(0), 0.001f);

			edit.undo();
			Assert.assertEquals(2, chordView.getNoteHeads().size());
			Assert.assertEquals(0, model.getPosition2Count());

			edit.redo();
			Assert.assertEquals(3, chordView.getNoteHeads().size());
			Assert.assertEquals(1, model.getPosition2Count());
		});
	}

	@Test
	public void removeSecondaryNoteheadPreservesPrimaryNotes() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Chord|Dur:4th|Pos:0,1|Opts:Stem=Up|Pos2:-3\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			cursor.setPos(-3, scoreEditor.getZoom());

			final var edit = staff.removeChordNote(cursor, scoreEditor.getZoom());
			Assert.assertNotNull(edit);
			final PositionedMusicalElement chordView = (PositionedMusicalElement) staff.getElement(2);
			Assert.assertEquals(2, chordView.getNoteHeads().size());
			final Chord model = (Chord) scoreEditor.getScore().getStaff(0).getElement(1);
			Assert.assertEquals(0, model.getPosition2Count());
			Assert.assertEquals(2, model.getPositionCount());
		});
	}

	@Test
	public void stemDirectionToggleKeepsSplitStemOpposite() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Chord|Dur:4th|Pos:0,1|Opts:Stem=Up|Pos2:-3\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			staff.restoreSelection(2, 2);
			Assert.assertNotNull(scoreEditor.toggleStemDirectionOnSelection(StemDirection.DOWN));
			final PositionedMusicalElement chordView = (PositionedMusicalElement) staff.getElement(2);
			Assert.assertEquals(StemPosition.LEFT, chordView.getNoteHeads().get(0).getStemPosition());
			Assert.assertEquals(StemPosition.RIGHT, chordView.getNoteHeads().get(2).getStemPosition());
		});
	}

	private static Editor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-chordnote", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> editor[0] = new ScoreEditor("test", score, context, null, null, null));
		// Wait for the background layout to settle so positions are deterministic.
		editor[0].awaitLayout();
		return new Editor(context, editor[0]);
	}

	private record Editor(ApplicationContext context, ScoreEditor editor) {
	}

}