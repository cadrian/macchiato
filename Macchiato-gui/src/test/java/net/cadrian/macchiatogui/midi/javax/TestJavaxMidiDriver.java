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
package net.cadrian.macchiatogui.midi.javax;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Receiver;
import javax.sound.midi.Transmitter;

import org.junit.Test;

import net.cadrian.macchiatogui.midi.MidiPortInfo;

public class TestJavaxMidiDriver {

	private static final class FakeInfo extends MidiDevice.Info {
		FakeInfo(final String name) {
			super(name, "vendor", "description", "1.0");
		}
	}

	private static final class FakeDevice implements MidiDevice {
		private final MidiDevice.Info info;
		private boolean open;
		private int closeCount;

		FakeDevice(final MidiDevice.Info info, final boolean open) {
			this.info = info;
			this.open = open;
		}

		@Override
		public MidiDevice.Info getDeviceInfo() {
			return info;
		}

		@Override
		public void open() {
			open = true;
		}

		@Override
		public void close() {
			if (open) {
				closeCount++;
			}
			open = false;
		}

		@Override
		public boolean isOpen() {
			return open;
		}

		@Override
		public long getMicrosecondPosition() {
			return 0;
		}

		@Override
		public int getMaxReceivers() {
			return -1;
		}

		@Override
		public int getMaxTransmitters() {
			return 0;
		}

		@Override
		public Receiver getReceiver() throws MidiUnavailableException {
			throw new UnsupportedOperationException();
		}

		@Override
		public List<Receiver> getReceivers() {
			return List.of();
		}

		@Override
		public Transmitter getTransmitter() throws MidiUnavailableException {
			throw new UnsupportedOperationException();
		}

		@Override
		public List<Transmitter> getTransmitters() {
			return List.of();
		}
	}

	@Test
	public void listingOutputPortsDoesNotCloseAlreadyOpenDevices() throws Exception {
		final MidiDevice.Info info = new FakeInfo("output");
		final FakeDevice device = new FakeDevice(info, true);
		final JavaxMidiDriver driver = new JavaxMidiDriver(i -> device, new MidiDevice.Info[] { info });
		final List<MidiPortInfo> ports = driver.listOutputPorts();
		assertEquals(1, ports.size());
		assertEquals("output", ports.get(0).name());
		assertTrue(device.isOpen());
		assertEquals(0, device.closeCount);
	}

	@Test
	public void listingOutputPortsClosesDevicesItProbedClosed() throws Exception {
		final MidiDevice.Info info = new FakeInfo("output");
		final FakeDevice device = new FakeDevice(info, false);
		final JavaxMidiDriver driver = new JavaxMidiDriver(i -> device, new MidiDevice.Info[] { info });
		assertEquals(1, driver.listOutputPorts().size());
		assertFalse(device.isOpen());
	}

}
