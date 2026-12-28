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

import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TestMidiDriverFactory {

	@Test
	public void testModeUsesSilentDriverWithNoPorts() {
		assertTrue(Boolean.getBoolean(MidiDriverFactory.TEST_PROPERTY));
		final MidiDriver driver = MidiDriverFactory.createDriver();
		assertTrue(driver instanceof SilentMidiDriver);
		assertTrue(driver.listInputPorts().isEmpty());
		assertTrue(driver.listOutputPorts().isEmpty());
	}

}
