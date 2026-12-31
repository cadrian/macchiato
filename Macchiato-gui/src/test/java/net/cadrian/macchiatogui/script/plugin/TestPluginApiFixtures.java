/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.plugin;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Assume;
import org.junit.Test;
import org.luaj.vm2.LuaValue;
import org.slf4j.LoggerFactory;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;
import net.cadrian.macchiatogui.script.LuaRuntime;
import net.cadrian.macchiatogui.script.LuaScript;
import net.cadrian.macchiatogui.script.LuaSession;
import net.cadrian.macchiatogui.script.host.ScriptHosts;

public class TestPluginApiFixtures {

	@Test
	public void xyAnalyzerDemoGeometryScriptRunsWithoutHostErrors() throws Exception {
		final Path fixture = Path.of(TestPluginApiFixtures.class.getResource("/nwc/xyAnalyzer.demo.nwctxt").toURI());
		final Path folder = fixture.getParent();
		final Path scriptPath = folder.resolve("xyAnalyzer.demo.nwcuser.lua");
		Assume.assumeTrue("xyAnalyzer demo script fixture missing", Files.isRegularFile(scriptPath));
		final PluginApiAudit.Result audit = PluginApiAudit.audit(Files.readString(scriptPath));
		assertTrue("xyAnalyzer demo API audit: " + audit.issues(), audit.compatible());
		// The geometry fixture includes Spacer lines, which are outside the model
		// parser used by this focused plugin test; strip only those layout hints.
		final Path stripped = Files.createTempFile("xyAnalyzer", ".nwctxt");
		final Score score;
		try {
			final List<String> lines = Files.readAllLines(fixture).stream()
					.filter(line -> !line.startsWith("|Spacer|")).toList();
			Files.write(stripped, lines);
			score = new NwcModelBuilder(stripped.toString()).read();
		} finally {
			Files.deleteIfExists(stripped);
		}
		final ApplicationContext context = new ApplicationContext();
		context.getOptions().setPluginFolders(List.of(folder));
		context.getPluginCatalog().refresh();
		assertNotNull(context.getPluginCatalog().getDescriptor("xyAnalyzer.demo"));
		assertTrue(context.getPluginCatalog().isEnabled("xyAnalyzer.demo"));

		final Logger logger = (Logger) LoggerFactory.getLogger("net.cadrian.macchiatogui.script.plugin");
		final ListAppender<ILoggingEvent> appender = new ListAppender<>();
		appender.start();
		logger.addAppender(appender);
		final List<String> failures = new ArrayList<>();
		try {
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("xy", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			SwingUtilities.invokeAndWait(() -> {
				for (final StaffEditor staff : editor.getStaves()) {
					for (int i = 0; i < staff.getElementsCount(); i++) {
						if (staff.getElement(i) instanceof final UserObjectElement element) {
							assertTrue(element.getPreferredWidth(false, editor.getZoom()) >= 0);
							final BufferedImage image = new BufferedImage(600, 400, BufferedImage.TYPE_INT_RGB);
							final Graphics2D g2 = image.createGraphics();
							try {
								g2.setColor(Color.WHITE);
								g2.fillRect(0, 0, 600, 400);
								element.draw(g2, 200, 200, false, editor.getZoom(), new ScoreDrawContext());
							} finally {
								g2.dispose();
							}
						}
					}
				}
			});
			for (final ILoggingEvent event : appender.list) {
				if (event.getLevel().isGreaterOrEqual(Level.WARN)
						&& event.getFormattedMessage().startsWith("Plugin ")) {
					failures.add(event.getFormattedMessage());
				}
			}
		} finally {
			logger.detachAppender(appender);
		}
		assertTrue("Plugin host failures:\n" + String.join("\n", failures), failures.isEmpty());
	}

	@Test
	public void legacyMacchiatoFormulaPluginCompilesAndLoads() throws Exception {
		Path scriptFile = Path.of("..", "Macchiato", "src", "nwc2", "MacchiatoFormula.nw.nwcuser.lua");
		if (!Files.isRegularFile(scriptFile)) {
			scriptFile = Path.of("Macchiato", "src", "nwc2", "MacchiatoFormula.nw.nwcuser.lua");
		}
		Assume.assumeTrue("legacy MacchiatoFormula plugin not found", Files.isRegularFile(scriptFile));
		final LuaRuntime runtime = new LuaRuntime(1000);
		final LuaScript script = runtime.compileFile(scriptFile);
		final LuaSession session = runtime.newSession(ScriptHosts.standard());
		final LuaValue result = session.execute(script, LuaValue.valueOf("MacchiatoFormula.nw"));
		assertTrue("legacy plugin did not return an event table", result.istable());
		assertTrue(result.get("draw").isfunction());
		assertTrue(result.get("spec").istable());
	}

}
