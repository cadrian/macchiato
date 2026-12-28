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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.sound.midi.ShortMessage;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestInstrumentChangeMidiRendering {

	private static final long Q = NoteDuration.Tick.QUARTER;

	@Test
	public void emitsBankAndProgramAtInstrumentChangeTimestamp() throws Exception {
		final Path file = Files.createTempFile("macchiato-instrument-midi", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|Instrument|Name:\"Flute\"|Patch:73|Bank:1,2|Pos:0\n"
					+ "|Note|Dur:4th|Pos:0\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		final Staff staff = score.getStaff(0);
		for (int i = 0; i < staff.getElementsCount(); i++) {
			final VisibleElement element = staff.getElement(i);
			element.accept(visitor);
		}
		visitor.finalizeTies();
		final List<String> result = new ArrayList<>();
		for (final Long timestamp : messages.getTimestamps()) {
			if (timestamp != Q) {
				continue;
			}
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				if (message instanceof final PlayerMidiMessage midi) {
					final ShortMessage shortMessage = (ShortMessage) midi.getMessage();
					if (shortMessage.getCommand() == ShortMessage.CONTROL_CHANGE
							|| shortMessage.getCommand() == ShortMessage.PROGRAM_CHANGE) {
						result.add(shortMessage.getCommand() + ":" + shortMessage.getData1() + ":"
								+ shortMessage.getData2());
					}
				}
			}
		}
		assertEquals(List.of(
				ShortMessage.CONTROL_CHANGE + ":0:1",
				ShortMessage.CONTROL_CHANGE + ":32:2",
				ShortMessage.PROGRAM_CHANGE + ":73:0"), result);
	}

}
