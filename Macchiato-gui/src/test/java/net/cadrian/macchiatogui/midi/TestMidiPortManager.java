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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Sequencer;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.context.MidiPortUsage;
import net.cadrian.macchiatogui.midi.player.PlayerException;

public class TestMidiPortManager {

	private static final class FakeDevice implements MidiOutputDevice {
		private final String name;
		private boolean closed;

		FakeDevice(final String name) {
			this.name = name;
		}

		@Override
		public String getName() {
			return name;
		}

		@Override
		public void send(final MidiMessage... messages) {
			// not used
		}

		@Override
		public void close() throws IOException {
			closed = true;
		}

		@Override
		public Sequencer getSequencer() {
			throw new UnsupportedOperationException();
		}
	}

	private static final class FakeDriver implements MidiDriver {
		private final List<MidiPortInfo> ports = new ArrayList<>();
		private final List<FakeDevice> devices = new ArrayList<>();

		FakeDriver(final String... names) {
			for (final String name : names) {
				ports.add(new MidiPortInfo("out_" + name, name, "", "", MidiPortInfo.PortType.OUTPUT, null));
			}
		}

		@Override
		public List<MidiPortInfo> listInputPorts() {
			return List.of();
		}

		@Override
		public List<MidiPortInfo> listOutputPorts() {
			return ports;
		}

		@Override
		public MidiInputDevice openInput(final MidiPortInfo info) {
			throw new UnsupportedOperationException();
		}

		@Override
		public MidiOutputDevice openOutput(final MidiPortInfo info) throws MidiUnavailableException {
			final FakeDevice device = new FakeDevice(info.name());
			devices.add(device);
			return device;
		}
	}

	private static ApplicationOptions options(final MidiPortUsage usage, final String... devices) {
		final ApplicationOptions result = new ApplicationOptions(new Properties());
		result.setCollection(ApplicationOptions.USED_MIDI_DEVICES, devices);
		result.setMidiPortUsage(usage);
		return result;
	}

	@Test
	public void alwaysKeepsPortsOpenAcrossFocusChangesUntilShutdown() {
		final MidiPortManager manager = new MidiPortManager(new FakeDriver("A"), options(MidiPortUsage.ALWAYS, "A"));
		manager.applyPolicy();
		assertEquals(1, manager.getOpenDeviceCount());
		manager.setWindowActive(false);
		assertEquals(1, manager.getOpenDeviceCount());
		manager.shutdown();
		assertEquals(0, manager.getOpenDeviceCount());
	}

	@Test
	public void whileActiveReleasesOnFocusLoss() {
		final MidiPortManager manager = new MidiPortManager(new FakeDriver("A"),
				options(MidiPortUsage.WHILE_ACTIVE, "A"));
		manager.setWindowActive(true);
		assertEquals(1, manager.getOpenDeviceCount());
		manager.setWindowActive(false);
		assertEquals(0, manager.getOpenDeviceCount());
		manager.setWindowActive(true);
		assertEquals(1, manager.getOpenDeviceCount());
	}

	@Test
	public void whilePlayingOpensOnlyDuringPlayback() throws Exception {
		final MidiPortManager manager = new MidiPortManager(new FakeDriver("A"),
				options(MidiPortUsage.WHILE_PLAYING, "A"));
		manager.applyPolicy();
		assertEquals(0, manager.getOpenDeviceCount());
		assertNull(manager.getPreviewDevice(0));
		final List<MidiOutputDevice> devices = manager.acquirePlayback();
		assertEquals(1, devices.size());
		assertEquals(1, manager.getOpenDeviceCount());
		manager.releasePlayback();
		assertEquals(0, manager.getOpenDeviceCount());
	}

	@Test
	public void previewRespectsPlayNotesOnEntry() {
		final ApplicationOptions options = options(MidiPortUsage.ALWAYS, "A");
		final MidiPortManager manager = new MidiPortManager(new FakeDriver("A"), options);
		manager.applyPolicy();
		assertNotNull(manager.getPreviewDevice(0));
		options.setPlayNotesOnEntry(false);
		assertNull(manager.getPreviewDevice(0));
	}

	@Test
	public void missingDeviceFailsStrictPlaybackButNotIdleOpen() throws Exception {
		final MidiPortManager manager = new MidiPortManager(new FakeDriver("A"), options(MidiPortUsage.ALWAYS, "B"));
		manager.applyPolicy();
		assertEquals(0, manager.getOpenDeviceCount());
		try {
			manager.acquirePlayback();
			throw new AssertionError("expected PlayerException");
		} catch (final PlayerException e) {
			assertTrue(e.getMessage().contains("B"));
		}
	}

}
