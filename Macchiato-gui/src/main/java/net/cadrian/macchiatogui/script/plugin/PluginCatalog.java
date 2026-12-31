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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Discovers plugins, runs the initial API audit, and persists the two Manage
 * Objects flags through {@link ApplicationOptions}.
 */
public final class PluginCatalog {

	private static final Logger LOGGER = LoggerFactory.getLogger(PluginCatalog.class);
	private static final String SCRIPT_SUFFIX = ".nwcuser.lua";
	private static final Pattern VERSION = Pattern.compile("(?m)^--\\s*Version\\s+([^\\r\\n]+)");

	private final ApplicationOptions options;
	private final PluginFolderLocator locator;
	private final Map<String, PluginDescriptor> descriptors = new LinkedHashMap<>();
	private List<Path> folders = List.of();
	private boolean refreshed;

	public PluginCatalog(final ApplicationOptions options, final PluginFolderLocator locator) {
		this.options = options;
		this.locator = locator;
	}

	public synchronized void refresh() {
		descriptors.clear();
		folders = locator.locate(options.getPluginFolders());
		for (final Path folder : folders) {
			scanFolder(folder);
		}
		refreshed = true;
	}

	private void scanFolder(final Path folder) {
		try (Stream<Path> stream = Files.list(folder)) {
			stream.filter(Files::isRegularFile).filter(path -> path.getFileName().toString().endsWith(SCRIPT_SUFFIX))
					.sorted().forEach(this::addDescriptor);
		} catch (final IOException e) {
			LOGGER.warn("Could not scan plugin folder {}", folder, e);
		}
	}

	private void addDescriptor(final Path path) {
		final String fileName = path.getFileName().toString();
		final String type = fileName.substring(0, fileName.length() - SCRIPT_SUFFIX.length());
		if (type.isBlank() || descriptors.containsKey(type)) {
			return;
		}
		try {
			final String source = Files.readString(path, StandardCharsets.UTF_8);
			final PluginApiAudit.Result audit = PluginApiAudit.audit(source);
			final Matcher versionMatcher = VERSION.matcher(source);
			final String version = versionMatcher.find() ? versionMatcher.group(1).trim() : null;
			descriptors.put(type, new PluginDescriptor(type, path.toAbsolutePath().normalize(), version,
					audit.compatible(), audit.issues()));
		} catch (final IOException e) {
			LOGGER.warn("Could not read plugin script {}", path, e);
			descriptors.put(type, new PluginDescriptor(type, path.toAbsolutePath().normalize(), null, false,
					List.of("Could not read script: " + e.getMessage())));
		}
	}

	public synchronized List<PluginDescriptor> getDescriptors(final Score score) {
		ensureRefreshed();
		final Map<String, PluginDescriptor> result = new LinkedHashMap<>(descriptors);
		if (score != null) {
			for (int s = 0; s < score.getStaffCount(); s++) {
				final Staff staff = score.getStaff(s);
				for (int i = 0; i < staff.getElementsCount(); i++) {
					final VisibleElement element = staff.getElement(i);
					if (element instanceof final UserObject user && !result.containsKey(user.getObjectType())) {
						result.put(user.getObjectType(), PluginDescriptor.missing(user.getObjectType()));
					}
				}
			}
		}
		return new ArrayList<>(result.values());
	}

	public ApplicationOptions getOptions() {
		return options;
	}

	public synchronized PluginDescriptor getDescriptor(final String objectType) {
		ensureRefreshed();
		return descriptors.get(objectType);
	}

	public synchronized List<Path> getFolders() {
		ensureRefreshed();
		return folders;
	}

	public synchronized boolean isEnabled(final String objectType) {
		ensureRefreshed();
		final Boolean override = options.getPluginEnabled(objectType);
		if (override != null) {
			return override;
		}
		final PluginDescriptor descriptor = descriptors.get(objectType);
		return descriptor != null && descriptor.isAvailable();
	}

	public void setEnabled(final String objectType, final boolean enabled) {
		options.setPluginEnabled(objectType, enabled);
	}

	public synchronized boolean isNwc275Compatible(final String objectType) {
		ensureRefreshed();
		final Boolean override = options.getPluginNwc275Compatible(objectType);
		if (override != null) {
			return override;
		}
		final PluginDescriptor descriptor = descriptors.get(objectType);
		return descriptor != null && descriptor.isApiCompatible();
	}

	public void setNwc275Compatible(final String objectType, final boolean compatible) {
		options.setPluginNwc275Compatible(objectType, compatible);
	}

	private void ensureRefreshed() {
		if (!refreshed) {
			refresh();
		}
	}

}
