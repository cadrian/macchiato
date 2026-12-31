/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.plugin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.gui.print.PrintView;
import net.cadrian.macchiatogui.gui.print.PrintViewBuilder;
import net.cadrian.macchiatogui.gui.print.SystemStartElements;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SongInfo;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.UserObjectClass;
import net.cadrian.macchiatogui.nwc.parser.NwctxtValue;

public class TestPluginApiHooks {

	private static final String SCRIPT = """
			local userType = ...
			local spec = {
			  {id='Value', type='int', default=1, min=0, max=100},
			  {id='Found', type='text', default=''},
			  {id='Prop', type='text', default=''},
			  {id='NextDur', type='text', default=''},
			  {id='Tr', type='text', default=''},
			  {id='UiBlocked', type='text', default=''},
			}
			local menu = {
			  {type='command', name='Increment', separator=false, disable=false, checkmark=false, data=1},
			  {type='choice', name='Choose', list={'A','B','C'}, default='A', data=2},
			}
			local function menuInit(t)
			  menu[1].checkmark = t.Value > 1
			end
			local function menuClick(t, menuidx, choice)
			  if menuidx == 1 then
			    t.Value = t.Value + 1
			  else
			    t.Value = t.Value + (choice or 0)
			  end
			end
			local function onChar(t, c)
			  if c == string.byte('k') then
			    t.Value = t.Value + 2
			    return true
			  end
			  return false
			end
			local function transpose(t, semitones, notepos, updpatch)
			  t.Value = t.Value + math.abs(semitones)
			  t.Tr = tostring(notepos) .. ':' .. tostring(updpatch)
			end
			local function span(t)
			  return 2, 'notes'
			end
			local function audit(t)
			  local idx = nwc.ntnidx
			  idx:reset()
			  if idx:find('next', 'noteAt', 0) then
			    t.Found = idx:objType() .. ':' .. tostring(idx:objProp('Pos'))
			    local props = idx:propTable()
			    t.Prop = tostring(props.Pos) .. ':' .. tostring(props.Dur)
			  end
			  local d = nwc.drawpos
			  d:reset()
			  if d:find('next', 'duration') then
			    t.NextDur = tostring(d:durationBase())
			  end
			  if nwcui.msgbox('must not open during audit') == nil then
			    t.UiBlocked = 'yes'
			  end
			end
			local function draw(t)
			  local w = nwcdraw.calcTextSize(t.Found)
			  if not nwcdraw.isDrawing() then return w end
			  local user = nwcdraw.user
			  local info = nwcdraw.getSongInfo('Title')
			  local target = nwcdraw.getTarget()
			  nwcdraw.setFontClass('StaffBold')
			  nwcdraw.alignText('baseline', 'center')
			  nwcdraw.moveTo(0, 0)
			  nwcdraw.text(tostring(info) .. ':' .. tostring(user:isAutoInsert()) .. ':' .. target)
			  nwcdraw.setPen('wavy', 100)
			  nwcdraw.moveTo(0, -2)
			  nwcdraw.curve('Upward', 1, -3, 2, -2)
			  nwcdraw.barSegment('Double', 1, -1)
			  nwcdraw.rectangle(1, 1)
			  nwcdraw.ellipse(0.2)
			end
			return {
			  spec = spec,
			  create = function(t) if userType then t.Value = 1 end end,
			  audit = audit,
			  menu = menu,
			  menuInit = menuInit,
			  menuClick = menuClick,
			  onChar = onChar,
			  transpose = transpose,
			  span = span,
			  draw = draw,
			}
			""";

