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
package net.cadrian.macchiatogui.midi.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.sound.midi.ShortMessage;
import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestAttributeMidiRendering {

	private static final long Q = NoteDuration.Tick.QUARTER;

	@Test
	public void selectionDotsEditsFlowToPlayback() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Rest|Dur:4th\n|Chord|Dur:4th|Dur2:8th|Pos:0,1\n"
				+ "|Note|Dur:4th|Pos:-1\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			editor.getStaves().get(0).restoreSelection(2, 4);
			assertNotNull(editor.toggleDotsOnSelection(2));

			final Staff staff = editor.getScore().getStaff(0);
			assertEquals(2, ((Note) staff.getElement(1)).getDuration().getDotted());
			assertEquals(2, ((Rest) staff.getElement(2)).getDuration().getDotted());
			final Chord chord = (Chord) staff.getElement(3);
			assertEquals(2, chord.getDuration().getDotted());
			assertEquals(2, chord.getDuration2().getDotted());
		});
		final List<String> messages = play(settings.editor().getScore());
		final long noteEnd = Q * 21 / 16;
		final long restStart = Q * 7 / 4;
		final long chordStart = Q * 7 / 2;
		final long nextStart = chordStart + Q * 7 / 8;
		final long chordEnd = chordStart + Q * 21 / 16;
		final long nextEnd = nextStart + Q * 3 / 4;
		assertEquals(List.of(
				ShortMessage.NOTE_ON + ":71@0",
				ShortMessage.NOTE_OFF + ":71@" + noteEnd,
				"UI@" + restStart,
				"UI@" + chordStart,
				ShortMessage.NOTE_ON + ":71@" + chordStart,
				ShortMessage.NOTE_ON + ":72@" + chordStart,
				ShortMessage.NOTE_ON + ":69@" + nextStart,
				ShortMessage.NOTE_OFF + ":71@" + chordEnd,
				ShortMessage.NOTE_OFF + ":72@" + chordEnd,
				ShortMessage.NOTE_OFF + ":69@" + nextEnd), messages);
	}

	@Test
	public void selectionArticulationTogglesFlowToPlayback() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:1\n|Note|Dur:4th|Pos:2\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNotNull(editor.toggleArticulationOnSelection(Articulation.STACCATO));
			editor.getStaves().get(0).restoreSelection(3, 3);
			assertNotNull(editor.toggleArticulationOnSelection(Articulation.TENUTO));
			editor.getStaves().get(0).restoreSelection(4, 4);
			assertNotNull(editor.toggleArticulationOnSelection(Articulation.ACCENT));

			final Staff staff = editor.getScore().getStaff(0);
			assertTrue(((Note) staff.getElement(1)).isArticulation(Articulation.STACCATO));
			assertTrue(((Note) staff.getElement(2)).isArticulation(Articulation.TENUTO));
			assertTrue(((Note) staff.getElement(3)).isArticulation(Articulation.ACCENT));
		});
		final List<String> messages = playWithVelocity(settings.editor().getScore());
		assertEquals(List.of(
				"ON:71@0 vel 64",
				"OFF:71@" + Q / 2 + " vel 0",
				"ON:72@" + Q + " vel 64",
				"OFF:72@" + 2 * Q + " vel 0",
				"ON:74@" + 2 * Q + " vel 80",
				"OFF:74@" + (2 * Q + Q * 3 / 4) + " vel 0"), messages);
	}

	@Test
	public void selectionGraceEditFlowsToPlayback() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:1\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNotNull(editor.toggleArticulationOnSelection(Articulation.GRACE));
			assertTrue(((Note) editor.getScore().getStaff(0).getElement(1)).isGrace());
		});
		final List<String> messages = play(settings.editor().getScore());
		final long graceLength = Q * 3 / 16;
		assertEquals(List.of(
				ShortMessage.NOTE_ON + ":71@0",
				ShortMessage.NOTE_OFF + ":71@" + graceLength,
				ShortMessage.NOTE_ON + ":72@" + graceLength,
				ShortMessage.NOTE_OFF + ":72@" + (graceLength + Q * 3 / 4)), messages);
	}

	@Test
	public void armedDotsAndArticulationsFlowToPlayback() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final var toolBar = settings.context().getToolBarActions();
			toolBar.setDots(2);
			toolBar.setStaccato(true);
			toolBar.setAccent(true);
			assertNotNull(editor.enterNote());
			final Note inserted = (Note) editor.getScore().getStaff(0).getElement(0);
			assertEquals(2, inserted.getDuration().getDotted());
			assertTrue(inserted.isArticulation(Articulation.STACCATO));
			assertTrue(inserted.isArticulation(Articulation.ACCENT));
		});
		final List<String> messages = playWithVelocity(settings.editor().getScore());
		final long length = Q * 7 / 8;
		assertEquals(List.of(
				"ON:71@0 vel 80",
				"OFF:71@" + length + " vel 0"), messages);
	}

	@Test
	public void armedGraceFlowsToPlayback() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			settings.context().getToolBarActions().setGrace(true);
			assertNotNull(editor.enterNote());
			assertTrue(((Note) editor.getScore().getStaff(0).getElement(0)).isGrace());
		});
		final List<String> messages = play(settings.editor().getScore());
		assertEquals(List.of(
				ShortMessage.NOTE_ON + ":71@0",
				ShortMessage.NOTE_OFF + ":71@" + Q * 3 / 16), messages);
	}

	@Test
	public void graceWithStaccatoAndAccentFlowsToPlayback() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNotNull(editor.toggleArticulationOnSelection(Articulation.GRACE));
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNotNull(editor.toggleArticulationOnSelection(Articulation.STACCATO));
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNotNull(editor.toggleArticulationOnSelection(Articulation.ACCENT));
			final Note note = (Note) editor.getScore().getStaff(0).getElement(1);
			assertTrue(note.isGrace());
			assertTrue(note.isArticulation(Articulation.STACCATO));
			assertTrue(note.isArticulation(Articulation.ACCENT));
		});
		final List<String> messages = playWithVelocity(settings.editor().getScore());
		assertEquals(List.of(
				"ON:71@0 vel 80",
				"OFF:71@" + Q / 8 + " vel 0"), messages);
	}

	@Test
	public void graceWithTenutoFlowsToPlayback() throws Exception {
		final Settings settings = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNotNull(editor.toggleArticulationOnSelection(Articulation.GRACE));
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNotNull(editor.toggleArticulationOnSelection(Articulation.TENUTO));
			final Note note = (Note) editor.getScore().getStaff(0).getElement(1);
			assertTrue(note.isGrace());
			assertTrue(note.isArticulation(Articulation.TENUTO));
		});
		final List<String> messages = play(settings.editor().getScore());
		assertEquals(List.of(
				ShortMessage.NOTE_ON + ":71@0",
				ShortMessage.NOTE_OFF + ":71@" + Q / 4), messages);
	}

	private static List<String> play(final Score score) {
		final MidiMessages messages = collectMessages(score);
		final List<String> result = new ArrayList<>();
		for (final Long timestamp : messages.getTimestamps()) {
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				if (message instanceof PlayerUiMessage) {
					result.add("UI@" + message.getTimestamp());
				} else {
					final ShortMessage shortMessage = (ShortMessage) ((PlayerMidiMessage) message).getMessage();
					result.add(shortMessage.getCommand() + ":" + shortMessage.getData1() + "@" + message.getTimestamp());
				}
			}
		}
		return result;
	}

	private static List<String> playWithVelocity(final Score score) {
		final MidiMessages messages = collectMessages(score);
		final List<String> result = new ArrayList<>();
		for (final Long timestamp : messages.getTimestamps()) {
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				if (message instanceof PlayerUiMessage) {
					result.add("UI@" + message.getTimestamp());
				} else {
					final ShortMessage shortMessage = (ShortMessage) ((PlayerMidiMessage) message).getMessage();
					final String command = shortMessage.getCommand() == ShortMessage.NOTE_ON ? "ON" : "OFF";
					result.add(command + ":" + shortMessage.getData1() + "@" + message.getTimestamp() + " vel "
							+ shortMessage.getData2());
				}
			}
		}
		return result;
	}

	private static MidiMessages collectMessages(final Score score) {
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		final Staff staff = score.getStaff(0);
		for (int i = 0; i < staff.getElementsCount(); i++) {
			final VisibleElement element = staff.getElement(i);
			element.accept(visitor);
		}
		visitor.finalizeTies();
		return messages;
	}

	private static Settings build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-attr-midi", ".nwctxt");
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
