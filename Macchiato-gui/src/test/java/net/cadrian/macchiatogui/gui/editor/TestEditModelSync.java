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

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.HairpinElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

/**
 * Characterization tests for the three current edit synchronization strategies:
 * incremental view updates, model-mutate-then-rebuild, and structural rebuild.
 */
public class TestEditModelSync {

	@Test
	public void incrementalAddNoteSyncsModelAndViewAcrossUndoRedo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff modelStaff = editor.getScore().getStaff(0);
			final int modelBefore = modelStaff.getElementsCount();
			final int viewBefore = editor.getStaves().get(0).getElementsCount();

			Assert.assertNotNull(editor.enterNote());
			Assert.assertEquals(modelBefore + 1, modelStaff.getElementsCount());
			Assert.assertTrue(modelStaff.getElement(0) instanceof Note);
			Assert.assertEquals(NoteDuration.QUARTER, ((Note) modelStaff.getElement(0)).getDuration().getDuration());
			Assert.assertEquals(viewBefore + 1, editor.getStaves().get(0).getElementsCount());
			Assert.assertEquals(2, countViewNotes(editor.getStaves().get(0)));

			editor.undo();
			Assert.assertEquals(modelBefore, modelStaff.getElementsCount());
			Assert.assertEquals(viewBefore, editor.getStaves().get(0).getElementsCount());
			Assert.assertEquals(1, countViewNotes(editor.getStaves().get(0)));

