/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.tool;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Test;

import net.cadrian.macchiatogui.script.LuaRuntime;

public class TestUserToolObjects {

	@Test
	public void objectModelSupportsNotePositionsPlayContextAndItemIteration() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-tool-objects");
		try {
			final Path script = dir.resolve("objects.nwcut.lua");
			Files.writeString(script, """
					local item = nwcItem.new('|Note|Dur:4th,Dotted|Pos:#0^,4|Opts:Stem=Up,Muted')
					nwcut.warn('type='..tostring(item.ObjType), 'base='..tostring(item:NoteDurBase()), 'dots='..tostring(item:NoteDots()))
					nwcut.warn('contains='..tostring(item:ContainsNotes()), 'hasdur='..tostring(item:HasDuration()))
					nwcut.warn('poscount='..tostring(item:GetNum('Pos') or 'nil'), 'stem='..tostring(item:Get('Opts','Stem')))
					local positions = {}
					for p in item:AllNotePositions() do table.insert(positions, p) end
					nwcut.warn('npositions='..tostring(#positions))
					nwcut.warn('first='..tostring(positions[1].Position)..':'..tostring(positions[1].Accidental)..':'..tostring(positions[1].Tied))
					nwcut.warn('last='..tostring(positions[#positions].Position))
					nwcut.warn('letter='..tostring(positions[1]:GetNoteName('Treble')), 'off='..tostring(positions[1]:GetAccidentalPitchOffset()))
					local ctx = nwcPlayContext.new()
					local clef = nwcItem.new('|Clef|Type:Treble')
					ctx:put(clef)
					local key = nwcItem.new('|Key|Signature:F#')
					ctx:put(key)
					nwcut.warn('midi='..tostring(ctx:GetNoteMidiPitch(positions[1])))
					ctx:put(item)
					nwcut.warn('tie='..tostring(ctx:FindTieIndex(positions[1])))
					local list = nwcOptList.new('10,20,abc')
					nwcut.warn('find='..tostring(list:Find('abc')))
					local group = nwcOptGroup.new('Stem=Up,Muted')
					nwcut.warn('group='..tostring(group))
					local np = nwcNotePos.new('b-2^')
					nwcut.warn('np='..tostring(np.Position)..':'..tostring(np.Accidental)..':'..tostring(np.Tied))
					local f = nwcFile.new()
					f:load(nwcut.items())
					local saved = StringBuilder.Writer(f)
					nwcut.warn('loaded='..tostring(saved:find('|Note|', 1, true) ~= nil))
					f:save()
					""", StandardCharsets.UTF_8);
			final String input = "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|StaffProperties|EndingBar:Section Close|BoundaryTop:12|BoundaryBottom:12|Lines:5\n"
					+ "|StaffInstrument|Trans:0|DynVel:10,30,45,60,75,92,108,127\n"
					+ "|Lyrics|Placement:Bottom|Align:Standard Rules|Offset:0\n"
					+ "|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "!NoteWorthyComposer-End\n";
			final UserToolResult result = new UserToolRuntime(new LuaRuntime(2000)).runStandalone(script, input, false,
					UserToolPromptHandler.DEFAULT);
			assertEquals(result.getError() + " " + result.getWarnings(), UserToolResult.Status.SUCCESS,
					result.getStatus());
			final String warnings = String.join("\n", result.getWarnings());
			assertTrue(warnings, warnings.contains("type=Note"));
			assertTrue(warnings, warnings.contains("base=4th"));
			assertTrue(warnings, warnings.contains("dots=1"));
			assertTrue(warnings, warnings.contains("contains=true"));
			assertTrue(warnings, warnings.contains("hasdur=true"));
			assertTrue(warnings, warnings.contains("stem=Up"));
			assertTrue(warnings, warnings.contains("npositions=2"));
			assertTrue(warnings, warnings.contains("first=0:#:true"));
			assertTrue(warnings, warnings.contains("last=4"));
			assertTrue(warnings, warnings.contains("letter=B"));
			assertTrue(warnings, warnings.contains("off=1"));
			assertTrue(warnings, warnings.contains("midi=72"));
			assertTrue(warnings, warnings.contains("tie=1"));
			assertTrue(warnings, warnings.contains("find=3"));
			assertTrue(warnings, warnings.contains("group=Stem=Up,Muted"));
			assertTrue(warnings, warnings.contains("np=-2:b:true"));
			assertTrue(warnings, warnings.contains("loaded=true"));
			assertTrue(result.getOutput().contains("|Note|Dur:4th|Pos:0"));
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void fileStaffMetadataFieldsAreMutableAndSaved() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-tool-meta");
		try {
			final Path script = dir.resolve("meta.nwcut.lua");
			Files.writeString(script, """
					local f = nwcFile.new():load(nwcut.items())
					f.SongInfo.Opts.Title = 'Renamed'
					f.Editor.Opts.ActiveStaff = 1
					local st = f:getSelection()
					st.StaffProperties.Opts.BoundaryBottom = 99
					st.StaffInstrument.Opts.Trans = 5
					st.Lyrics.Opts.Placement = 'Top'
					st.StaffProperties.Opts.Visible = 'N'
					local lines = {}
					f:save(function(line) table.insert(lines, line) end)
					nwcut.warn('count='..tostring(#lines), 'id='..tostring(f.SongInfo.ID))
					for _, line in ipairs(lines) do nwcut.write(line .. '\\n') end
					""", StandardCharsets.UTF_8);
			final String input = "!NoteWorthyComposer(2.751)\n"
					+ "|Editor|ActiveStaff:0|CaretIndex:0|CaretPos:0\n"
					+ "|SongInfo|Title:\"Old\"|Author:\"Me\"\n"
					+ "|PgSetup|StaffSize:26.25|Zoom:0\n"
					+ "|PgMargins|Left:2|Right:2|Top:2|Bottom:2|Mirror:N\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:0|BoundaryBottom:0|Lines:5\n"
					+ "|StaffInstrument|Trans:0|DynVel:10,30,45,60,75,92,108,127\n"
					+ "|Lyrics|Placement:Bottom|Align:Standard Rules|Offset:0\n"
					+ "|Lyric1|Text:\"la\"\n"
					+ "|Clef|Type:Treble\n"
					+ "!NoteWorthyComposer-End\n";
			final UserToolResult result = new UserToolRuntime(new LuaRuntime(2000)).runStandalone(script, input, false,
					UserToolPromptHandler.DEFAULT);
			assertEquals(result.getError() + " " + result.getWarnings(), UserToolResult.Status.SUCCESS,
					result.getStatus());
			assertTrue(result.getWarnings().stream().anyMatch(w -> w.contains("count=") && w.contains("id=nwcItem")));
			final String out = result.getOutput();
			assertTrue(out, out.contains("Title:\"Renamed\""));
			assertTrue(out, out.contains("ActiveStaff:1"));
			assertTrue(out, out.contains("BoundaryBottom:99"));
			assertTrue(out, out.contains("Trans:5"));
			assertTrue(out, out.contains("Placement:Top"));
			assertTrue(out, out.contains("Visible:N"));
			assertTrue(out, out.contains("|Clef|Type:Treble"));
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
