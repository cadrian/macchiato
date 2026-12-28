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
package net.cadrian.macchiatogui.midi;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.ShortMessage;
import javax.swing.Timer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;

/**
 * Short MIDI preview for notes entered from the keyboard.
 */
public final class MidiNotePreview {

	private static final Logger LOGGER = LoggerFactory.getLogger(MidiNotePreview.class);

	public static final int PREVIEW_DURATION_MS = 180;

	private final ApplicationContext context;

	public MidiNotePreview(final ApplicationContext context) {
		this.context = context;
	}

	public void preview(final Staff staff, final int midiNote, final int velocity) {
		if (staff == null) {
			return;
		}
		final ApplicationOptions options = context.getOptions();
		if (!options.isPlayNotesOnEntry() || !options.getMidiPortUsage().allowsNotesOnEntry()) {
			return;
		}
		final StaffProperties properties = staff.getProperties();
		final MidiOutputDevice device = context.getMidiPortManager().getPreviewDevice(properties.getDevice());
		if (device == null) {
			return;
		}
		final int channel = Math.max(0, Math.min(15, properties.getChannel()));
		final int note = Math.max(0, Math.min(127, midiNote));
		final int clampedVelocity = Math.max(1, Math.min(127, velocity));
		try {
			final ShortMessage noteOn = new ShortMessage();
			noteOn.setMessage(ShortMessage.NOTE_ON, channel, note, clampedVelocity);
			device.send(noteOn);
		} catch (final InvalidMidiDataException | RuntimeException e) {
			LOGGER.debug("Could not preview entered note", e);
			return;
		}
		final Timer timer = new Timer(PREVIEW_DURATION_MS, event -> {
			try {
				final ShortMessage noteOff = new ShortMessage();
				noteOff.setMessage(ShortMessage.NOTE_OFF, channel, note, 0);
				device.send(noteOff);
			} catch (final InvalidMidiDataException | RuntimeException e) {
				LOGGER.debug("Could not stop entered note preview", e);
			}
		});
		timer.setRepeats(false);
		timer.start();
	}

}
