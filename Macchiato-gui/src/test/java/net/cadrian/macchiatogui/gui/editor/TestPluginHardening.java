package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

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
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.gui.editor.layout.ScoreLayout;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.UserObject;

public class TestPluginHardening {

	@Test
	public void manyUserObjectsCacheWidthAndLayoutPaintHeadlessly() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-plugin-bench");
		try {
			Files.writeString(dir.resolve("Bench.Count.nwcuser.lua"), """
					local calls = 0
					local function width(t)
					  calls = calls + 1
					  return 3 + calls * 0.5
					end
					local function draw(t)
					  if not nwcdraw.isDrawing() then return 0 end
					  nwcdraw.setFontClass('StaffBold')
					  nwcdraw.alignText('baseline', 'left')
					  nwcdraw.text('x')
					end
					return { spec = {}, width = width, draw = draw }
					""", StandardCharsets.UTF_8);
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();

			final Score score = new Score("bench");
			for (int s = 0; s < 2; s++) {
				final Staff staff = new Staff();
				staff.setName("S" + s);
				staff.addElement(new Clef());
				for (int i = 0; i < 60; i++) {
					final Note note = new Note();
					final Duration duration = new Duration();
					duration.setDuration(NoteDuration.QUARTER);
					note.setDuration(duration);
					note.setPosition(0, 0f);
					staff.addElement(note);
					if (i % 3 == 0) {
						final UserObject user = new UserObject();
						user.setObjectType("Bench.Count");
						user.setPosition(0);
						staff.addElement(user);
					}
				}
				staff.addElement(new Bar());
				score.addStaff(staff);
			}

			final ScoreEditor[] holder = new ScoreEditor[1];
			final long buildStart = System.nanoTime();
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("bench", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			final long buildMs = (System.nanoTime() - buildStart) / 1_000_000L;

			final double[] widthCache = new double[2];
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				int count = 0;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) instanceof final UserObjectElement element) {
						final double width = element.getPreferredWidth(false, editor.getZoom());
						assertTrue("width must be positive", width > 0);
						for (int n = 0; n < 20; n++) {
							assertEquals("getPreferredWidth must not re-enter Lua", width,
									element.getPreferredWidth(false, editor.getZoom()), 1e-9);
						}
						count++;
					}
				}
				assertEquals("expected 20 user objects on the first staff", 20, count);
				widthCache[0] = staff.getElementsCount();
				// Repeated layout solves use cached widths and keep element positions stable.
				final double before = staff.getElement(staff.getElementsCount() - 1).getPosition();
				for (int i = 0; i < 5; i++) {
					final ScoreLayout layout = new ScoreLayout(editor, (ScoreEditorBarsHeader) editor.getBarsHeader(),
							(ScoreEditorStavesHeader) editor.getStavesHeader(), editor.getStaves(), false,
							editor.getZoom());
					layout.solve(0, 0);
					layout.setSizes(0, 0);
				}
				assertEquals(before, staff.getElement(staff.getElementsCount() - 1).getPosition(), 1e-9);
				widthCache[1] = before;
			});

			final BufferedImage image = new BufferedImage(1200, 700, BufferedImage.TYPE_INT_RGB);
			final long paintStart = System.nanoTime();
			SwingUtilities.invokeAndWait(() -> {
				final Graphics2D g2 = image.createGraphics();
				try {
					editor.setSize(1200, 700);
					editor.paint(g2);
				} finally {
					g2.dispose();
				}
			});
			final long paintMs = (System.nanoTime() - paintStart) / 1_000_000L;
			System.out.printf("plugin benchmark: build+layout=%dms paint=%dms userObjects=%d%n", buildMs, paintMs,
					(int) widthCache[0]);
			assertTrue("headless paint must complete", paintMs >= 0);
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void timedOutPluginIsIsolatedAndCachedPerElementBuild() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-plugin-timeout");
		try {
			Files.writeString(dir.resolve("Slow.Loop.nwcuser.lua"), """
					local function hang(t) while true do end end
					return { spec = {}, width = hang, draw = hang }
					""", StandardCharsets.UTF_8);
			Files.writeString(dir.resolve("Broken.Draw.nwcuser.lua"), """
					return {
					  spec = {},
					  width = function(t) return 2 end,
					  draw = function(t) error('intentional plugin error') end,
					}
					""", StandardCharsets.UTF_8);
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginTimeoutMs(100);
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final Score score = new Score("timeout");
			final Staff staff = new Staff();
			staff.setName("S");
			staff.addElement(new Clef());
			final UserObject slow = new UserObject();
			slow.setObjectType("Slow.Loop");
			slow.setPosition(0);
			staff.addElement(slow);
			final UserObject broken = new UserObject();
			broken.setObjectType("Broken.Draw");
			broken.setPosition(0);
			staff.addElement(broken);
			final Note note = new Note();
			final Duration duration = new Duration();
			duration.setDuration(NoteDuration.QUARTER);
			note.setDuration(duration);
			note.setPosition(0, 0f);
			staff.addElement(note);
			staff.addElement(new Bar());
			score.addStaff(staff);

			final long start = System.nanoTime();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("timeout", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			final long layoutMs = (System.nanoTime() - start) / 1_000_000L;
			assertTrue("timeout must bound layout (took " + layoutMs + "ms)", layoutMs < 3000);

			final BufferedImage image = new BufferedImage(500, 300, BufferedImage.TYPE_INT_RGB);
			final long drawStart = System.nanoTime();
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor viewStaff = editor.getStaves().get(0);
				for (int i = 0; i < viewStaff.getElementsCount(); i++) {
					if (viewStaff.getElement(i) instanceof final UserObjectElement element) {
						for (int n = 0; n < 3; n++) {
							final Graphics2D g2 = image.createGraphics();
							try {
								element.draw(g2, 100, 150, false, editor.getZoom(), new ScoreDrawContext());
							} finally {
								g2.dispose();
							}
						}
					}
				}
			});
			final long drawMs = (System.nanoTime() - drawStart) / 1_000_000L;
			assertTrue("timed-out plugin must be cached instead of re-entering Lua (draw took " + drawMs + "ms)",
					drawMs < 300);
			assertNotNull(editor.getStaves().get(0));
		} finally {
			deleteRecursively(dir);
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
