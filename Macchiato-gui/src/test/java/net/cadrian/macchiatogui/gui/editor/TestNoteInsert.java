package net.cadrian.macchiatogui.gui.editor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestNoteInsert {

	@Test
	public void noteInsertedAtLeftGoesAfterStartBar() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final long startBarTick = staff.getElement(0).getStartTime();
			final long closingBarTick = lastTick(staff);

			staff.insertNewNote(0f, staff.getClosestPosition(0), NoteDuration.QUARTER, Accidental.NATURAL);

			// insert at cursor: only the synthetic start bar anchors the left edge, and
			// the new note sits right after it (before the clef), at tick 0
			Assert.assertEquals("BarElement", staff.getElement(0).getClass().getSimpleName());
			Assert.assertEquals(startBarTick, staff.getElement(0).getStartTime());
			Assert.assertEquals("PositionedMusicalElement",
					staff.getElement(1).getClass().getSimpleName());
			Assert.assertEquals(0L, staff.getElement(1).getStartTime());
			// closing bar shifted by one quarter note
			Assert.assertEquals(closingBarTick + NoteDuration.QUARTER.tick, lastTick(staff));
		});
	}

	@Test
	public void noteCanBeInsertedBeforeTimeSignature() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Key|Signature:C\n"
				+ "|TimeSig|Signature:4/4\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final TimeSignatureElement timesig = first(staff, TimeSignatureElement.class);
			final int timesigIndex = indexOf(staff, timesig);
			final long timesigTick = timesig.getStartTime();

			// insert at the time signature's own position: NWC inserts at the cursor
			// and does not impose a "notes after the time signature" header. The note
			// lands before it, shifting the time signature to the right.
			staff.insertNewNote(0f, timesig.getPosition(), NoteDuration.QUARTER, Accidental.NATURAL);

			Assert.assertEquals("PositionedMusicalElement",
					staff.getElement(timesigIndex).getClass().getSimpleName());
			Assert.assertEquals(timesigTick + NoteDuration.QUARTER.tick,
					staff.getElement(timesigIndex + 1).getStartTime());
		});
	}

	@Test
	public void midScoreTimeSignatureShiftsWithItsMeasure() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|TimeSig|Signature:4/4\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar|Style:Single\n|TimeSig|Signature:3/4\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final TimeSignatureElement timesig = timesigAfterBar(staff);
			final long ticksigTick = timesig.getStartTime();

			// insert a note just left of the mid-score time signature change
			staff.insertNewNote(0f, timesig.getPosition() - 1, NoteDuration.QUARTER, Accidental.NATURAL);

			// the time signature belongs to its measure start and shifts with it
			Assert.assertEquals(ticksigTick + NoteDuration.QUARTER.tick, timesig.getStartTime());
		});
	}

	@Test
	public void noteInsertedBetweenNotes() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final long secondNoteTick = staff.getElement(3).getStartTime(); // first note is index 2

			// insert just left of the second note
			staff.insertNewNote(0f, staff.getElement(3).getPosition() - 1, NoteDuration.QUARTER, Accidental.NATURAL);

			// the new note took the second note's slot; the second note shifted
			Assert.assertEquals(secondNoteTick, staff.getElement(3).getStartTime());
			Assert.assertEquals(secondNoteTick + NoteDuration.QUARTER.tick, staff.getElement(4).getStartTime());
		});
	}

	private static TimeSignatureElement timesigAfterBar(final StaffEditor staff) {
		for (int i = 1; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final TimeSignatureElement ts
					&& staff.getElement(i - 1) instanceof BarElement) {
				return ts;
			}
		}
		throw new AssertionError("mid-score time signature not found");
	}

	private static <T> T first(final StaffEditor staff, final Class<T> type) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (type.isInstance(staff.getElement(i))) {
				return type.cast(staff.getElement(i));
			}
		}
		throw new AssertionError(type.getSimpleName() + " not found");
	}

	private static int indexOf(final StaffEditor staff, final Object element) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) == element) {
				return i;
			}
		}
		return -1;
	}

	private static long lastTick(final StaffEditor staff) {
		long result = 0;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			result = Math.max(result, staff.getElement(i).getStartTime() + staff.getElement(i).getDuration());
		}
		return result;
	}

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-insert", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		editor[0].awaitLayout();
		return editor[0];
	}

}