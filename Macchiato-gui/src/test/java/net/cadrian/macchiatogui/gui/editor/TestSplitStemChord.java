/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem.StemPosition;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestSplitStemChord {

	@Test
	public void splitStemChordRendersOppositeStemsAndSecondaryDuration() throws Exception {
		final ScoreEditor editor = buildEditor(
				"|Chord|Dur:4th|Pos:0,1|Opts:Stem=Up|Dur2:8th|Pos2:-3\n|Note|Dur:4th|Pos:0\n");
		final PositionedMusicalElement chord = findChord(editor);
		final List<NoteHeadItem> heads = chord.getNoteHeads();
		assertEquals(3, heads.size());

		final NoteHeadItem primary1 = heads.get(0);
		final NoteHeadItem primary2 = heads.get(1);
		final NoteHeadItem secondary = heads.get(2);
		assertEquals(StemPosition.RIGHT, primary1.getStemPosition());
		assertEquals(StemPosition.RIGHT, primary2.getStemPosition());
		assertEquals(StemDirection.UP, primary1.getStemDirection());
		assertEquals(NoteDuration.QUARTER, primary1.getItemDuration().getDuration());

		assertEquals(StemPosition.LEFT, secondary.getStemPosition());
		assertEquals(StemDirection.DOWN, secondary.getStemDirection());
		assertEquals(NoteDuration.EIGHTH, secondary.getItemDuration().getDuration());
	}

	@Test
	public void wholePrimaryStillAllowsStemmedSecondary() throws Exception {
		final ScoreEditor editor = buildEditor(
				"|Chord|Dur:Whole|Pos:0|Opts:Stem=Up|Dur2:4th|Pos2:-3\n|Note|Dur:4th|Pos:0\n");
		final PositionedMusicalElement chord = findChord(editor);
		final List<NoteHeadItem> heads = chord.getNoteHeads();
		assertEquals(2, heads.size());

		final NoteHeadItem primary = heads.get(0);
		final NoteHeadItem secondary = heads.get(1);
		assertFalse(primary.hasStem());
		assertTrue(secondary.hasStem());
		assertEquals(StemPosition.LEFT, secondary.getStemPosition());
		assertEquals(StemDirection.DOWN, secondary.getStemDirection());
	}

	private static ScoreEditor buildEditor(final String elements) throws Exception {
		final Path file = Files.createTempFile("macchiato-split-stem", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n"
					+ "|Clef|Type:Treble\n" + elements + "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		holder[0].awaitLayout();
		return holder[0];
	}

	private static PositionedMusicalElement findChord(final ScoreEditor editor) throws Exception {
		final PositionedMusicalElement[] result = new PositionedMusicalElement[1];
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			for (int i = 0; i < staff.getElementsCount(); i++) {
				if (staff.getElement(i) instanceof final PositionedMusicalElement element
						&& element.getModelElement() instanceof Chord) {
					result[0] = element;
				}
			}
		});
		assertNotNull(result[0]);
		return result[0];
	}

}
