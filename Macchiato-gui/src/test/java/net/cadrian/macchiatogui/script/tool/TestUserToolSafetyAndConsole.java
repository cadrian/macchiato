/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.tool;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import org.junit.Assume;
import org.junit.Test;
import org.luaj.vm2.LuaValue;

import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.nwc.parser.NwctxtDocument;
import net.cadrian.macchiatogui.script.LuaRuntime;
import net.cadrian.macchiatogui.script.plugin.PluginCatalog;
import net.cadrian.macchiatogui.script.plugin.PluginFolderLocator;

public class TestUserToolSafetyAndConsole {

	private static final String INPUT = "!NoteWorthyComposer(2.751)\n"
			+ "|AddStaff|Name:\"S\"\n"
			+ "|Clef|Type:Treble\n"
			+ "|Note|Dur:4th|Pos:0|FutureField:\"keep me\"\n"
			+ "|Note|Dur:4th|Pos:0\n"
			+ "!NoteWorthyComposer-End\n";

	@Test
	public void changedUnknownFieldRejectsOutputAndDisablesTool() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-tool-guard");
		try {
			final Path script = dir.resolve("bad.nwcut.lua");
			Files.writeString(script, """
					local score = nwcut.loadFile()
					score:forSelection(function(item)
					  if item.ObjType == 'Note' then item:Set('FutureField', 'changed') end
					end)
					score:save()
					""", StandardCharsets.UTF_8);
			final ApplicationOptions options = new ApplicationOptions(new Properties());
			options.setPluginFolders(List.of(dir));
			final PluginCatalog catalog = new PluginCatalog(options,
					new PluginFolderLocator("Linux", java.util.Map.of("WINEPREFIX", dir.resolve("none").toString()), dir));
			catalog.refresh();
			final UserToolRuntime runtime = new UserToolRuntime(new LuaRuntime(2000), catalog);
			final UserToolResult result = runtime.runStandalone(script, INPUT, false, UserToolPromptHandler.DEFAULT);
			assertEquals(UserToolResult.Status.ERROR, result.getStatus());
			assertTrue(result.getOutput().isEmpty());
			assertTrue(result.getWarnings().stream().anyMatch(w -> w.contains("bad.nwcut.lua")
					|| w.contains("FutureField")));
			assertTrue(result.getWarnings().stream().anyMatch(w -> w.contains("FutureField")));
			assertFalse(catalog.isEnabled(script.toAbsolutePath().normalize().toString()));
			assertEquals(Boolean.FALSE, options.getPluginEnabled(script.toAbsolutePath().normalize().toString()));
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void addedUnknownTagIsRejected() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-tool-tag");
		try {
			final Path script = dir.resolve("tag.nwcut.lua");
			Files.writeString(script, """
					local score = nwcut.loadFile()
					local staff = score:getSelection()
					table.insert(staff.Items, nwcItem.new('|FutureTag|Foo:Bar'))
					score:save()
					""", StandardCharsets.UTF_8);
			final UserToolResult result = new UserToolRuntime(new LuaRuntime(2000)).runStandalone(script, INPUT, false,
					UserToolPromptHandler.DEFAULT);
			assertEquals(UserToolResult.Status.ERROR, result.getStatus());
			assertTrue(result.getWarnings().stream().anyMatch(w -> w.contains("FutureTag")));
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void consoleToolProtocolHandlesExitCodesAndPrompts() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-console-tool");
		try {
			final Path ok = dir.resolve("ok.nwcut.sh");
			Files.writeString(ok, "#!/bin/sh\ncat\n", StandardCharsets.UTF_8);
			ok.toFile().setExecutable(true);
			final UserToolDescriptor okDescriptor = new UserToolDescriptor(UserToolDescriptor.Kind.CONSOLE, ok,
					"ok", "ok", "Clip", "ok");
			final UserToolResult okResult = new ConsoleToolAdapter().run(okDescriptor, INPUT, false,
					UserToolPromptHandler.DEFAULT);
			assertEquals(okResult.getError() + " " + okResult.getWarnings(), UserToolResult.Status.SUCCESS,
					okResult.getStatus());
			assertEquals(INPUT.trim(), okResult.getOutput().trim());

			final Path warn = dir.resolve("warn.nwcut.sh");
			Files.writeString(warn, "#!/bin/sh\necho 'report line'\necho 'some warning' >&2\nexit 99\n",
					StandardCharsets.UTF_8);
			warn.toFile().setExecutable(true);
			final UserToolDescriptor warnDescriptor = new UserToolDescriptor(UserToolDescriptor.Kind.CONSOLE,
					warn, "warn", "warn", "Clip", "warn");
			final UserToolResult warnResult = new ConsoleToolAdapter().run(warnDescriptor, INPUT, false,
					UserToolPromptHandler.DEFAULT);
			assertEquals(UserToolResult.Status.REPORT, warnResult.getStatus());
			assertTrue(warnResult.getReport().contains("report line"));
			assertTrue(warnResult.getWarnings().contains("some warning"));

			final Path bad = dir.resolve("bad.nwcut.sh");
			Files.writeString(bad, "#!/bin/sh\necho 'oops' >&2\nexit 1\n", StandardCharsets.UTF_8);
			bad.toFile().setExecutable(true);
			final UserToolDescriptor badDescriptor = new UserToolDescriptor(UserToolDescriptor.Kind.CONSOLE, bad,
					"bad", "bad", "Clip", "bad");
			final UserToolResult badResult = new ConsoleToolAdapter().run(badDescriptor, INPUT, false,
					UserToolPromptHandler.DEFAULT);
			assertEquals(UserToolResult.Status.ERROR, badResult.getStatus());
			assertTrue(badResult.getWarnings().contains("oops"));

			final ConsoleToolAdapter.PromptDirective directive = ConsoleToolAdapter
					.parsePrompt("<PROMPT:Number=#[-2,5,1]>");
			assertNotNull(directive);
			assertEquals("Number", directive.label());
			assertEquals("#[-2,5,1]", directive.datatype());

			final Path promptTool = dir.resolve("prompt.nwcut.sh");
			Files.writeString(promptTool, """
					#!/bin/sh
					while IFS= read -r line; do
					  case "$line" in
					    '!NoteWorthyComposer-End') break;;
					  esac
					done
					echo '<PROMPT:HowMany=#[-2,5,1]>'
					read answer
					echo "answer=$answer"
					exit 0
					""", StandardCharsets.UTF_8);
			promptTool.toFile().setExecutable(true);
			final UserToolDescriptor promptDescriptor = new UserToolDescriptor(UserToolDescriptor.Kind.CONSOLE,
					promptTool, "prompt", "prompt", "Clip", "prompt");
			final UserToolPromptHandler promptHandler = new UserToolPromptHandler() {
				@Override
				public LuaValue prompt(final String message, final String datatype, final LuaValue listvals,
						final LuaValue defaultValue) {
					return LuaValue.valueOf(3);
				}

				@Override
				public int msgbox(final String message, final String title) {
					return 0;
				}

				@Override
				public int askbox(final String message, final String title, final int flags) {
					return 1;
				}
			};
			final UserToolResult promptResult = new ConsoleToolAdapter().run(promptDescriptor, INPUT, false,
					promptHandler);
			assertEquals(promptResult.getError() + " " + promptResult.getWarnings(), UserToolResult.Status.SUCCESS,
					promptResult.getStatus());
			assertTrue(promptResult.getOutput(), promptResult.getOutput().contains("answer=3"));
		} finally {
			deleteRecursively(dir);
		}
	}

	private static void deleteRecursively(final Path path) throws Exception {
		if (!Files.exists(path)) {
			return;
		}
		try (var stream = Files.walk(path)) {
			stream.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
				try {
					Files.deleteIfExists(p);
				} catch (final Exception e) {
					throw new RuntimeException(e);
				}
			});
		}
	}
}
