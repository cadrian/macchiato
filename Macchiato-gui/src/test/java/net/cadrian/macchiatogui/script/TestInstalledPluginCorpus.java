/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script;

import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

import org.junit.Assume;
import org.junit.Test;
import org.luaj.vm2.LuaValue;

import net.cadrian.macchiatogui.script.host.ScriptHosts;
import net.cadrian.macchiatogui.script.plugin.PluginApiAudit;

public class TestInstalledPluginCorpus {

	@Test
	public void installedCorpusCompilesAndLoadsInInitContext() throws Exception {
		final Path plugins = Paths.get(System.getProperty("user.home"),
				".wine/drive_c/users/Public/Application Data/Noteworthy Software/nwc2/UserPlugins");
		Assume.assumeTrue("NWC Wine UserPlugins not installed", Files.isDirectory(plugins));
		final List<Path> scripts;
		try (Stream<Path> stream = Files.list(plugins)) {
			scripts = stream.filter(Files::isRegularFile)
					.filter(p -> p.getFileName().toString().endsWith(".nwcuser.lua")).sorted().toList();
		}
		Assume.assumeFalse("no installed NWC plugins", scripts.isEmpty());
		final LuaRuntime runtime = new LuaRuntime(1000);
		for (final Path scriptFile : scripts) {
			final String fileName = scriptFile.getFileName().toString();
			final String type = fileName.substring(0, fileName.length() - ".nwcuser.lua".length());
			final PluginApiAudit.Result audit = PluginApiAudit.audit(
					Files.readString(scriptFile, StandardCharsets.UTF_8));
			assertTrue(fileName + " failed API audit: " + audit.issues(), audit.compatible());
			final LuaScript script = runtime.compileFile(scriptFile);
			final LuaSession session = runtime.newSession(ScriptHosts.standard());
			final LuaValue result = session.execute(script, LuaValue.valueOf(type));
			assertTrue(fileName + " did not return an event table", result.istable());
		}
	}

}
