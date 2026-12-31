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
package net.cadrian.macchiatogui.script.plugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Discovers NWC {@code UserPlugins} folders on native Windows and Wine
 * installations, plus explicit user-configured folders.
 */
public final class PluginFolderLocator {

	private static final String WIN_APP_SUFFIX = "Application Data/Noteworthy Software/nwc2/UserPlugins";
	private static final String WIN_ROAMING_SUFFIX = "Noteworthy Software/nwc2/UserPlugins";
	private static final String WIN_PROGRAM_SUFFIX = "NoteWorthy Composer/UserPlugins";

	private final String osName;
	private final Map<String, String> env;
	private final Path home;

	public PluginFolderLocator(final String osName, final Map<String, String> env, final Path home) {
		this.osName = osName == null ? "" : osName;
		this.env = env == null ? Map.of() : env;
		this.home = home == null ? Paths.get("") : home;
	}

	public static PluginFolderLocator system() {
		return new PluginFolderLocator(System.getProperty("os.name", ""), System.getenv(),
				Paths.get(System.getProperty("user.home", ".")));
	}

	public List<Path> locate(final List<Path> manualFolders) {
		final Set<Path> result = new LinkedHashSet<>();
		if (manualFolders != null) {
			for (final Path folder : manualFolders) {
				addIfDirectory(result, folder);
			}
		}
		if (osName.toLowerCase(Locale.ENGLISH).contains("win") || env.containsKey("PUBLIC")) {
			addWindowsCandidates(result);
		}
		addWineCandidates(result);
		return new ArrayList<>(result);
	}

	private void addWindowsCandidates(final Set<Path> result) {
		for (final String key : new String[] { "PUBLIC", "USERPROFILE" }) {
			final String base = env.get(key);
			if (base != null && !base.isBlank()) {
				addIfDirectory(result, Paths.get(base, WIN_APP_SUFFIX));
			}
		}
		for (final String key : new String[] { "APPDATA", "PROGRAMDATA", "ALLUSERSPROFILE" }) {
			final String base = env.get(key);
			if (base != null && !base.isBlank()) {
				addIfDirectory(result, Paths.get(base, WIN_ROAMING_SUFFIX));
			}
		}
		for (final String key : new String[] { "PROGRAMFILES", "PROGRAMFILES(X86)" }) {
			final String base = env.get(key);
			if (base != null && !base.isBlank()) {
				addIfDirectory(result, Paths.get(base, WIN_PROGRAM_SUFFIX));
			}
		}
	}

	private void addWineCandidates(final Set<Path> result) {
		final List<Path> prefixes = new ArrayList<>();
		final String configured = env.get("WINEPREFIX");
		if (configured != null && !configured.isBlank()) {
			for (final String part : configured.split(File.pathSeparator)) {
				if (!part.isBlank()) {
					prefixes.add(Paths.get(part));
				}
			}
		} else {
			prefixes.add(home.resolve(".wine"));
		}
		final Path localPrefixes = home.resolve(".local/share/wineprefixes");
		if (Files.isDirectory(localPrefixes)) {
			try (Stream<Path> children = Files.list(localPrefixes)) {
				children.filter(Files::isDirectory).forEach(prefixes::add);
			} catch (final IOException e) {
				// ignore unreadable optional prefix directory
			}
		}
		for (final Path prefix : prefixes) {
			addIfDirectory(result, prefix.resolve("drive_c/users/Public/" + WIN_APP_SUFFIX));
			final Path users = prefix.resolve("drive_c/users");
			if (Files.isDirectory(users)) {
				try (Stream<Path> children = Files.list(users)) {
					children.filter(Files::isDirectory)
							.forEach(user -> addIfDirectory(result, user.resolve(WIN_APP_SUFFIX)));
				} catch (final IOException e) {
					// ignore unreadable users directory
				}
			}
			addIfDirectory(result, prefix.resolve("drive_c/Program Files/" + WIN_PROGRAM_SUFFIX));
		}
	}

	private static void addIfDirectory(final Set<Path> result, final Path path) {
		if (Files.isDirectory(path)) {
			result.add(path.toAbsolutePath().normalize());
		}
	}

}
