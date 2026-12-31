/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.tool;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.junit.Assume;
import org.junit.Test;
import org.luaj.vm2.LuaValue;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.parser.NwctxtDocument;
import net.cadrian.macchiatogui.script.LuaRuntime;

public class TestUserToolRuntime {

	private static final String CLIP = "!NoteWorthyComposer(2.751)\n"
			+ "|AddStaff|Name:\"S\"\n"
			+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:12|BoundaryBottom:12|Lines:5|Color:Default\n"
			+ "|StaffInstrument|Trans:0|DynVel:10,30,45,60,75,92,108,127\n"
			+ "|Clef|Type:Treble\n"
			+ "|TimeSig|Signature:4/4\n"
			+ "|Text|Text:\"C\"|Font:StaffItalic|Pos:0\n"
			+ "|Note|Dur:4th|Pos:0\n"
			+ "|Chord|Dur:4th|Pos:0,4\n"
			+ "|Note|Dur:4th,Slur|Pos:2\n"
			+ "|Note|Dur:4th|Pos:4\n"
			+ "|Bar\n"
			+ "!NoteWorthyComposer-End\n";

	@Test
	public void standaloneFilterProcEditsClipAndPreservesUnknownFields() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-tool-filter");
		try {
			final Path script = dir.resolve("filter.nwcut.lua");
			Files.writeString(script, """
					local function filterProc(item)
					    if item:IsFake() then return end
					    if (item:GetNum('Color') or 0) == 0 then
					        item:Set('Color', 4)
					    end
					end
					nwcut.loadFile():forSelection(filterProc):save()
					""", StandardCharsets.UTF_8);
			final String input = CLIP.replace("|Note|Dur:4th|Pos:0",
					"|Note|Dur:4th|Pos:0|FutureField:\"keep me\"");
			final UserToolRuntime runtime = new UserToolRuntime(new LuaRuntime(2000));
			final UserToolResult result = runtime.runStandalone(script, input, false,
					UserToolPromptHandler.DEFAULT);
			assertEquals("error: " + result.getError() + " warnings=" + result.getWarnings(),
					UserToolResult.Status.SUCCESS, result.getStatus());
			assertTrue(result.getWarnings().isEmpty());
			assertTrue(result.getOutput(), result.getOutput().contains("FutureField:\"keep me\"|Color:4"));
			assertTrue(result.getOutput(), result.getOutput().contains("|Clef|Type:Treble|Color:4"));
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void embeddedCorpusActionsRunAgainstClip() throws Exception {
		final Path plugins = Paths.get(System.getProperty("user.home"),
				".wine/drive_c/users/Public/Application Data/Noteworthy Software/nwc2/UserPlugins");
		Assume.assumeTrue("NWC Wine UserPlugins not installed", Files.isDirectory(plugins));
		final Path chordPlay = plugins.resolve("ChordPlay.nw.nwcuser.lua");
		Assume.assumeTrue(Files.isRegularFile(chordPlay));
		final ApplicationContext context = new ApplicationContext();
		context.getOptions().setPluginFolders(List.of(plugins));
		context.getPluginCatalog().refresh();
		final UserToolRuntime runtime = new UserToolRuntime(context.getLuaRuntime());
		final List<UserToolDescriptor> tools = runtime.discover(context.getPluginCatalog(), context);
		final UserToolDescriptor descriptor = tools.stream()
				.filter(t -> "ChordPlay.nw".equals(t.getPluginType()) && "Convert Text Chords".equals(t.getAction()))
				.findFirst().orElse(null);
		assertNotNull("Convert Text Chords discovered", descriptor);
		assertEquals("Clip", descriptor.getMode());
		final UserToolResult result = runtime.run(descriptor, CLIP, UserToolPromptHandler.DEFAULT);
		assertEquals("error: " + result.getError() + " warnings=" + result.getWarnings(),
				UserToolResult.Status.SUCCESS, result.getStatus());
		assertTrue(result.getOutput().contains("|User|ChordPlay.nw|"));
		assertTrue(result.getWarnings().stream().anyMatch(w -> w.contains("Change 1 object")));
	}

	@Test
	public void tabStaffCorpusActionUsesPlayContextAndMutatesItems() throws Exception {
		final Path plugins = Paths.get(System.getProperty("user.home"),
				".wine/drive_c/users/Public/Application Data/Noteworthy Software/nwc2/UserPlugins");
		Assume.assumeTrue("NWC Wine UserPlugins not installed", Files.isDirectory(plugins));
		final Path tab = plugins.resolve("TabStaff.nw.nwcuser.lua");
		Assume.assumeTrue(Files.isRegularFile(tab));
		final ApplicationContext context = new ApplicationContext();
		context.getOptions().setPluginFolders(List.of(plugins));
		context.getPluginCatalog().refresh();
		final UserToolRuntime runtime = new UserToolRuntime(context.getLuaRuntime());
		final UserToolDescriptor descriptor = new UserToolDescriptor(UserToolDescriptor.Kind.EMBEDDED, tab,
				"TabStaff.nw", "Create Tablature", "FileText", "TabStaff");
		final UserToolPromptHandler prompts = new UserToolPromptHandler() {
			@Override
			public LuaValue prompt(final String message, final String datatype, final LuaValue listvals,
					final LuaValue defaultValue) {
				return LuaValue.valueOf("guitar");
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
		final UserToolResult result = runtime.run(descriptor, CLIP, true, prompts);
		assertEquals("error: " + result.getError() + " warnings=" + result.getWarnings(),
				UserToolResult.Status.SUCCESS, result.getStatus());
		assertTrue(result.getWarnings().toString(), result.getOutput().contains("|User|TabStaff.nw|"));
		assertTrue(result.getWarnings().toString(), result.getOutput().contains("|User|TabFret.nw|"));
		assertTrue(result.getOutput(), result.getOutput().contains("BoundaryBottom:35"));
		assertTrue(result.getOutput(), result.getOutput().contains("|User|TabFret.nw|Pos:-32.0|S1:7"));
		assertNotNull(NwctxtDocument.parse(result.getOutput()));
	}

	@Test
	public void allListedEmbeddedCorpusActionsProduceExpectedEdits() throws Exception {
		final Path plugins = Paths.get(System.getProperty("user.home"),
				".wine/drive_c/users/Public/Application Data/Noteworthy Software/nwc2/UserPlugins");
		Assume.assumeTrue("NWC Wine UserPlugins not installed", Files.isDirectory(plugins));
		final ApplicationContext context = new ApplicationContext();
		context.getOptions().setPluginFolders(List.of(plugins));
		context.getPluginCatalog().refresh();
		final UserToolRuntime runtime = new UserToolRuntime(context.getLuaRuntime());
		final List<UserToolDescriptor> tools = runtime.discover(context.getPluginCatalog(), context);
		for (final String[] expected : new String[][] {
				{ "Arpeggio.ms", "Toggle" }, { "Tremolo.ms", "Apply" }, { "TremoloSingle.ms", "Apply" },
				{ "Slur.ms", "Add slur" }, { "LineSpan.nw", "Add a line span" }, { "Ottavamatic.ms", "Apply" },
				{ "Trill.ms", "Toggle" }, { "Envelope.hmm", "Shift" }, { "ChordPlay.nw", "Convert Text Chords" },
				{ "TabStaff.nw", "Create Tablature" } }) {
			assertTrue("missing discovered action " + expected[0] + "/" + expected[1],
					tools.stream().anyMatch(t -> expected[0].equals(t.getPluginType())
							&& expected[1].equals(t.getAction())));
		}

		final UserToolPromptHandler prompts = new UserToolPromptHandler() {
			@Override
			public LuaValue prompt(final String message, final String datatype, final LuaValue listvals,
					final LuaValue defaultValue) {
				if (message.startsWith("Enter a tuning")) {
					return LuaValue.valueOf("guitar");
				}
				if (message.startsWith("Select Tonic")) {
					return LuaValue.valueOf("C");
				}
				if (message.startsWith("Select Chord") || message.startsWith("Select Page")) {
					if (defaultValue != null && !defaultValue.isnil()) {
						return defaultValue;
					}
					return LuaValue.valueOf("C");
				}
				if (defaultValue != null && !defaultValue.isnil()) {
					return defaultValue;
				}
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

		assertTool(runtime, tools, "Arpeggio.ms", "Toggle", CLIP, false, prompts, "|User|Arpeggio.ms|");
		assertTool(runtime, tools, "Tremolo.ms", "Apply", CLIP, false, prompts, "|RestChord|");
		assertTool(runtime, tools, "TremoloSingle.ms", "Apply", CLIP, false, prompts, "|User|TremoloSingle.ms|");
		assertTool(runtime, tools, "Slur.ms", "Add slur", CLIP, false, prompts, "|User|Slur.ms|");
		assertTool(runtime, tools, "LineSpan.nw", "Add a line span", CLIP, false, prompts, "|User|LineSpan.nw|");
		assertTool(runtime, tools, "Ottavamatic.ms", "Apply", CLIP, false, prompts, "|Instrument|");
		assertTool(runtime, tools, "Trill.ms", "Toggle", CLIP, false, prompts, "|User|Trill.ms|");
		assertTool(runtime, tools, "Envelope.hmm", "Shift", CLIP, false, prompts, "|StaffInstrument|");

		final String envelopeInput = CLIP.replace("|Text|Text:\"C\"|Font:StaffItalic|Pos:0",
				"|User|Envelope.hmm|Pos:5|Step:2|Attack:1|Controller:7|Text:\"x\"|");
		final UserToolResult shifted = runTool(runtime, tools, "Envelope.hmm", "Shift", envelopeInput, false, prompts);
		assertEquals(shifted.getError() + " " + shifted.getWarnings(), UserToolResult.Status.SUCCESS,
				shifted.getStatus());
		assertTrue(shifted.getOutput(), shifted.getOutput().contains("Pos:6"));
	}

	private static void assertTool(final UserToolRuntime runtime, final List<UserToolDescriptor> tools,
			final String type, final String action, final String input, final boolean fileMode,
			final UserToolPromptHandler prompts, final String expected) {
		final UserToolResult result = runTool(runtime, tools, type, action, input, fileMode, prompts);
		assertEquals(type + "/" + action + " error=" + result.getError() + " warnings=" + result.getWarnings()
				+ " report=" + result.getReport(), UserToolResult.Status.SUCCESS, result.getStatus());
		assertTrue(type + "/" + action + " output:\n" + result.getOutput(), result.getOutput().contains(expected));
	}

	private static UserToolResult runTool(final UserToolRuntime runtime, final List<UserToolDescriptor> tools,
			final String type, final String action, final String input, final boolean fileMode,
			final UserToolPromptHandler prompts) {
		final UserToolDescriptor descriptor = tools.stream()
				.filter(t -> type.equals(t.getPluginType()) && action.equals(t.getAction())).findFirst().orElseThrow();
		return runtime.run(descriptor, input, fileMode, prompts);
	}

	@Test
	public void nwcutHelpersPromptsAndInvalidOutputAreHandled() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-tool-helpers");
		try {
			final Path script = dir.resolve("helpers.nwcut.lua");
			Files.writeString(script, """
					local answer = nwcut.prompt('Pick', '|a|b|c', 'b')
					local num = nwcut.prompt('Num', '#[-2,5,1]', 2)
					nwcut.warn('a='..tostring(answer), 'n='..tostring(num))
					nwcut.warn('enc='..nwcut.encodeText('a b'))
					nwcut.warn('dec='..nwcut.decodeText('"a b"'))
					nwcut.warn('ver='..nwcut.nwcversion())
					nwcut.warn('typ='..nwcut.typeOf(nwcItem.new('|Note|Dur:4th|Pos:0')))
					local score = nwcut.loadFile()
					local staff, i1, i2 = score:getSelection()
					local sb = StringBuilder.new(StringBuilder.Writer(staff.Items[1]))
					nwcut.warn('item='..tostring(sb))
					nwcut.setlevel(0)
					local count = 0
					for line in nwcut.items() do if line == '|Note|Dur:4th|Pos:0' then count = count + 1 end end
					nwcut.warn('items='..count)
					score:save()
					""", StandardCharsets.UTF_8);
			final UserToolPromptHandler prompts = new UserToolPromptHandler() {
				@Override
				public LuaValue prompt(final String message, final String datatype, final LuaValue listvals,
						final LuaValue defaultValue) {
					if (message.equals("Pick")) {
						return LuaValue.valueOf("b");
					}
					return LuaValue.valueOf(2);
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
			final UserToolResult result = new UserToolRuntime(new LuaRuntime(2000)).runStandalone(script, CLIP, false,
					prompts);
			assertEquals(result.getError() + " " + result.getWarnings(), UserToolResult.Status.SUCCESS,
					result.getStatus());
			assertTrue(result.getWarnings().stream().anyMatch(w -> w.contains("a=b") && w.contains("n=2")));
			assertTrue(result.getWarnings().stream().anyMatch(w -> w.contains("enc=\"a b\"")));
			assertTrue(result.getWarnings().stream().anyMatch(w -> w.contains("dec=a b")));
			assertTrue(result.getWarnings().stream().anyMatch(w -> w.contains("ver=2.75a")));
			assertTrue(result.getWarnings().stream().anyMatch(w -> w.contains("typ=nwcItem")));
			assertTrue(result.getWarnings().stream().anyMatch(w -> w.contains("items=") && w.contains("1")));

			final Path bad = dir.resolve("badoutput.nwcut.lua");
			Files.writeString(bad, "nwcut.write('not nwctxt')\n", StandardCharsets.UTF_8);
			final UserToolResult badResult = new UserToolRuntime(new LuaRuntime(2000)).runStandalone(bad, CLIP, false,
					UserToolPromptHandler.DEFAULT);
			assertEquals(UserToolResult.Status.ERROR, badResult.getStatus());
			assertTrue(badResult.getWarnings().stream().anyMatch(w -> w.contains("Invalid nwctxt output")));
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void filterProcFixturePreservesUnknownLinesAndUpdatesColors() throws Exception {
		final Path fixture = Path.of(TestUserToolRuntime.class.getResource("/nwc/xyAnalyzer.demo.nwctxt").toURI());
		final String input = Files.readString(fixture, StandardCharsets.UTF_8);
		final Path dir = Files.createTempDirectory("macchiato-tool-fixture");
		try {
			final Path script = dir.resolve("filter.nwcut.lua");
			Files.writeString(script, """
					local function filterProc(item)
					  if item:IsFake() then return end
					  if (item:GetNum('Color') or 0) == 0 then item:Set('Color',4) end
					end
					nwcut.loadFile():forSelection(filterProc):save()
					""", StandardCharsets.UTF_8);
			final UserToolResult result = new UserToolRuntime(new LuaRuntime(2000)).runStandalone(script, input, false,
					UserToolPromptHandler.DEFAULT);
			assertEquals(result.getError() + " " + result.getWarnings(), UserToolResult.Status.SUCCESS,
					result.getStatus());
			assertTrue(result.getOutput().contains("|Spacer|Width:475"));
			assertTrue(result.getOutput().contains("|User|xyAnalyzer.demo|Pos:8.5|Method:xyLyric|Parm1:2|Color:1"));
			assertTrue(result.getOutput().contains("|Clef|Type:Treble|Color:4"));
			assertNotNull(NwctxtDocument.parse(result.getOutput()));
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
