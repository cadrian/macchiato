package net.cadrian.macchiatogui.gui.editor;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.Action;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionMetadata;
import net.cadrian.macchiatogui.gui.action.SlurTieAction;
import net.cadrian.macchiatogui.gui.action.ToggleBinding;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestTieStepZero {

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-tie", ".nwctxt");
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
		return editor[0];
	}

	@Test
	public void slashActionTiesSelectedNotesAndRendersArc() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 3);
			final SlurTieAction action = new SlurTieAction(SlurTieAction.Type.TIE,
					new ActionMetadata(ActionId.NOTE_ARTICULATION_TIE, "Tie", KeyEvent.VK_T,
							KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, 0)),
					new ToggleBinding(() -> false, selected -> { }));
			action.setEditor(editor);
			action.actionPerformed(new ActionEvent(editor, 0, "tie"));
			final Staff model = editor.getScore().getStaff(0);
			final Note first = (Note) model.getElement(1);
			final Note second = (Note) model.getElement(2);
			Assert.assertTrue("first per-pitch tie", first.isTie(0));
			Assert.assertFalse("last not tied internally", second.isTie(0));
			final PositionedMusicalElement viewFirst = (PositionedMusicalElement) staff.getElement(2);
			final PositionedMusicalElement viewSecond = (PositionedMusicalElement) staff.getElement(3);
			Assert.assertEquals(1, viewFirst.getOutgoingSlurTies().size());
			Assert.assertEquals(1, viewSecond.getIncomingSlurTies().size());
			Assert.assertEquals(Boolean.FALSE, action.getValue(Action.SELECTED_KEY));
		});
	}

	@Test
	public void slashActionNotifiesSelectionListenersAndSyncsState() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 2);
			final boolean[] notified = { false };
			editor.addSelectionListener(() -> notified[0] = true);
			final SlurTieAction action = new SlurTieAction(SlurTieAction.Type.TIE,
					new ActionMetadata(ActionId.NOTE_ARTICULATION_TIE, "Tie", KeyEvent.VK_T,
							KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, 0)),
					new ToggleBinding(() -> false, selected -> { }));
			action.setEditor(editor);
			action.actionPerformed(new ActionEvent(editor, 0, "tie"));
			Assert.assertTrue("tie edit must refresh toolbar listeners", notified[0]);
			Assert.assertEquals(Boolean.TRUE, action.getValue(Action.SELECTED_KEY));
		});
	}

	@Test
	public void tieOnFreshlyEnteredNotesRendersImmediately() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n");
		SwingUtilities.invokeAndWait(() -> {
			Assert.assertNotNull(editor.enterNote());
			Assert.assertNotNull(editor.enterNote());
			final StaffEditor staff = editor.getStaves().get(0);
			int firstIndex = -1;
			int secondIndex = -1;
			for (int i = 1; i < staff.getElementsCount(); i++) {
				if (staff.getElement(i) instanceof PositionedMusicalElement positioned
						&& positioned.getModelElement() instanceof Note) {
					if (firstIndex < 0) {
						firstIndex = i;
					} else {
						secondIndex = i;
						break;
					}
				}
			}
			Assert.assertTrue("two entered notes must be linked to the model", firstIndex > 0 && secondIndex > firstIndex);
			staff.restoreSelection(firstIndex, secondIndex);
			Assert.assertNotNull(editor.toggleTieOnSelection());
			final PositionedMusicalElement viewFirst = (PositionedMusicalElement) staff.getElement(firstIndex);
			final PositionedMusicalElement viewSecond = (PositionedMusicalElement) staff.getElement(secondIndex);
			Assert.assertEquals(1, viewFirst.getOutgoingSlurTies().size());
			Assert.assertEquals(1, viewSecond.getIncomingSlurTies().size());
		});
	}

	@Test
	public void slashActionTogglesSingleSelectedTieOff() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 2);
			Assert.assertNotNull(editor.toggleTieOnSelection());
			Note first = (Note) editor.getScore().getStaff(0).getElement(1);
			Assert.assertTrue(first.isTie(0));
			Assert.assertNotNull(editor.toggleTieOnSelection());
			first = (Note) editor.getScore().getStaff(0).getElement(1);
			Assert.assertFalse(first.isTie(0));
		});
	}

	@Test
	public void importedLegacyTieIsClearedBySlash() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0|Opts:Tie=Upward\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 2);
			final Note first = (Note) editor.getScore().getStaff(0).getElement(1);
			Assert.assertTrue(first.isTie());
			Assert.assertNotNull(editor.toggleTieOnSelection());
			Assert.assertFalse(first.isTie());
		});
	}

	@Test
	public void mismatchedPitchTieIsNotLeftSilentlySet() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:2\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 2);
			final Note first = (Note) editor.getScore().getStaff(0).getElement(1);
			Assert.assertNull(editor.toggleTieOnSelection());
			Assert.assertFalse("mismatched tie should not be set", first.isTie(0));
			Assert.assertFalse(editor.isDirty());
		});
	}

	@Test
	public void partialChordTieTogglesOnlyTiedMember() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Chord|Dur:4th|Pos:0^,2\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 2);
			final Chord chord = (Chord) editor.getScore().getStaff(0).getElement(1);
			Assert.assertTrue(chord.isTie(0));
			Assert.assertFalse(chord.isTie(1));
			// Toggling a partially-tied chord currently clears all; record behavior.
			Assert.assertNotNull(editor.toggleTieOnSelection());
			Assert.assertFalse(chord.isTie(0));
			Assert.assertFalse(chord.isTie(1));
		});
	}
}