			editor.redo();
			Assert.assertEquals(modelBefore + 1, modelStaff.getElementsCount());
			Assert.assertEquals(viewBefore + 1, editor.getStaves().get(0).getElementsCount());
			Assert.assertEquals(2, countViewNotes(editor.getStaves().get(0)));
		});
	}

	@Test
	public void incrementalRemoveElementSyncsModelAndViewAcrossUndoRedo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff modelStaff = editor.getScore().getStaff(0);
			final Clef modelClef = (Clef) modelStaff.getElement(0);
			final StaffEditor staffBefore = editor.getStaves().get(0);
			Assert.assertNotNull(findViewElement(staffBefore, modelClef));
			final int modelBefore = modelStaff.getElementsCount();
			final int viewBefore = staffBefore.getElementsCount();

			editor.cursorRight();
			editor.cursorRight();
			Assert.assertNotNull(editor.removeLeftElement());

			Assert.assertEquals(modelBefore - 1, modelStaff.getElementsCount());
			Assert.assertEquals(-1, modelStaff.indexOf(modelClef));
			Assert.assertEquals(viewBefore - 1, editor.getStaves().get(0).getElementsCount());
			Assert.assertNull(findViewElement(editor.getStaves().get(0), modelClef));

			editor.undo();
			Assert.assertEquals(modelBefore, modelStaff.getElementsCount());
			Assert.assertSame(modelClef, modelStaff.getElement(0));
			Assert.assertEquals(viewBefore, editor.getStaves().get(0).getElementsCount());
			Assert.assertNotNull(findViewElement(editor.getStaves().get(0), modelClef));

			editor.redo();
			Assert.assertEquals(modelBefore - 1, modelStaff.getElementsCount());
			Assert.assertEquals(-1, modelStaff.indexOf(modelClef));
			Assert.assertEquals(viewBefore - 1, editor.getStaves().get(0).getElementsCount());
			Assert.assertNull(findViewElement(editor.getStaves().get(0), modelClef));
		});
	}

	@Test
	public void rebuildDotsSyncsModelAndViewAcrossUndoRedo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff modelStaff = editor.getScore().getStaff(0);
			final Note modelNote = (Note) modelStaff.getElement(1);
			editor.getStaves().get(0).restoreSelection(2, 2);

			Assert.assertNotNull(editor.toggleDotsOnSelection(1));
			Assert.assertEquals(1, modelNote.getDuration().getDotted());
			assertViewNoteDotted(editor, modelNote, 1);

			editor.undo();
			Assert.assertEquals(0, modelNote.getDuration().getDotted());
			assertViewNoteDotted(editor, modelNote, 0);

			editor.redo();
			Assert.assertEquals(1, modelNote.getDuration().getDotted());
			assertViewNoteDotted(editor, modelNote, 1);
		});
	}

	@Test
	public void articulationEditSyncsModelAndViewAcrossUndoRedo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff modelStaff = editor.getScore().getStaff(0);
			final Note modelNote = (Note) modelStaff.getElement(1);
			editor.getStaves().get(0).restoreSelection(2, 2);
			final PositionedMusicalElement viewBefore = findPositionedView(editor.getStaves().get(0), modelNote);
			Assert.assertNotNull(viewBefore);
			final int pixelsBefore = paintedPixels(viewBefore, editor.getZoom());

			Assert.assertNotNull(editor.toggleArticulationOnSelection(Articulation.STACCATO));
			Assert.assertTrue(modelNote.isArticulation(Articulation.STACCATO));
			final PositionedMusicalElement viewAfter = findPositionedView(editor.getStaves().get(0), modelNote);
			Assert.assertNotNull(viewAfter);
			Assert.assertSame("articulation edit should update the view in place", viewBefore, viewAfter);
			Assert.assertTrue(editor.hasSelection());
			final int pixelsAfter = paintedPixels(viewAfter, editor.getZoom());
			Assert.assertTrue("articulation must be visible after edit", pixelsAfter > pixelsBefore);

			editor.undo();
			Assert.assertFalse(modelNote.isArticulation(Articulation.STACCATO));
			final PositionedMusicalElement viewUndo = findPositionedView(editor.getStaves().get(0), modelNote);
			Assert.assertNotNull(viewUndo);
			Assert.assertSame(viewBefore, viewUndo);
			Assert.assertEquals(pixelsBefore, paintedPixels(viewUndo, editor.getZoom()));

			editor.redo();
			Assert.assertTrue(modelNote.isArticulation(Articulation.STACCATO));
			final PositionedMusicalElement viewRedo = findPositionedView(editor.getStaves().get(0), modelNote);
			Assert.assertNotNull(viewRedo);
			Assert.assertSame(viewBefore, viewRedo);
			Assert.assertEquals(pixelsAfter, paintedPixels(viewRedo, editor.getZoom()));
		});
	}

	@Test
	public void stemDirectionEditSyncsViewAcrossUndoRedo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff modelStaff = editor.getScore().getStaff(0);
			final Note modelNote = (Note) modelStaff.getElement(1);
			editor.getStaves().get(0).restoreSelection(2, 2);
			final PositionedMusicalElement viewBefore = findPositionedView(editor.getStaves().get(0), modelNote);
			Assert.assertNotNull(viewBefore);
			Assert.assertEquals(StemDirection.AUTO, viewBefore.getNoteHeads().get(0).getStemDirection());

			Assert.assertNotNull(editor.toggleStemDirectionOnSelection(StemDirection.UP));
			final PositionedMusicalElement viewAfter = findPositionedView(editor.getStaves().get(0), modelNote);
			Assert.assertSame(viewBefore, viewAfter);
			Assert.assertEquals(StemDirection.UP, modelNote.getStemDirection());
			Assert.assertEquals(StemDirection.UP, viewAfter.getNoteHeads().get(0).getStemDirection());
			Assert.assertTrue(editor.hasSelection());

			editor.undo();
			Assert.assertEquals(StemDirection.AUTO, modelNote.getStemDirection());
			final PositionedMusicalElement viewUndo = findPositionedView(editor.getStaves().get(0), modelNote);
			Assert.assertSame(viewBefore, viewUndo);
			Assert.assertEquals(StemDirection.AUTO, viewUndo.getNoteHeads().get(0).getStemDirection());

			editor.redo();
			Assert.assertEquals(StemDirection.UP, modelNote.getStemDirection());
			final PositionedMusicalElement viewRedo = findPositionedView(editor.getStaves().get(0), modelNote);
			Assert.assertSame(viewBefore, viewRedo);
			Assert.assertEquals(StemDirection.UP, viewRedo.getNoteHeads().get(0).getStemDirection());
		});
	}

	@Test
	public void barStyleEditUpdatesViewInPlaceAcrossUndoRedo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Rest|Dur:4th\n|Bar|Style:Single\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff modelStaff = editor.getScore().getStaff(0);
			final Bar modelBar = (Bar) modelStaff.getElement(3);
			final BarElement viewBefore = (BarElement) findViewElement(editor.getStaves().get(0), modelBar);
			Assert.assertNotNull(viewBefore);
			final String glyphBefore = viewBefore.getGlyphString();
			editor.getStaves().get(0).restoreSelection(4, 4);

			Assert.assertNotNull(editor.moveSelectionDown());
			Assert.assertEquals(BarStyle.DOUBLE, modelBar.getStyle());
			final BarElement viewAfter = (BarElement) findViewElement(editor.getStaves().get(0), modelBar);
			Assert.assertSame(viewBefore, viewAfter);
			Assert.assertNotEquals(glyphBefore, viewAfter.getGlyphString());

			editor.undo();
			Assert.assertEquals(BarStyle.SINGLE, modelBar.getStyle());
			Assert.assertEquals(glyphBefore, viewBefore.getGlyphString());

			editor.redo();
			Assert.assertEquals(BarStyle.DOUBLE, modelBar.getStyle());
			Assert.assertNotEquals(glyphBefore, viewBefore.getGlyphString());
		});
	}

	@Test
	public void hairpinEditRebuildsHairpinsInPlaceAcrossUndoRedo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff modelStaff = editor.getScore().getStaff(0);
			final StaffEditor viewStaff = editor.getStaves().get(0);
			final PositionedMusicalElement firstView = findPositionedView(viewStaff, modelStaff.getElement(1));
			final PositionedMusicalElement lastView = findPositionedView(viewStaff, modelStaff.getElement(3));
			viewStaff.restoreSelection(2, 4);
			Assert.assertTrue(viewStaff.getHairpins().isEmpty());

			Assert.assertNotNull(editor.toggleHairPinOnSelection(HairPin.CRESCENDO));
			final List<HairpinElement> hairpins = viewStaff.getHairpins();
			Assert.assertEquals(1, hairpins.size());
			Assert.assertEquals(HairPin.CRESCENDO, hairpins.get(0).getType());
			Assert.assertSame(firstView, hairpins.get(0).getFirst());
			Assert.assertSame(lastView, hairpins.get(0).getLast());
			Assert.assertTrue(editor.hasSelection());

			editor.undo();
			Assert.assertTrue(editor.getStaves().get(0).getHairpins().isEmpty());

			editor.redo();
			final List<HairpinElement> redone = editor.getStaves().get(0).getHairpins();
			Assert.assertEquals(1, redone.size());
			Assert.assertSame(firstView, redone.get(0).getFirst());
			Assert.assertSame(lastView, redone.get(0).getLast());
		});
	}

	@Test
	public void slurSelectionEditRelinksArcsInPlaceAcrossUndoRedo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff modelStaff = editor.getScore().getStaff(0);
			final StaffEditor viewStaff = editor.getStaves().get(0);
			final PositionedMusicalElement firstView = findPositionedView(viewStaff, modelStaff.getElement(1));
			final PositionedMusicalElement lastView = findPositionedView(viewStaff, modelStaff.getElement(3));
			viewStaff.restoreSelection(2, 4);
			Assert.assertTrue(firstView.getOutgoingSlurTies().isEmpty());

			Assert.assertNotNull(editor.toggleSlurOnSelection());
			Assert.assertEquals(1, firstView.getOutgoingSlurTies().size());
			Assert.assertEquals(1, lastView.getIncomingSlurTies().size());
			Assert.assertTrue(editor.hasSelection());

			editor.undo();
			Assert.assertTrue(firstView.getOutgoingSlurTies().isEmpty());
			Assert.assertTrue(lastView.getIncomingSlurTies().isEmpty());

			editor.redo();
			Assert.assertEquals(1, firstView.getOutgoingSlurTies().size());
			Assert.assertEquals(1, lastView.getIncomingSlurTies().size());
		});
	}

	@Test
	public void tieSelectionEditRelinksArcsInPlaceAcrossUndoRedo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff modelStaff = editor.getScore().getStaff(0);
			final StaffEditor viewStaff = editor.getStaves().get(0);
			final PositionedMusicalElement firstView = findPositionedView(viewStaff, modelStaff.getElement(1));
			final PositionedMusicalElement secondView = findPositionedView(viewStaff, modelStaff.getElement(2));
			viewStaff.restoreSelection(2, 3);
			Assert.assertTrue(firstView.getOutgoingSlurTies().isEmpty());

			Assert.assertNotNull(editor.toggleTieOnSelection());
			Assert.assertEquals(1, firstView.getOutgoingSlurTies().size());
			Assert.assertEquals(1, secondView.getIncomingSlurTies().size());
			Assert.assertTrue(editor.hasSelection());

			editor.undo();
			Assert.assertTrue(firstView.getOutgoingSlurTies().isEmpty());
			Assert.assertTrue(secondView.getIncomingSlurTies().isEmpty());

			editor.redo();
			Assert.assertEquals(1, firstView.getOutgoingSlurTies().size());
			Assert.assertEquals(1, secondView.getIncomingSlurTies().size());
		});
	}

	@Test
	public void lyricsEditUpdatesViewInPlaceAcrossUndoRedo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff modelStaff = editor.getScore().getStaff(0);
			final Note modelNote = (Note) modelStaff.getElement(1);
			final PositionedMusicalElement viewBefore = findPositionedView(editor.getStaves().get(0), modelNote);
			Assert.assertNotNull(viewBefore);
			Assert.assertTrue(viewBefore.getLyrics().isEmpty());
			final Lyrics updated = new Lyrics();
			updated.setLineCount(1);
			updated.setLyrics(0, "La");

			Assert.assertNotNull(editor.editLyrics(updated));
			final PositionedMusicalElement viewAfter = findPositionedView(editor.getStaves().get(0), modelNote);
			Assert.assertSame(viewBefore, viewAfter);
			Assert.assertEquals("La", viewAfter.getLyrics().get(0).text());

			editor.undo();
			Assert.assertSame(viewBefore, findPositionedView(editor.getStaves().get(0), modelNote));
			Assert.assertTrue(viewBefore.getLyrics().isEmpty());

			editor.redo();
			Assert.assertSame(viewBefore, findPositionedView(editor.getStaves().get(0), modelNote));
			Assert.assertEquals("La", viewBefore.getLyrics().get(0).text());
		});
	}

	@Test
	public void structuralInsertElementSyncsModelAndViewAcrossUndoRedo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff modelStaff = editor.getScore().getStaff(0);
			final int modelBefore = modelStaff.getElementsCount();
			final int viewBefore = editor.getStaves().get(0).getElementsCount();
			final Rest rest = new Rest();
			rest.setDuration(quarter());

			Assert.assertNotNull(editor.insertRest(rest));
			Assert.assertEquals(modelBefore + 1, modelStaff.getElementsCount());
			Assert.assertTrue(modelStaff.indexOf(rest) >= 0);
			Assert.assertEquals(viewBefore + 1, editor.getStaves().get(0).getElementsCount());
			assertViewRest(editor, rest, true);

			editor.undo();
			Assert.assertEquals(modelBefore, modelStaff.getElementsCount());
			Assert.assertEquals(-1, modelStaff.indexOf(rest));
			Assert.assertEquals(viewBefore, editor.getStaves().get(0).getElementsCount());
			Assert.assertNull(findViewElement(editor.getStaves().get(0), rest));

			editor.redo();
			Assert.assertEquals(modelBefore + 1, modelStaff.getElementsCount());
			Assert.assertTrue(modelStaff.indexOf(rest) >= 0);
			Assert.assertEquals(viewBefore + 1, editor.getStaves().get(0).getElementsCount());
			assertViewRest(editor, rest, true);
		});
	}

	@Test
	public void structuralStaffEditSyncsModelAndViewAcrossUndoRedo() throws Exception {
		final Score score = new Score("test");
		for (int i = 0; i < 2; i++) {
			final Staff staff = new Staff();
			staff.setName(Character.toString((char) ('A' + i)));
			score.addStaff(staff);
		}
		final ScoreEditor editor = build(score);
		SwingUtilities.invokeAndWait(() -> {
			Assert.assertEquals(2, editor.getScore().getStaffCount());
			Assert.assertEquals(2, editor.getStaves().size());
			assertStaffLinks(editor);

			final UndoableEdit edit = editor.appendStaff();
			Assert.assertNotNull(edit);
			Assert.assertEquals(3, editor.getScore().getStaffCount());
			Assert.assertEquals(3, editor.getStaves().size());
			assertStaffLinks(editor);

			editor.undo();
			Assert.assertEquals(2, editor.getScore().getStaffCount());
			Assert.assertEquals(2, editor.getStaves().size());
			assertStaffLinks(editor);

			editor.redo();
			Assert.assertEquals(3, editor.getScore().getStaffCount());
			Assert.assertEquals(3, editor.getStaves().size());
			assertStaffLinks(editor);
		});
	}

	private static void assertStaffLinks(final ScoreEditor editor) {
		for (int i = 0; i < editor.getScore().getStaffCount(); i++) {
			Assert.assertSame(editor.getScore().getStaff(i), editor.getStaves().get(i).getModelStaff());
		}
	}

	private static void assertViewNoteDotted(final ScoreEditor editor, final Note modelNote, final int expected) {
		final PositionedMusicalElement view = findPositionedView(editor.getStaves().get(0), modelNote);
		Assert.assertNotNull(view);
		Assert.assertEquals(1, view.getNoteHeads().size());
		Assert.assertEquals(expected, view.getNoteHeads().get(0).getItemDuration().getDotted());
	}

	private static void assertViewRest(final ScoreEditor editor, final Rest modelRest, final boolean expected) {
		final MusicalElement element = findViewElement(editor.getStaves().get(0), modelRest);
		Assert.assertTrue(element instanceof PositionedMusicalElement);
		Assert.assertEquals(expected, ((PositionedMusicalElement) element).isRest());
	}

	private static PositionedMusicalElement findPositionedView(final StaffEditor staff,
			final VisibleElement modelElement) {
		final MusicalElement view = findViewElement(staff, modelElement);
		return view instanceof PositionedMusicalElement positioned ? positioned : null;
	}

	private static MusicalElement findViewElement(final StaffEditor staff, final VisibleElement modelElement) {
		for (int i = 1; i < staff.getElementsCount(); i++) {
			final MusicalElement element = staff.getElement(i);
			if (element.getModelElement() == modelElement) {
				return element;
			}
		}
		return null;
	}

	private static int countViewNotes(final StaffEditor staff) {
		int result = 0;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			final MusicalElement element = staff.getElement(i);
			if (element instanceof PositionedMusicalElement positioned && !positioned.isRest()) {
				result++;
			}
		}
		return result;
	}

	private static int paintedPixels(final PositionedMusicalElement element, final double zoom) {
		final BufferedImage image = new BufferedImage(400, 400, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		g2.setClip(0, 0, image.getWidth(), image.getHeight());
		element.draw(g2, 150, 220, false, zoom, new ScoreDrawContext());
		g2.dispose();
		int count = 0;
		for (int x = 0; x < image.getWidth(); x++) {
			for (int y = 0; y < image.getHeight(); y++) {
				if ((image.getRGB(x, y) & 0xFF000000) != 0) {
					count++;
				}
			}
		}
		return count;
	}

	private static Duration quarter() {
		final Duration result = new Duration();
		result.setDuration(NoteDuration.QUARTER);
		return result;
	}

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-edit-sync", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		return build(score);
	}

	private static ScoreEditor build(final Score score) throws Exception {
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, context, null, null, null));
		editor[0].awaitLayout();
		return editor[0];
	}

}
