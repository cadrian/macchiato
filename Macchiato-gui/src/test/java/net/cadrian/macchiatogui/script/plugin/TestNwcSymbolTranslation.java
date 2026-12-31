/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.plugin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import javax.swing.Action;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.editor.ScoreFonts;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestNwcSymbolTranslation {

	@Test
	public void translatesLegacySymbolsToSMuFL() {
		assertEquals("\uE567", NwcSymbolMap.translate("&"));
		assertEquals("\uE650", NwcSymbolMap.translate("u"));
		assertEquals("\uE655", NwcSymbolMap.translate("v"));
		assertEquals("\uE650\uE655", NwcSymbolMap.translate("\uF075\uF076"));
		assertEquals("\uE1D3\uE1D5\uE1D7", NwcSymbolMap.translate("FGH"));
		assertEquals("\uE0CA\uE0CB\uE0CC\uE0CD", NwcSymbolMap.translate("\uF092\uF093\uF09E\uF09F"));
		assertEquals("  ", NwcSymbolMap.translate("  "));
		assertTrue(NwcSymbolMap.isSymbolFontClass("StaffSymbols"));
		assertTrue(NwcSymbolMap.isSymbolFontClass("StaffCueSymbols"));
		assertFalse(NwcSymbolMap.isSymbolFontClass("StaffBold"));
	}

	@Test
	public void staffSymbolsResolveToBundledBravuraWithCueSize() {
		final ScoreFonts fonts = new ScoreFonts(new Score("x").getProperties().getPageSetup());
		final Font symbols = fonts.getFont("StaffSymbols", 1.0, 35.0);
		final Font cue = fonts.getFont("StaffCueSymbols", 1.0, 35.0);
		assertTrue("Ped glyph must be available in Bravura", symbols.canDisplay('\uE650'));
		assertTrue("Pedal release glyph must be available in Bravura", symbols.canDisplay('\uE655'));
		assertTrue("whole-notehead glyph must be available in Bravura", symbols.canDisplay('\uE0A2'));
		assertTrue("noteHalfUp glyph must be available in Bravura", symbols.canDisplay('\uE1D3'));
		assertTrue("StaffCueSymbols must be smaller than StaffSymbols", cue.getSize2D() < symbols.getSize2D());
	}

	@Test
	public void nwcCompatiblePluginSymbolsRenderTranslatedOnlyWhenCompatible() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-nwc-symbol-plugin");
		final Path plugin = dir.resolve("PedTest.nw.nwcuser.lua");
		final Path scoreFile = Files.createTempFile("macchiato-nwc-symbol-score", ".nwctxt");
		try {
			Files.writeString(plugin, "local userObjTypeName = ...\n"
					+ "local function draw(t)\n"
					+ "  nwcdraw.setFontClass('StaffSymbols')\n"
					+ "  local w = nwcdraw.calcTextSize('\uF075')\n"
					+ "  if not nwcdraw.isDrawing() then return w end\n"
					+ "  nwcdraw.alignText('bottom','left')\n"
					+ "  nwcdraw.moveTo(-nwcdraw.width())\n"
					+ "  nwcdraw.text('\uF075')\n"
					+ "  nwcdraw.moveTo(-nwcdraw.width())\n"
					+ "  return\n"
					+ "end\n"
					+ "return { spec = {}, width = draw, draw = draw }\n", StandardCharsets.UTF_8);
			Files.writeString(scoreFile, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:20|BoundaryBottom:40|Lines:5\n"
					+ "|Clef|Type:Treble\n"
					+ "|User|PedTest.nw|Pos:-8\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|Bar\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(scoreFile.toString()).read();
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("symbols", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			final BufferedImage translated = new BufferedImage(400, 400, BufferedImage.TYPE_INT_RGB);
			final BufferedImage untranslated = new BufferedImage(400, 400, BufferedImage.TYPE_INT_RGB);
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				UserObjectElement element = null;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) instanceof final UserObjectElement candidate) {
						element = candidate;
						break;
					}
				}
				assertTrue("expected a user object element", element != null);
				final double drawX = 100.0;
				final double drawY = 200.0;
				render(element, editor, translated, drawX, drawY);
				final int[] bounds = inkBounds(translated);
				assertTrue("translated Ped glyph should draw ink", bounds[4] > 0);
				final double expectedY = drawY - EditorUtils.getPosition(element.getModelElement().getPosition(),
						staff.getMusicFont(), editor.getZoom());
				assertEquals("Pedal bottom must follow the object's Pos", expectedY, bounds[3], 2.5);
				final double reservedPx = element.getPreferredWidth(false, editor.getZoom());
				assertTrue("reserved width must be available to the plugin", reservedPx > 0);
				assertEquals("Pedal text must fit in the reserved width ending at the anchor",
						drawX, Math.max(drawX, bounds[0]), 2.5);
				assertTrue("Pedal text must not exceed the reserved width", bounds[2] <= drawX + reservedPx + 2.5);
				// Ctrl+Shift+Up/Down moves the selected plugin's Pos property.
				int userViewIndex = -1;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) == element) {
						userViewIndex = i;
						break;
					}
				}
				assertTrue(userViewIndex > 0);
				staff.restoreSelection(userViewIndex, userViewIndex);
				final UserObject user = (UserObject) score.getStaff(0).getElement(1);
				final float initialPos = user.getPosition();
				assertTrue(editor.moveSelectionUp() != null);
				assertEquals(initialPos + 1f, user.getPosition(), 0f);
				assertTrue(editor.moveSelectionDown() != null);
				assertEquals(initialPos, user.getPosition(), 0f);
				context.getPluginCatalog().setNwc275Compatible("PedTest.nw", false);
				render(element, editor, untranslated, drawX, drawY);
			});
			assertTrue("translated Ped glyph should draw ink", ink(translated) > 0);
			assertNotEquals("incompatible plugins must not get symbol translation",
					Arrays.hashCode(pixels(translated)), Arrays.hashCode(pixels(untranslated)));
		} finally {
			Files.deleteIfExists(plugin);
			Files.deleteIfExists(scoreFile);
			Files.deleteIfExists(dir);
		}
	}

	@Test
	public void ctrlShiftUpDownMovesPluginVisualPositionWithoutStaffShift() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-plugin-move");
		final Path plugin = dir.resolve("MoveTest.nw.nwcuser.lua");
		final Path scoreFile = Files.createTempFile("macchiato-plugin-move-score", ".nwctxt");
		try {
			Files.writeString(plugin, "local function draw(t)\n"
					+ "  nwcdraw.setFontClass('StaffSymbols')\n"
					+ "  local w = nwcdraw.calcTextSize('\\uF075')\n"
					+ "  if not nwcdraw.isDrawing() then return w end\n"
					+ "  nwcdraw.alignText('bottom','left')\n"
					+ "  nwcdraw.moveTo(-nwcdraw.width())\n"
					+ "  nwcdraw.text('\\uF075')\n"
					+ "end\n"
					+ "return { spec = {}, width = draw, draw = draw }\n", StandardCharsets.UTF_8);
			Files.writeString(scoreFile, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:20|BoundaryBottom:40|Lines:5\n"
					+ "|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|User|MoveTest.nw|Pos:-8|Width:Y\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|Bar\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(scoreFile.toString()).read();
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("move", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			final double[] before = new double[3];
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				UserObject user = null;
				for (int i = 0; i < score.getStaff(0).getElementsCount(); i++) {
					if (score.getStaff(0).getElement(i) instanceof final UserObject userObject) {
						user = userObject;
					}
				}
				assertNotNull(user);
				final UserObject selectedUser = user;
				before[0] = staff.getY();
				before[1] = staff.getElementOriginY()
						- EditorUtils.getPosition(selectedUser.getPosition(), staff.getMusicFont(), editor.getZoom());
				int userIndex = -1;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) instanceof UserObjectElement) {
						userIndex = i;
						break;
					}
				}
				assertTrue(userIndex > 0);
				staff.restoreSelection(userIndex, userIndex);
				final Object key = editor.getInputMap(javax.swing.JComponent.WHEN_FOCUSED)
						.get(KeyStroke.getKeyStroke(KeyEvent.VK_UP,
								InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
				assertNotNull("Ctrl+Shift+Up must be bound", key);
				final Action action = editor.getActionMap().get(key);
				assertNotNull(action);
				action.actionPerformed(new ActionEvent(editor, ActionEvent.ACTION_PERFORMED, "move-up"));
				assertEquals(-7f, selectedUser.getPosition(), 0f);
			});
			editor.awaitLayout();
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				UserObject user = null;
				for (int i = 0; i < score.getStaff(0).getElementsCount(); i++) {
					if (score.getStaff(0).getElement(i) instanceof final UserObject userObject) {
						user = userObject;
					}
				}
				assertNotNull(user);
				assertEquals("staff must not shift to cancel plugin Pos movement", before[0], staff.getY(), 0.01);
				final double afterY = staff.getElementOriginY()
						- EditorUtils.getPosition(user.getPosition(), staff.getMusicFont(), editor.getZoom());
				final double expectedShift = EditorUtils.getPosition(1, staff.getMusicFont(), editor.getZoom());
				assertEquals("plugin text must move up by one staff position", before[1] - expectedShift, afterY,
						0.01);
				assertFalse(editor.isLayoutPending());
			});
		} finally {
			Files.deleteIfExists(plugin);
			Files.deleteIfExists(scoreFile);
			Files.deleteIfExists(dir);
		}
	}

	@Test
	public void standardPluginShowsTearDropAnchorOnlyInEditMode() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-anchor-plugin");
		final Path plugin = dir.resolve("AnchorTest.nw.nwcuser.lua");
		final Path scoreFile = Files.createTempFile("macchiato-anchor-score", ".nwctxt");
		try {
			Files.writeString(plugin, "local function draw(t)\n"
					+ "  nwcdraw.setFontClass('StaffSymbols')\n"
					+ "  local w = nwcdraw.calcTextSize('\\uF075')\n"
					+ "  if not nwcdraw.isDrawing() then return 0 end\n"
					+ "  nwcdraw.alignText('bottom','left')\n"
					+ "  nwcdraw.text('\\uF075')\n"
					+ "end\n"
					+ "return { spec = {}, width = draw, draw = draw }\n", StandardCharsets.UTF_8);
			Files.writeString(scoreFile, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:20|BoundaryBottom:40|Lines:5\n"
					+ "|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|User|AnchorTest.nw|Pos:-8\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|Bar\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(scoreFile.toString()).read();
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("anchor", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			final BufferedImage editImage = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
			final BufferedImage viewerImage = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				UserObjectElement element = null;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) instanceof final UserObjectElement candidate) {
						element = candidate;
						break;
					}
				}
				assertNotNull(element);
				assertTrue("edit mode reserves an anchor slot for zero-width Standard plugins",
						element.getPreferredWidth(false, editor.getZoom()) > 0);
				assertEquals("viewer mode must not reserve anchor width",
						0.0, element.getPreferredWidth(true, editor.getZoom()), 0.001);
				final double drawX = 100;
				final double drawY = 200;
				render(element, editor, editImage, drawX, drawY, false);
				render(element, editor, viewerImage, drawX, drawY, true);
				final double anchorY = drawY - EditorUtils.getPosition(element.getModelElement().getPosition(),
						staff.getMusicFont(), editor.getZoom());
				assertTrue("edit mode must draw the tear-drop anchor below the plugin anchor",
						inkBelow(editImage, anchorY + 1.5, anchorY + 12) > 0);
				assertEquals("viewer mode must not draw the anchor",
						0, inkBelow(viewerImage, anchorY + 1.5, anchorY + 12));
			});
		} finally {
			Files.deleteIfExists(plugin);
			Files.deleteIfExists(scoreFile);
			Files.deleteIfExists(dir);
		}
	}

	@Test
	public void widthPreservedPluginShowsDashedAnchorLineOnlyInEditMode() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-dash-plugin");
		final Path plugin = dir.resolve("DashTest.nw.nwcuser.lua");
		final Path scoreFile = Files.createTempFile("macchiato-dash-score", ".nwctxt");
		try {
			Files.writeString(plugin, "local function draw(t)\n"
					+ "  nwcdraw.setFontClass('StaffSymbols')\n"
					+ "  local w = nwcdraw.calcTextSize('\\uF075')\n"
					+ "  if not nwcdraw.isDrawing() then return w end\n"
					+ "  nwcdraw.alignText('bottom','left')\n"
					+ "  nwcdraw.moveTo(-nwcdraw.width(), 4)\n"
					+ "  nwcdraw.text('\\uF075')\n"
					+ "end\n"
					+ "return { spec = {}, width = draw, draw = draw }\n", StandardCharsets.UTF_8);
			Files.writeString(scoreFile, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:20|BoundaryBottom:40|Lines:5\n"
					+ "|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|User|DashTest.nw|Pos:-8\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|Bar\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(scoreFile.toString()).read();
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("dash", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			final BufferedImage editImage = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
			final BufferedImage viewerImage = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				UserObjectElement element = null;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) instanceof final UserObjectElement candidate) {
						element = candidate;
						break;
					}
				}
				assertNotNull(element);
				final double widthPx = element.getPreferredWidth(false, editor.getZoom());
				assertTrue(widthPx > 0);
				final double drawX = 100;
				final double drawY = 200;
				final double anchorY = drawY - EditorUtils.getPosition(element.getModelElement().getPosition(),
						staff.getMusicFont(), editor.getZoom());
				render(element, editor, editImage, drawX, drawY, false);
				render(element, editor, viewerImage, drawX, drawY, true);
				final int editLineInk = inkInRect(editImage, drawX + 1, anchorY - 2.5, drawX + widthPx - 1,
						anchorY + 1.5);
				assertTrue("edit mode must draw the dashed width anchor line", editLineInk > 0);
				assertEquals("viewer mode must not draw the dashed width anchor line", 0,
						inkInRect(viewerImage, drawX + 1, anchorY - 2.5, drawX + widthPx - 1, anchorY + 1.5));
				assertTrue("edit mode must draw the tear-drop anchor at the right edge",
						inkBelow(editImage, anchorY + 1.5, anchorY + 12) > 0);
				assertEquals("viewer mode must not draw the anchor", 0,
						inkBelow(viewerImage, anchorY + 1.5, anchorY + 12));
			});
		} finally {
			Files.deleteIfExists(plugin);
			Files.deleteIfExists(scoreFile);
			Files.deleteIfExists(dir);
		}
	}

	@Test
	public void builtInPreserveWidthEnablesPluginWidthForWidthProperty() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-wide-plugin");
		final Path plugin = dir.resolve("WideTest.nw.nwcuser.lua");
		final Path scoreFile = Files.createTempFile("macchiato-wide-score", ".nwctxt");
		try {
			Files.writeString(plugin, "local spec = {\n"
					+ "  { id='Width', label='Width', type='bool', default=false },\n"
					+ "  { id='CustomWidth', label='Preserve Width', type='bool', default=false },\n"
					+ "}\n"
					+ "local function draw(t)\n"
					+ "  nwcdraw.setFontClass('StaffSymbols')\n"
					+ "  local w = nwcdraw.calcTextSize('\\uF075')\n"
					+ "  if not nwcdraw.isDrawing() then return (t.Width and t.CustomWidth and t.Wide) and w or 0 end\n"
					+ "  nwcdraw.alignText('bottom','left')\n"
					+ "  nwcdraw.moveTo(-nwcdraw.width())\n"
					+ "  nwcdraw.text('\\uF075')\n"
					+ "end\n"
					+ "return { spec = spec, width = draw, draw = draw }\n", StandardCharsets.UTF_8);
			Files.writeString(scoreFile, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:20|BoundaryBottom:40|Lines:5\n"
					+ "|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|User|WideTest.nw|Pos:-8|Wide:Y\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|Bar\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(scoreFile.toString()).read();
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("wide", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				UserObjectElement element = null;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) instanceof final UserObjectElement candidate) {
						element = candidate;
						break;
					}
				}
				assertNotNull(element);
				assertTrue("built-in Preserve Width must enable plugin width",
						element.getReservedWidthUnits() > 0);
				assertTrue("plugin width must be larger than the anchor slot",
						element.getPreferredWidth(false, editor.getZoom()) > 10.0);
			});
		} finally {
			Files.deleteIfExists(plugin);
			Files.deleteIfExists(scoreFile);
			Files.deleteIfExists(dir);
		}
	}

	@Test
	public void pluginObjPropVisibilityReturnsDefaultForUnsetVisibility() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-vis-plugin");
		final Path plugin = dir.resolve("VisTest.nw.nwcuser.lua");
		final Path scoreFile = Files.createTempFile("macchiato-vis-score", ".nwctxt");
		try {
			Files.writeString(plugin, "local function draw(t)\n"
					+ "  if not nwcdraw.isDrawing() then return 1 end\n"
					+ "  if nwc.ntnidx:objProp('Visibility') == 'Default' then\n"
					+ "    nwcdraw.setPen('solid', 300)\n"
					+ "    nwcdraw.line(0, 0, 1, 0)\n"
					+ "  end\n"
					+ "end\n"
					+ "return { spec = {}, width = draw, draw = draw }\n", StandardCharsets.UTF_8);
			Files.writeString(scoreFile, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:20|BoundaryBottom:40|Lines:5\n"
					+ "|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|User|VisTest.nw|Pos:-8\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|Bar\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(scoreFile.toString()).read();
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("vis", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			final BufferedImage image = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				UserObjectElement element = null;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) instanceof final UserObjectElement candidate) {
						element = candidate;
						break;
					}
				}
				assertNotNull(element);
				render(element, editor, image, 100, 200, true);
			});
			assertTrue("objProp('Visibility') must not fail for unset visibility", ink(image) > 0);
		} finally {
			Files.deleteIfExists(plugin);
			Files.deleteIfExists(scoreFile);
			Files.deleteIfExists(dir);
		}
	}

	@Test
	public void staffSigPluginDrawsAnchorVerticalLabelAndPedalLine() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-pedalline-plugin");
		final Path plugin = dir.resolve("PedalLine.fso.nwcuser.lua");
		final Path scoreFile = Files.createTempFile("macchiato-pedalline-score", ".nwctxt");
		try {
			Files.writeString(plugin, "local userObjTypeName = ...\n"
					+ "local function width(t)\n"
					+ "  local w = nwc.toolbox.drawStaffSigLabel(userObjSigName)\n"
					+ "  if not nwcdraw.isDrawing() then return w end\n"
					+ "end\n"
					+ "local function draw(t)\n"
					+ "  local w = nwc.toolbox.drawStaffSigLabel(userObjSigName)\n"
					+ "  if not nwcdraw.isDrawing() then return w end\n"
					+ "  local idx = nwc.ntnidx\n"
					+ "  if idx:find('next','objType','SustainPedal') and idx:objProp('Status') == 'Down' then\n"
					+ "    local x = idx:indexOffset()\n"
					+ "    nwcdraw.line(x, 0, x + 2, 0)\n"
					+ "  end\n"
					+ "end\n"
					+ "return { spec = {}, create = function(t) t.Class = 'StaffSig' end, width = width, draw = draw }\n",
					StandardCharsets.UTF_8);
			Files.writeString(scoreFile, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:20|BoundaryBottom:40|Lines:5\n"
					+ "|User|PedalLine.fso|Pos:-14|Class:StaffSig\n"
					+ "|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|SustainPedal|Pos:-10\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|SustainPedal|Status:Released|Pos:-10\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|Bar\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(scoreFile.toString()).read();
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("pedalline", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			final BufferedImage image = new BufferedImage(400, 400, BufferedImage.TYPE_INT_RGB);
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				UserObjectElement element = null;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) instanceof final UserObjectElement candidate) {
						element = candidate;
						break;
					}
				}
				assertNotNull(element);
				final double widthPx = element.getPreferredWidth(false, editor.getZoom());
				assertTrue("StaffSig label must reserve a non-trivial width", widthPx > 10.0);
				final double drawX = 100;
				final double drawY = staff.getElementOriginY();
				render(element, editor, image, drawX, drawY, false);
				final double anchorY = drawY - EditorUtils.getPosition(element.getModelElement().getPosition(),
						staff.getMusicFont(), editor.getZoom());
				final double centerY = staff.getStaffCenterY();
				assertTrue("StaffSig must draw a vertical label above the anchor",
						inkInRect(image, drawX + 1, centerY - 40, drawX + widthPx - 1, centerY + 40) > 0);
				assertTrue("StaffSig must draw the dashed width anchor line",
						inkInRect(image, drawX + 1, anchorY - 2.5, drawX + widthPx - 1, anchorY + 1.5) > 0);
				assertTrue("StaffSig plugin must draw the pedal line",
						inkInRect(image, drawX + widthPx + 8, anchorY - 3, drawX + widthPx + 180,
								anchorY + 4) > 0);
				assertTrue("StaffSig must draw its tear-drop anchor",
						inkBelow(image, anchorY + 1.5, anchorY + 12) > 0);
			});
		} finally {
			Files.deleteIfExists(plugin);
			Files.deleteIfExists(scoreFile);
			Files.deleteIfExists(dir);
		}
	}

	private static void render(final UserObjectElement element, final ScoreEditor editor,
			final BufferedImage image, final double x, final double y) {
		render(element, editor, image, x, y, true);
	}

	private static void render(final UserObjectElement element, final ScoreEditor editor,
			final BufferedImage image, final double x, final double y, final boolean viewerMode) {
		final Graphics2D g2 = image.createGraphics();
		try {
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, image.getWidth(), image.getHeight());
			element.draw(g2, x, y, viewerMode, editor.getZoom(), new ScoreDrawContext());
		} finally {
			g2.dispose();
		}
	}

	private static int inkInRect(final BufferedImage image, final double minX, final double minY,
			final double maxX, final double maxY) {
		int count = 0;
		for (int y = Math.max(0, (int) Math.floor(minY)); y <= Math.min(image.getHeight() - 1,
				(int) Math.ceil(maxY)); y++) {
			for (int x = Math.max(0, (int) Math.floor(minX)); x <= Math.min(image.getWidth() - 1,
					(int) Math.ceil(maxX)); x++) {
				if (image.getRGB(x, y) != Color.WHITE.getRGB()) {
					count++;
				}
			}
		}
		return count;
	}

	private static int inkBelow(final BufferedImage image, final double minY, final double maxY) {
		int count = 0;
		for (int y = (int) Math.floor(minY); y <= (int) Math.ceil(maxY) && y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if (y >= 0 && image.getRGB(x, y) != Color.WHITE.getRGB()) {
					count++;
				}
			}
		}
		return count;
	}

	private static int[] inkBounds(final BufferedImage image) {
		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if (image.getRGB(x, y) != Color.WHITE.getRGB()) {
					minX = Math.min(minX, x);
					minY = Math.min(minY, y);
					maxX = Math.max(maxX, x);
					maxY = Math.max(maxY, y);
					count++;
				}
			}
		}
		return new int[] { minX, minY, maxX, maxY, count };
	}

	private static int[] pixels(final BufferedImage image) {
		return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
	}

	private static int ink(final BufferedImage image) {
		int count = 0;
		for (final int rgb : pixels(image)) {
			if (rgb != Color.WHITE.getRGB()) {
				count++;
			}
		}
		return count;
	}
}
