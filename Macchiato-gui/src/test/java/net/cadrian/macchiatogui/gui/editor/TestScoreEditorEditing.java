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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicVariance;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.gui.editor.element.HairpinElement;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestScoreEditorEditing {

	@Test
	public void noteInsertAndRemoveReflectInModelAndUndo() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final int before = editor.getScore().getStaff(0).getElementsCount();

			Assert.assertNotNull(editor.enterNote());
			Assert.assertEquals(before + 1, editor.getScore().getStaff(0).getElementsCount());

			editor.undo();
			Assert.assertEquals(before, editor.getScore().getStaff(0).getElementsCount());

			editor.redo();
			Assert.assertEquals(before + 1, editor.getScore().getStaff(0).getElementsCount());
		});
	}

	@Test
	public void removeLeftReflectInModel() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final int before = editor.getScore().getStaff(0).getElementsCount();

			// move to the first note and remove the clef behind it
			editor.cursorRight();
			editor.cursorRight();
			Assert.assertNotNull(editor.removeLeftElement());
			Assert.assertEquals(before - 1, editor.getScore().getStaff(0).getElementsCount());
		});
	}

	@Test
	public void armedSlurAndTieApplyToNextEnteredNote() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			settings.context().getToolBarActions().setSlur(true);
			settings.context().getToolBarActions().setTie(true);

			Assert.assertNotNull(editor.enterNote());
			final Note inserted = (Note) editor.getScore().getStaff(0).getElement(0);
			Assert.assertTrue(inserted.isSlur());
			Assert.assertTrue(inserted.isTie(0));
			Assert.assertFalse("legacy whole-element tie flag must stay canonical false", inserted.isTie());

			editor.undo();
			Assert.assertEquals(2, editor.getScore().getStaff(0).getElementsCount());
		});
	}

	@Test
	public void slurSelectionTogglesNotesOffAndOn() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 4); // the three notes, skipping bar 0 and clef 1
			Assert.assertFalse(editor.isSlurOnSelection());

			Assert.assertNotNull(editor.toggleSlurOnSelection());
			for (int i = 1; i <= 3; i++) {
				Assert.assertTrue(((Note) editor.getScore().getStaff(0).getElement(i)).isSlur());
			}
			Assert.assertTrue(editor.isSlurOnSelection());

			Assert.assertNotNull(editor.toggleSlurOnSelection());
			for (int i = 1; i <= 3; i++) {
				Assert.assertFalse(((Note) editor.getScore().getStaff(0).getElement(i)).isSlur());
			}
			Assert.assertFalse(editor.isSlurOnSelection());
		});
	}

	@Test
	public void slurArmedWhileActiveDrawsArcBetweenEnteredNotes() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n");
		final ScoreEditor editor = settings.editor();
		SwingUtilities.invokeAndWait(() -> {
			settings.context().getToolBarActions().setSlur(true);
			Assert.assertNotNull(editor.enterNote());
		});
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> Assert.assertNotNull(editor.enterNote()));
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final PositionedMusicalElement first = (PositionedMusicalElement) staff.getElement(1);
			final PositionedMusicalElement second = (PositionedMusicalElement) staff.getElement(2);
			Assert.assertEquals(1, first.getOutgoingSlurTies().size());
			Assert.assertEquals(1, second.getIncomingSlurTies().size());
		});
	}

	@Test
	public void chordSlurPreservesNoteheads() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Chord|Dur:4th|Pos:0,1,2\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 2); // the chord

			Assert.assertNotNull(editor.toggleSlurOnSelection());

			final Chord chord = (Chord) editor.getScore().getStaff(0).getElement(1);
			Assert.assertEquals(3, chord.getPositionCount());
			final StaffEditor rebuilt = editor.getStaves().get(0);
			Assert.assertEquals(3, ((PositionedMusicalElement) rebuilt.getElement(2)).getNoteHeads().size());
		});
	}

	@Test
	public void partialChordTieSelectionActionUnsets() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Chord|Dur:4th|Pos:0^,1\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 2); // the chord, skipping bar 0 and clef 1

			final Chord chord = (Chord) editor.getScore().getStaff(0).getElement(1);
			Assert.assertTrue(chord.isTie(0));
			Assert.assertFalse(chord.isTie(1));
			Assert.assertFalse(editor.isTieOnSelection());

			Assert.assertNotNull(editor.toggleTieOnSelection());
			Assert.assertFalse(chord.isTie(0));
			Assert.assertFalse(chord.isTie(1));
		});
	}

	@Test
	public void tieSelectionTogglesNotesOffAndOn() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 4); // the three notes, skipping bar 0 and clef 1
			Assert.assertFalse(editor.isTieOnSelection());

			Assert.assertNotNull(editor.toggleTieOnSelection());
			// multi-note selection: only matching adjacent noteheads are tied;
			// the last selected note stays untied
			for (int i = 1; i <= 2; i++) {
				Assert.assertTrue(((Note) editor.getScore().getStaff(0).getElement(i)).isTie(0));
			}
			Assert.assertFalse(((Note) editor.getScore().getStaff(0).getElement(3)).isTie(0));
			Assert.assertFalse(editor.isTieOnSelection());

			Assert.assertNotNull(editor.toggleTieOnSelection());
			for (int i = 1; i <= 3; i++) {
				Assert.assertFalse(((Note) editor.getScore().getStaff(0).getElement(i)).isTie(0));
			}
			Assert.assertFalse(editor.isTieOnSelection());
		});
	}

	@Test
	public void cursorOctaveMovesBySevenAndClearsSelection() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 3);
			Assert.assertTrue(editor.hasSelection());

			editor.cursorUpOctave();
			Assert.assertFalse(editor.hasSelection());
			Assert.assertEquals(7, editor.snapshotUiState().caret().pitch());

			editor.cursorDownOctave();
			Assert.assertEquals(0, editor.snapshotUiState().caret().pitch());
		});
	}

	@Test
	public void stemDirectionTogglesOnSelectionAndUndoRedo() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 4);
			Assert.assertFalse(editor.isStemDirectionOnSelection(StemDirection.UP));

			Assert.assertNotNull(editor.toggleStemDirectionOnSelection(StemDirection.UP));
			for (int i = 1; i <= 3; i++) {
				Assert.assertEquals(StemDirection.UP,
						((Note) editor.getScore().getStaff(0).getElement(i)).getStemDirection());
			}
			Assert.assertTrue(editor.isStemDirectionOnSelection(StemDirection.UP));

			editor.undo();
			for (int i = 1; i <= 3; i++) {
				Assert.assertEquals(StemDirection.AUTO,
						((Note) editor.getScore().getStaff(0).getElement(i)).getStemDirection());
			}

			editor.redo();
			for (int i = 1; i <= 3; i++) {
				Assert.assertEquals(StemDirection.UP,
						((Note) editor.getScore().getStaff(0).getElement(i)).getStemDirection());
			}
			Assert.assertNotNull(editor.toggleStemDirectionOnSelection(StemDirection.UP));
			for (int i = 1; i <= 3; i++) {
				Assert.assertEquals(StemDirection.AUTO,
						((Note) editor.getScore().getStaff(0).getElement(i)).getStemDirection());
			}
		});
	}

	@Test
	public void moveSelectionShiftsNotesAndChordsAndRestoresSelection() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:2\n|Chord|Dur:4th|Pos:0,1|Pos2:2\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 3);

			Assert.assertNotNull(editor.moveSelectionUp());
			final Note note = (Note) editor.getScore().getStaff(0).getElement(1);
			final Chord chord = (Chord) editor.getScore().getStaff(0).getElement(2);
			Assert.assertEquals(3f, note.getPosition(0), 0f);
			Assert.assertEquals(1f, chord.getPosition(0), 0f);
			Assert.assertEquals(2f, chord.getPosition(1), 0f);
			Assert.assertEquals(3f, chord.getPosition2(0), 0f);
			Assert.assertTrue(editor.hasSelection());
			Assert.assertTrue(editor.getStaves().get(0).getElement(2).isSelected());

			editor.undo();
			Assert.assertEquals(2f, note.getPosition(0), 0f);
			Assert.assertEquals(0f, chord.getPosition(0), 0f);
			Assert.assertEquals(1f, chord.getPosition(1), 0f);
			Assert.assertEquals(2f, chord.getPosition2(0), 0f);
			Assert.assertTrue(editor.hasSelection());

			editor.redo();
			Assert.assertEquals(3f, note.getPosition(0), 0f);
			Assert.assertEquals(1f, chord.getPosition(0), 0f);
			Assert.assertEquals(2f, chord.getPosition(1), 0f);
			Assert.assertEquals(3f, chord.getPosition2(0), 0f);

			Assert.assertNotNull(editor.moveSelectionDown());
			Assert.assertEquals(2f, note.getPosition(0), 0f);
			Assert.assertEquals(0f, chord.getPosition(0), 0f);
			Assert.assertEquals(1f, chord.getPosition(1), 0f);
			Assert.assertEquals(2f, chord.getPosition2(0), 0f);
		});
	}

	@Test
	public void cursorStableDuringStemAndSelectionEdits() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		final var before = editorCaret(settings.editor());
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 3);
			editor.toggleStemDirectionOnSelection(StemDirection.UP);
			Assert.assertEquals(before, editor.snapshotUiState().caret());
			editor.moveSelectionUp();
			Assert.assertEquals(before, editor.snapshotUiState().caret());
			Assert.assertTrue(editor.hasSelection());
		});
		settings.editor().awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			Assert.assertEquals(before, editor.snapshotUiState().caret());
			Assert.assertTrue(editor.hasSelection());
			final Note note = (Note) editor.getScore().getStaff(0).getElement(1);
			Assert.assertEquals(1f, note.getPosition(0), 0f);
		});
	}

	private static MgzCaret editorCaret(final ScoreEditor editor) {
		return editor.snapshotUiState().caret();
	}

	@Test
	public void armedStemDirectionAppliesToNextEnteredNote() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			settings.context().getToolBarActions().setStemDirection(StemDirection.DOWN);

			Assert.assertNotNull(editor.enterNote());
			final Note inserted = (Note) editor.getScore().getStaff(0).getElement(0);
			Assert.assertEquals(StemDirection.DOWN, inserted.getStemDirection());

			editor.undo();
			Assert.assertEquals(2, editor.getScore().getStaff(0).getElementsCount());
		});
	}

	@Test
	public void dotsToggleCycleAndUndoOnSelection() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Rest|Dur:4th\n|Chord|Dur:4th|Pos:0,1\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 4);

			Assert.assertNotNull(editor.toggleDotsOnSelection(1));
			Assert.assertEquals(1, ((Note) editor.getScore().getStaff(0).getElement(1)).getDuration().getDotted());
			Assert.assertEquals(1, ((Rest) editor.getScore().getStaff(0).getElement(2)).getDuration().getDotted());
			Assert.assertEquals(1, ((Chord) editor.getScore().getStaff(0).getElement(3)).getDuration().getDotted());
			Assert.assertTrue(editor.isDotsOnSelection(1));

			editor.undo();
			Assert.assertEquals(0, ((Note) editor.getScore().getStaff(0).getElement(1)).getDuration().getDotted());
			editor.redo();
			Assert.assertTrue(editor.isDotsOnSelection(1));

			editor.cycleDotsOnSelection();
			Assert.assertTrue(editor.isDotsOnSelection(2));
			editor.cycleDotsOnSelection();
			Assert.assertEquals(0, ((Note) editor.getScore().getStaff(0).getElement(1)).getDuration().getDotted());

			Assert.assertNotNull(editor.toggleDotsOnSelection(2));
			Assert.assertTrue(editor.isDotsOnSelection(2));
			Assert.assertNotNull(editor.toggleDotsOnSelection(2));
			Assert.assertEquals(0, ((Note) editor.getScore().getStaff(0).getElement(1)).getDuration().getDotted());
		});
	}

	@Test
	public void articulationSelectionToggleAndUndoRedo() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 4);

			for (final Articulation articulation : List.of(Articulation.STACCATO, Articulation.TENUTO,
					Articulation.ACCENT, Articulation.GRACE)) {
				Assert.assertNotNull(editor.toggleArticulationOnSelection(articulation));
				Assert.assertTrue(editor.isArticulationOnSelection(articulation));
				for (int i = 1; i <= 3; i++) {
					Assert.assertTrue(((Note) editor.getScore().getStaff(0).getElement(i))
							.isArticulation(articulation));
				}
				Assert.assertNotNull(editor.toggleArticulationOnSelection(articulation));
				Assert.assertFalse(editor.isArticulationOnSelection(articulation));
			}

			Assert.assertNotNull(editor.toggleArticulationOnSelection(Articulation.STACCATO));
			Assert.assertTrue(editor.isArticulationOnSelection(Articulation.STACCATO));
			editor.undo();
			Assert.assertFalse(editor.isArticulationOnSelection(Articulation.STACCATO));
			editor.redo();
			Assert.assertTrue(editor.isArticulationOnSelection(Articulation.STACCATO));
			Assert.assertTrue(editor.hasSelection());
		});
	}

	@Test
	public void armedDotsAndArticulationsApplyToNextEnteredNote() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final var toolBar = settings.context().getToolBarActions();
			toolBar.setDots(2);
			toolBar.setStaccato(true);
			toolBar.setStaccatissimo(true);
			toolBar.setMarcato(true);
			toolBar.setTenuto(true);
			toolBar.setAccent(true);
			toolBar.setGrace(true);

			Assert.assertNotNull(editor.enterNote());
			final Note inserted = (Note) editor.getScore().getStaff(0).getElement(0);
			Assert.assertEquals(2, inserted.getDuration().getDotted());
			Assert.assertTrue(inserted.isArticulation(Articulation.STACCATO));
			Assert.assertTrue(inserted.isArticulation(Articulation.STACCATISSIMO));
			Assert.assertTrue(inserted.isArticulation(Articulation.MARCATO));
			Assert.assertTrue(inserted.isArticulation(Articulation.TENUTO));
			Assert.assertTrue(inserted.isArticulation(Articulation.ACCENT));
			Assert.assertTrue(inserted.isArticulation(Articulation.GRACE));
			Assert.assertTrue(inserted.isGrace());

			editor.undo();
			Assert.assertEquals(2, editor.getScore().getStaff(0).getElementsCount());
		});
	}

	@Test
	public void hairpinSelectionToggleAndGlobalEntry() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			editor.getStaves().get(0).restoreSelection(2, 3);
			Assert.assertNotNull(editor.toggleHairPinOnSelection(HairPin.CRESCENDO));
			Assert.assertEquals(HairPin.CRESCENDO,
					((Note) editor.getScore().getStaff(0).getElement(1)).getHairPin());
			Assert.assertEquals(HairPin.CRESCENDO,
					((Note) editor.getScore().getStaff(0).getElement(2)).getHairPin());
			Assert.assertTrue(editor.isHairPinOnSelection(HairPin.CRESCENDO));
			editor.undo();
			Assert.assertNull(((Note) editor.getScore().getStaff(0).getElement(1)).getHairPin());
			editor.redo();
			Assert.assertEquals(HairPin.CRESCENDO,
					((Note) editor.getScore().getStaff(0).getElement(1)).getHairPin());
			Assert.assertNotNull(editor.toggleHairPinOnSelection(HairPin.CRESCENDO));
			Assert.assertNull(((Note) editor.getScore().getStaff(0).getElement(1)).getHairPin());
			Assert.assertNotNull(editor.toggleHairPinOnSelection(HairPin.CRESCENDO));
			Assert.assertEquals(HairPin.CRESCENDO,
					((Note) editor.getScore().getStaff(0).getElement(1)).getHairPin());
		});
	}

	@Test
	public void armedHairpinAppliesToEnteredNote() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			settings.context().getToolBarActions().setHairPin(HairPin.CRESCENDO);
			Assert.assertNotNull(editor.enterNote());
			Assert.assertEquals(HairPin.CRESCENDO,
					((Note) editor.getScore().getStaff(0).getElement(0)).getHairPin());
		});
	}

	@Test
	public void hairpinsFormRunsAcrossBarsAndTakeVariancePosition() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Dynamic|Style:p|Pos:3\n|DynamicVariance|Style:Crescendo|Pos:7\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Crescendo\n|Bar\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Crescendo\n|Rest|Dur:4th\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Crescendo\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = settings.editor().getStaves().get(0);
			final var hairpins = staff.getHairpins();
			Assert.assertEquals(2, hairpins.size());
			final HairpinElement first = hairpins.get(0);
			Assert.assertEquals(HairPin.CRESCENDO, first.getType());
			Assert.assertTrue(first.getSpanX1(settings.editor().getZoom()) > first.getSpanX0(settings.editor().getZoom()));
		});
	}

	@Test
	public void moveSelectionUsesNotesThenOtherElementsThenRestsPriority() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Dynamic|Style:p|Pos:2\n"
				+ "|DynamicVariance|Style:Crescendo|Pos:3\n|Rest|Dur:4th\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			editor.getStaves().get(0).restoreSelection(2, 5);
			Assert.assertNotNull(editor.moveSelectionUp());
			Staff staff = editor.getScore().getStaff(0);
			Assert.assertEquals(1f, ((Note) staff.getElement(1)).getPosition(0), 0f);
			Assert.assertEquals(2f, ((Dynamic) staff.getElement(2)).getPosition(0), 0f);
			Assert.assertEquals(3f, ((DynamicVariance) staff.getElement(3)).getPosition(0), 0f);
			Assert.assertEquals(0f, ((Rest) staff.getElement(4)).getPosition(0), 0f);

			editor.getStaves().get(0).restoreSelection(3, 5);
			Assert.assertNotNull(editor.moveSelectionUp());
			staff = editor.getScore().getStaff(0);
			Assert.assertEquals(3f, ((Dynamic) staff.getElement(2)).getPosition(0), 0f);
			Assert.assertEquals(4f, ((DynamicVariance) staff.getElement(3)).getPosition(0), 0f);
			Assert.assertEquals(0f, ((Rest) staff.getElement(4)).getPosition(0), 0f);

			editor.getStaves().get(0).restoreSelection(5, 5);
			Assert.assertNotNull(editor.moveSelectionUp());
			staff = editor.getScore().getStaff(0);
			Assert.assertEquals(1f, ((Rest) staff.getElement(4)).getPosition(0), 0f);
			Assert.assertTrue(editor.hasSelection());

			editor.undo();
			Assert.assertEquals(0f, ((Rest) editor.getScore().getStaff(0).getElement(4)).getPosition(0), 0f);
			editor.redo();
			Assert.assertEquals(1f, ((Rest) editor.getScore().getStaff(0).getElement(4)).getPosition(0), 0f);
		});
	}

	@Test
	public void moveSelectionPrioritizesRestsOverBarlinesAndCyclesBarStyle() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Rest|Dur:4th\n|Bar|Style:Single\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			editor.getStaves().get(0).restoreSelection(3, 4);
			Assert.assertNotNull(editor.moveSelectionUp());
			Staff staff = editor.getScore().getStaff(0);
			Assert.assertEquals(1f, ((Rest) staff.getElement(2)).getPosition(0), 0f);
			Assert.assertEquals(BarStyle.SINGLE, ((Bar) staff.getElement(3)).getStyle());

			editor.getStaves().get(0).restoreSelection(4, 4);
			Assert.assertNotNull(editor.moveSelectionDown());
			Assert.assertEquals(BarStyle.DOUBLE, ((Bar) editor.getScore().getStaff(0).getElement(3)).getStyle());
			editor.getStaves().get(0).restoreSelection(4, 4);
			Assert.assertNotNull(editor.moveSelectionDown());
			Assert.assertEquals(BarStyle.BROKEN_SINGLE,
					((Bar) editor.getScore().getStaff(0).getElement(3)).getStyle());
			editor.getStaves().get(0).restoreSelection(4, 4);
			Assert.assertNotNull(editor.moveSelectionUp());
			Assert.assertEquals(BarStyle.DOUBLE, ((Bar) editor.getScore().getStaff(0).getElement(3)).getStyle());
			editor.getStaves().get(0).restoreSelection(4, 4);
			Assert.assertNotNull(editor.moveSelectionUp());
			editor.getStaves().get(0).restoreSelection(4, 4);
			Assert.assertNotNull(editor.moveSelectionUp());
			Assert.assertEquals(BarStyle.TRANSPARENT, ((Bar) editor.getScore().getStaff(0).getElement(3)).getStyle());
			editor.undo();
			Assert.assertEquals(BarStyle.SINGLE, ((Bar) editor.getScore().getStaff(0).getElement(3)).getStyle());
			editor.redo();
			Assert.assertEquals(BarStyle.TRANSPARENT,
					((Bar) editor.getScore().getStaff(0).getElement(3)).getStyle());
			Assert.assertTrue(editor.hasSelection());
		});
	}

	@Test
	public void moveSelectionMovesSelectedUserObjectAfterMultiRestOffset() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|RestMultiBar|NumBars:2|PrintOnce:N|WhenHidden:ShowBars,ShowRests\n"
				+ "|Note|Dur:4th|Pos:0\n|User|Test.Plugin|Pos:-8\n|Note|Dur:4th|Pos:0\n|Bar\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final StaffEditor staff = editor.getStaves().get(0);
			int userViewIndex = -1;
			for (int i = 0; i < staff.getElementsCount(); i++) {
				if (staff.getElement(i).getModelElement() instanceof final UserObject user) {
					userViewIndex = i;
					Assert.assertEquals(-8f, user.getPosition(), 0f);
				}
			}
			Assert.assertTrue("plugin object must be visible", userViewIndex > 0);
			staff.restoreSelection(userViewIndex, userViewIndex);
			Assert.assertNotNull(editor.moveSelectionUp());
			final Staff model = editor.getScore().getStaff(0);
			UserObject user = null;
			Note followingNote = null;
			boolean afterUser = false;
			for (int i = 0; i < model.getElementsCount(); i++) {
				if (model.getElement(i) instanceof final UserObject u) {
					user = u;
					afterUser = true;
				} else if (afterUser && model.getElement(i) instanceof final Note note) {
					followingNote = note;
					break;
				}
			}
			Assert.assertNotNull(user);
			Assert.assertNotNull(followingNote);
			Assert.assertEquals(-7f, user.getPosition(), 0f);
			Assert.assertEquals(0f, followingNote.getPosition(0), 0f);
		});
	}

	private static Settings build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-mvc", ".nwctxt");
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
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, context, null, null, null));
		editor[0].awaitLayout();
		return new Settings(context, editor[0]);
	}

	private record Settings(ApplicationContext context, ScoreEditor editor) {
	}

}