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
package net.cadrian.macchiatogui.context;

import static org.junit.Assert.assertEquals;

import java.nio.file.Path;
import java.util.Map;

import org.junit.Test;

public class TestApplicationDirectories {

	@Test
	public void honorsXdgDirectories() {
		final ApplicationDirectories directories = new ApplicationDirectories("Linux",
				Map.of("XDG_CONFIG_HOME", "/cfg", "XDG_DATA_HOME", "/data", "XDG_STATE_HOME", "/state"),
				Path.of("/home/user"));
		assertEquals(Path.of("/cfg/macchiato"), directories.getConfigDirectory());
		assertEquals(Path.of("/data/macchiato"), directories.getDataDirectory());
		assertEquals(Path.of("/state/macchiato"), directories.getStateDirectory());
	}

	@Test
	public void fallsBackToXdgDefaults() {
		final ApplicationDirectories directories = new ApplicationDirectories("Linux",
				Map.of("XDG_CONFIG_HOME", " ", "XDG_DATA_HOME", ""), Path.of("/home/user"));
		assertEquals(Path.of("/home/user/.config/macchiato"), directories.getConfigDirectory());
		assertEquals(Path.of("/home/user/.local/share/macchiato"), directories.getDataDirectory());
		assertEquals(Path.of("/home/user/.local/state/macchiato"), directories.getStateDirectory());
	}

	@Test
	public void usesWindowsApplicationDataDirectories() {
		final ApplicationDirectories directories = new ApplicationDirectories("Windows 10",
				Map.of("APPDATA", "/roaming", "LOCALAPPDATA", "/local"), Path.of("/home/user"));
		assertEquals(Path.of("/roaming/macchiato"), directories.getConfigDirectory());
		assertEquals(Path.of("/local/macchiato"), directories.getDataDirectory());
		assertEquals(Path.of("/local/macchiato"), directories.getStateDirectory());
	}

	@Test
	public void windowsFallsBackToRoamingWhenLocalIsMissing() {
		final ApplicationDirectories directories = new ApplicationDirectories("Windows 10",
				Map.of("APPDATA", "/roaming"), Path.of("/home/user"));
		assertEquals(Path.of("/roaming/macchiato"), directories.getConfigDirectory());
		assertEquals(Path.of("/roaming/macchiato"), directories.getDataDirectory());
		assertEquals(Path.of("/roaming/macchiato"), directories.getStateDirectory());
	}

}
