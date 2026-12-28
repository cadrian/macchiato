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

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

public class ApplicationOptions {

	public static ApplicationOptions load() throws IOException {
		return new ApplicationOptions();
	}

	private static final Path configDirectory;

	public static final String USED_MIDI_DEVICES = "UsedMidiDevices";
	public static final String FILE_HISTORY = "FileHistory";

	static {
		final Path configRootDirectory;
		final String os = System.getProperty("os.name").toLowerCase(Locale.ENGLISH);
		final String home = System.getProperty("user.home");

		if (os.contains("win")) {
			// Windows: %APPDATA% (e.g., C:\Users\Name\AppData\Roaming)
			final String appData = System.getenv("APPDATA");
			if (appData != null && !appData.isEmpty()) {
				configRootDirectory = Paths.get(appData);
			} else {
				configRootDirectory = Paths.get(home, "AppData", "Roaming");
			}
		} else {
			// Linux / Unix / macOS: Respect XDG_CONFIG_HOME, fallback to ~/.config
			final String xdgConfig = System.getenv("XDG_CONFIG_HOME");
			if (xdgConfig != null && !xdgConfig.isEmpty()) {
				configRootDirectory = Paths.get(xdgConfig);
			} else {
				configRootDirectory = Paths.get(home, ".config");
			}
		}
		configDirectory = configRootDirectory.resolve("macchiato");
	}

	private final Properties properties = new Properties();

	private ApplicationOptions() throws IOException {
		reload();
	}

	public void reload() throws IOException, FileNotFoundException {
		properties.clear();
		try (InputStream is = ApplicationOptions.class.getResourceAsStream("/application.properties")) {
			properties.load(is);
		}
		if (configDirectory.toFile().exists()) {
			try (InputStream is = new FileInputStream(configDirectory.resolve("application.properties").toFile())) {
				properties.load(is);
			}
		}
	}

	public String get(final String key) {
		return properties.getProperty(key);
	}

	public void set(final String key, final String value) {
		if (value == null) {
			properties.remove(key);
		} else {
			properties.setProperty(key, value);
		}
	}

	public String[] getCollection(final String key) {
		final String countStr = properties.getProperty(key + ".count");
		if (countStr == null) {
			return null;
		}
		final int count = Integer.parseInt(countStr);
		final String[] result = new String[count];
		for (int i = 0; i < count; i++) {
			result[i] = properties.getProperty(key + "." + i);
		}
		return result;
	}

	public void setCollection(final String key, final String... values) {
		setCollection(key, values == null ? null : Arrays.asList(values));
	}

	public void setCollection(final String key, final List<String> values) {
		final String countStr = properties.getProperty(key + ".count");
		if (countStr != null) {
			final int count = Integer.parseInt(countStr);
			for (int i = 0; i < count; i++) {
				properties.remove(key + "." + i);
			}
		}
		if (values == null) {
			properties.remove(key + ".count");
		} else {
			final int count = values.size();
			properties.setProperty(key + ".count", Integer.toString(count));
			for (int i = 0; i < count; i++) {
				properties.setProperty(key + "." + i, values.get(i));
			}
		}
	}

	public void save() throws IOException {
		if (!Files.exists(configDirectory)) {
			Files.createDirectories(configDirectory);
		}
		try (OutputStream os = new FileOutputStream(configDirectory.resolve("application.properties").toFile())) {
			properties.store(os, "Macchiato Application Options");
		}
	}

}
