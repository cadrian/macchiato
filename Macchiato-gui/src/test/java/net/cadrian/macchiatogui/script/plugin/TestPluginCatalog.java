/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.plugin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Comparator;
import java.util.Map;
import java.util.Properties;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.UserObject;

public class TestPluginCatalog {

	@Test
	public void locatesWindowsAndWineFoldersPlusManualFolders() throws Exception {
		final Path root = Files.createTempDirectory("macchiato-plugin-locator");
		try {
			final Path publicDir = root.resolve("windows-public");
			final Path winPlugins = publicDir
					.resolve("Application Data/Noteworthy Software/nwc2/UserPlugins");
			Files.createDirectories(winPlugins);
			final Path winePrefix = root.resolve("wine-prefix");
			final Path winePlugins = winePrefix
					.resolve("drive_c/users/Public/Application Data/Noteworthy Software/nwc2/UserPlugins");
			Files.createDirectories(winePlugins);
			final Path manual = root.resolve("manual");
			Files.createDirectories(manual);

			final PluginFolderLocator windows = new PluginFolderLocator("Windows 10", Map.of("PUBLIC",
					publicDir.toString(), "WINEPREFIX", winePrefix.toString()), root);
			final List<Path> located = windows.locate(List.of(manual, manual));
			assertTrue(located.contains(manual.toAbsolutePath().normalize()));
			assertTrue(located.contains(winPlugins.toAbsolutePath().normalize()));
			assertTrue(located.contains(winePlugins.toAbsolutePath().normalize()));
			assertEquals(located.size(), located.stream().distinct().count());

			final PluginFolderLocator linux = new PluginFolderLocator("Linux", Map.of("WINEPREFIX",
					winePrefix.toString()), root);
			final List<Path> wineOnly = linux.locate(List.of());
			assertTrue(wineOnly.contains(winePlugins.toAbsolutePath().normalize()));
			assertFalse(wineOnly.contains(winPlugins.toAbsolutePath().normalize()));
		} finally {
			deleteRecursively(root);
		}
	}

	@Test
	public void discoversAuditsAndPersistsManageObjectsFlags() throws Exception {
		final Path root = Files.createTempDirectory("macchiato-plugin-catalog");
		try {
			final Path folder = root.resolve("UserPlugins");
			Files.createDirectories(folder);
			Files.writeString(folder.resolve("Good.Type.nwcuser.lua"),
					"-- Version 1.2\nreturn { draw = function() nwc.hasTypeface('X'); nwcdraw.setFont('A', 1) end }\n",
					StandardCharsets.UTF_8);
			Files.writeString(folder.resolve("Odd.Type.nwcuser.lua"),
					"return { draw = function() nwc.futureThing() end }\n", StandardCharsets.UTF_8);
			Files.writeString(folder.resolve("Ignore.nwcuser.lua.bak"), "return {}\n", StandardCharsets.UTF_8);
			Files.writeString(folder.resolve("Download.nwcuser.dl"), "return {}\n", StandardCharsets.UTF_8);

			final ApplicationOptions options = new ApplicationOptions(new Properties());
			options.setPluginFolders(List.of(folder));
			final PluginFolderLocator locator = new PluginFolderLocator("Linux",
					Map.of("WINEPREFIX", root.resolve("no-wine").toString()), root);
			final PluginCatalog catalog = new PluginCatalog(options, locator);
			catalog.refresh();
			final List<PluginDescriptor> descriptors = catalog.getDescriptors(null);
			assertEquals(2, descriptors.size());
			final PluginDescriptor good = catalog.getDescriptor("Good.Type");
			assertNotNull(good);
			assertEquals("1.2", good.getVersion());
			assertTrue(good.isApiCompatible());
			assertTrue(catalog.isEnabled("Good.Type"));
			assertTrue(catalog.isNwc275Compatible("Good.Type"));
			final PluginDescriptor odd = catalog.getDescriptor("Odd.Type");
			assertNotNull(odd);
			assertFalse(odd.isApiCompatible());
			assertTrue(odd.getApiIssues().stream().anyMatch(i -> i.contains("futureThing")));
			assertFalse(catalog.isNwc275Compatible("Odd.Type"));

			catalog.setEnabled("Good.Type", false);
			catalog.setNwc275Compatible("Odd.Type", true);
			assertEquals(Boolean.FALSE, options.getPluginEnabled("Good.Type"));
			assertFalse(catalog.isEnabled("Good.Type"));
			assertEquals(Boolean.TRUE, options.getPluginNwc275Compatible("Odd.Type"));
			assertTrue(catalog.isNwc275Compatible("Odd.Type"));

			final Score score = new Score("test");
			final Staff staff = new Staff();
			final UserObject missing = new UserObject();
			missing.setObjectType("Missing.Type");
			staff.addElement(missing);
			score.addStaff(staff);
			final List<PluginDescriptor> withScore = catalog.getDescriptors(score);
			assertEquals(3, withScore.size());
			final PluginDescriptor missingDescriptor = catalog.getDescriptor("Missing.Type");
			assertNull(missingDescriptor);
			assertTrue(withScore.stream().anyMatch(d -> d.getObjectType().equals("Missing.Type")
					&& !d.isAvailable() && d.getStatus().contains("Missing")));
			assertFalse(catalog.isEnabled("Missing.Type"));
		} finally {
			deleteRecursively(root);
		}
	}

	private static void deleteRecursively(final Path path) throws Exception {
		if (!Files.exists(path)) {
			return;
		}
		try (var stream = Files.walk(path)) {
			stream.sorted(Comparator.reverseOrder()).forEach(p -> {
				try {
					Files.deleteIfExists(p);
				} catch (final Exception e) {
					throw new RuntimeException(e);
				}
			});
		}
	}

}