	@Test
	public void hooksAndGeometryApiRunEndToEnd() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-plugin-api");
		try {
			Files.writeString(dir.resolve("Test.Api.nwcuser.lua"), SCRIPT, StandardCharsets.UTF_8);
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();

			final Score score = new Score("api");
			final SongInfo info = score.getProperties().getSongInfo();
			info.setTitle("My Song");
			final Staff staff = new Staff();
			staff.addElement(new Clef());
			final UserObject user = new UserObject();
			user.setObjectType("Test.Api");
			user.setObjectClass(UserObjectClass.STAFF_SIG);
			user.setPosition(0);
			user.setProperty("Value", "1");
			staff.addElement(user);
			final Note note = new Note();
			final Duration duration = new Duration();
			duration.setDuration(NoteDuration.QUARTER);
			note.setDuration(duration);
			note.setPosition(0, 0f);
			staff.addElement(note);
			score.addStaff(staff);

			final StaffEditor[] staffHolder = new StaffEditor[1];
			SwingUtilities.invokeAndWait(() -> {
				final PrintView view = new PrintViewBuilder().build(context, score, 35.0);
				staffHolder[0] = view.getStaves().get(0);
			});
			context.getPluginRuntime().auditStaff(staff);
			assertEquals("Note:0", decoded(user.getProperty("Found")));
			assertEquals("0:4th", decoded(user.getProperty("Prop")));
			assertEquals("Quarter", decoded(user.getProperty("NextDur")));
			assertEquals("yes", decoded(user.getProperty("UiBlocked")));

			final int modelIndex = staff.indexOf(user);
			final List<PluginMenuItem> menuItems = context.getPluginRuntime().getMenuItems(user, staff, modelIndex);
			assertEquals(2, menuItems.size());
			assertFalse(menuItems.get(0).checkmark());
			assertTrue(menuItems.get(1).isChoice());
			assertEquals(List.of("A", "B", "C"), menuItems.get(1).list());

			assertTrue(context.getPluginRuntime().menuClick(user, staff, modelIndex, 1, 0));
			assertEquals("2", user.getProperty("Value"));
			final List<PluginMenuItem> updated = context.getPluginRuntime().getMenuItems(user, staff, modelIndex);
			assertTrue(updated.get(0).checkmark());
			assertTrue(context.getPluginRuntime().menuClick(user, staff, modelIndex, 2, 2));
			assertEquals("4", user.getProperty("Value"));

			assertFalse(context.getPluginRuntime().onChar(user, staff, modelIndex, 'x'));
			assertTrue(context.getPluginRuntime().onChar(user, staff, modelIndex, 'k'));
			assertEquals("6", user.getProperty("Value"));

			assertTrue(context.getPluginRuntime().transpose(user, staff, modelIndex, -3, 2.5f, true));
			assertEquals("9", user.getProperty("Value"));
			assertEquals("2.5:true", decoded(user.getProperty("Tr")));

			final var span = context.getPluginRuntime().span(user, staff, modelIndex);
			assertEquals(2.0, span.arg1().todouble(), 0.001);
			assertEquals("notes", span.arg(2).tojstring());

			// Cache a print-context plugin width, then build a later-system synthetic StaffSig.
			final PrintView printView = new PrintViewBuilder().build(context, score, 35.0);
			final StaffEditor printStaff = printView.getStaves().get(0);
			final SystemStartElements.Starts starts = SystemStartElements.build(List.of(printStaff), null, 1000L,
					35.0, null);
			final List<net.cadrian.macchiatogui.gui.editor.MusicalElement> synthetic = starts.elementsByStaff()
					.get(printStaff.getIndex());
			assertNotNull(synthetic);
			final UserObjectElement auto = synthetic.stream()
					.filter(UserObjectElement.class::isInstance)
					.map(UserObjectElement.class::cast)
					.findFirst().orElse(null);
			assertNotNull(auto);
			assertTrue(auto.isAutoInsert());
			assertEquals(1000L, auto.getStartTime());

			// Draw through the real plugin bridge in an editor context.
			final ScoreEditor[] editorHolder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(() -> editorHolder[0] = new ScoreEditor("api", score, context, null, null,
					null));
			final ScoreEditor editor = editorHolder[0];
			editor.awaitLayout();
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor viewStaff = editor.getStaves().get(0);
				UserObjectElement viewElement = null;
				for (int i = 0; i < viewStaff.getElementsCount(); i++) {
					if (viewStaff.getElement(i) instanceof final UserObjectElement candidate
							&& candidate.getModelElement() == user) {
						viewElement = candidate;
					}
				}
				assertNotNull(viewElement);
				final BufferedImage image = new BufferedImage(300, 200, BufferedImage.TYPE_INT_RGB);
				final Graphics2D g2 = image.createGraphics();
				try {
					g2.setColor(Color.WHITE);
					g2.fillRect(0, 0, 300, 200);
					viewElement.draw(g2, 60, 100, false, editor.getZoom(), new ScoreDrawContext());
				} finally {
					g2.dispose();
				}
				int ink = 0;
				for (int y = 0; y < 200; y++) {
					for (int x = 0; x < 300; x++) {
						if (image.getRGB(x, y) != Color.WHITE.getRGB()) {
							ink++;
						}
					}
				}
				assertTrue("expected drawn plugin ink", ink > 0);

				// UI key hook and transpose hook route through editor undo edits.
				viewStaff.restoreSelection(2, 2);
				final String beforeKey = user.getProperty("Value");
				assertTrue(editor.handlePluginKeyChar('k'));
				final UserObject afterKey = (UserObject) score.getStaff(0).getElement(1);
				assertEquals(Integer.parseInt(beforeKey) + 2, Integer.parseInt(afterKey.getProperty("Value")));
				final net.cadrian.macchiatogui.gui.editor.StaffEditor rebuilt = editor.getStaves().get(0);
				rebuilt.restoreSelection(2, 2);
				final String beforeTranspose = afterKey.getProperty("Value");
				assertNotNull(editor.transposeSelectedUserObject(-1, 2.5f, false));
				final UserObject afterTranspose = (UserObject) score.getStaff(0).getElement(1);
				assertEquals(Integer.parseInt(beforeTranspose) + 1,
						Integer.parseInt(afterTranspose.getProperty("Value")));
				assertEquals("2.5:false", decoded(afterTranspose.getProperty("Tr")));
			});
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void spanClassAutoInsertsOnLaterPrintedSystemStarts() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-plugin-span");
		try {
			Files.writeString(dir.resolve("Test.Span.nwcuser.lua"), """
					local userType = ...
					return {
					  spec = {{id='Span', type='int', default=2}},
					  audit = function(t) t.Class = 'Span' end,
					  span = function(t) return t.Span, 'notes' end,
					  width = function(t) return 0 end,
					  draw = function(t)
					    if not nwcdraw.isDrawing() then return 0 end
					    if not nwcdraw.isAutoInsert() then return end
					    nwcdraw.setPen('solid', 100)
					    nwcdraw.line(0, 0, 2, 0)
					  end,
					}
					""", StandardCharsets.UTF_8);
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final Score score = new Score("span");
			final Staff staff = new Staff();
			staff.addElement(new Clef());
			final UserObject span = new UserObject();
			span.setObjectType("Test.Span");
			span.setObjectClass(UserObjectClass.SPAN);
			span.setPosition(0);
			span.setProperty("Span", "2");
			staff.addElement(span);
			staff.addElement(noteAt(0f));
			staff.addElement(noteAt(4f));
			score.addStaff(staff);
			context.getPluginRuntime().auditStaff(staff);
			final PrintView view = new PrintViewBuilder().build(context, score, 35.0);
			final StaffEditor printStaff = view.getStaves().get(0);
			final var starts = SystemStartElements.build(List.of(printStaff), null, 1000L, 35.0, null);
			final UserObjectElement auto = starts.elementsByStaff().get(printStaff.getIndex()).stream()
					.filter(UserObjectElement.class::isInstance)
					.map(UserObjectElement.class::cast)
					.filter(UserObjectElement::isAutoInsert)
					.findFirst().orElse(null);
			assertNotNull("active Span should auto-insert into a later system", auto);
			assertEquals(1000L, auto.getStartTime());
		} finally {
			deleteRecursively(dir);
		}
	}

	private static Note noteAt(final float position) {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, position);
		return note;
	}

	private static String decoded(final String raw) {
		if (raw == null) {
			return null;
		}
		final NwctxtValue value = NwctxtValue.parse(raw);
		return value.getScalarText() == null ? raw : value.getScalarText();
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
