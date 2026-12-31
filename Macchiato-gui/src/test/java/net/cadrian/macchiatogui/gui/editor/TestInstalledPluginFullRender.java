/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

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
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.gui.print.PrintView;
import net.cadrian.macchiatogui.gui.print.PrintViewBuilder;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.parser.NwctxtWriter;
import net.cadrian.macchiatogui.script.plugin.PluginSpecField;

/**
 * Loads, audits, measures and renders every installed NWC object plugin with
 * spec defaults, collecting bridge/plugin failures through the logger.
 */
public class TestInstalledPluginFullRender {

	@Test
	public void allInstalledPluginsExecuteEditAndPrintWithoutHostErrors() throws Exception {
		final Path plugins = Paths.get(System.getProperty("user.home"),
				".wine/drive_c/users/Public/Application Data/Noteworthy Software/nwc2/UserPlugins");
		Assume.assumeTrue("NWC Wine UserPlugins not installed", Files.isDirectory(plugins));
		final List<String> types = new ArrayList<>();
		try (Stream<Path> stream = Files.list(plugins)) {
			stream.filter(Files::isRegularFile)
					.map(p -> p.getFileName().toString())
					.filter(n -> n.endsWith(".nwcuser.lua"))
					.map(n -> n.substring(0, n.length() - ".nwcuser.lua".length()))
					.sorted()
					.forEach(types::add);
		}
		Assume.assumeFalse("no installed NWC plugins", types.isEmpty());

		final Logger logger = (Logger) LoggerFactory.getLogger("net.cadrian.macchiatogui.script.plugin");
		final ListAppender<ILoggingEvent> appender = new ListAppender<>();
		appender.start();
		logger.addAppender(appender);
		final List<String> failures = new ArrayList<>();
		try {
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(plugins));
			context.getPluginCatalog().refresh();
			for (final String type : types) {
				appender.list.clear();
				final Score score = buildScore(context, type);
				final Staff staff = score.getStaff(0);
				final UserObject user = (UserObject) staff.getElement(3);
				context.getPluginRuntime().auditStaff(staff);
				SwingUtilities.invokeAndWait(() -> {
					final PrintView printView = new PrintViewBuilder().build(context, score, 35.0);
					final StaffEditor printStaff = printView.getStaves().get(0);
					for (int i = 0; i < printStaff.getElementsCount(); i++) {
						if (printStaff.getElement(i) instanceof final UserObjectElement element
								&& element.getModelElement() == user) {
							element.getPreferredWidth(true, 35.0);
							paint(element, true, 35.0);
						}
					}
				});
				final ScoreEditor[] holder = new ScoreEditor[1];
				SwingUtilities.invokeAndWait(
						() -> holder[0] = new ScoreEditor("plugin-" + type, score, context, null, null, null));
				final ScoreEditor editor = holder[0];
				editor.awaitLayout();
				SwingUtilities.invokeAndWait(() -> {
					final StaffEditor viewStaff = editor.getStaves().get(0);
					for (int i = 0; i < viewStaff.getElementsCount(); i++) {
						if (viewStaff.getElement(i) instanceof final UserObjectElement element
								&& element.getModelElement() == user) {
							element.getPreferredWidth(false, editor.getZoom());
							paint(element, false, editor.getZoom());
						}
					}
				});
				for (final ILoggingEvent event : appender.list) {
					if (event.getLevel().isGreaterOrEqual(Level.WARN)
							&& event.getFormattedMessage().startsWith("Plugin ")) {
						failures.add(type + ": " + event.getFormattedMessage());
					}
				}
			}
		} finally {
			logger.detachAppender(appender);
		}
		assertTrue("Plugin host failures:\n" + String.join("\n", failures), failures.isEmpty());
	}

	private static Score buildScore(final ApplicationContext context, final String type) {
		final Score score = new Score("plugin-" + type);
		final Staff staff = new Staff();
		staff.getProperties().setBoundaryTop(10);
		staff.getProperties().setBoundaryBottom(10);
		staff.addElement(new Clef());
		staff.addElement(new TimeSignature());
		staff.addElement(new KeySignature());
		final UserObject user = new UserObject();
		user.setObjectType(type);
		user.setProperty("Class", "Standard");
		user.setPosition(8);
		for (final PluginSpecField field : context.getPluginRuntime().getSpec(user)) {
			final LuaValue def = field.defaultValue();
			if (def == null || def.isnil()) {
				continue;
			}
			if (user.getProperty(field.id()) != null) {
				continue;
			}
			user.setProperty(field.id(), encode(field, def));
		}
		staff.addElement(user);
		for (int i = 0; i < 4; i++) {
			staff.addElement(note(i % 2 == 0 ? 0f : 2f));
		}
		staff.addElement(new Bar());
		for (int i = 0; i < 4; i++) {
			staff.addElement(note(i % 2 == 0 ? 1f : -1f));
		}
		staff.addElement(new Bar());
		score.addStaff(staff);
		return score;
	}

	private static String encode(final PluginSpecField field, final LuaValue value) {
		return switch (field.type()) {
		case "bool" -> value.toboolean() ? "Y" : "N";
		case "int" -> Integer.toString(value.toint());
		case "float" -> {
			final double d = value.todouble();
			yield d == Math.rint(d) ? Long.toString((long) d) : Double.toString(d);
		}
		case "enum" -> value.tojstring();
		default -> NwctxtWriter.encodeString(value.tojstring());
		};
	}

	private static Note note(final float position) {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, position);
		return note;
	}

	private static void paint(final UserObjectElement element, final boolean print, final double zoom) {
		final BufferedImage image = new BufferedImage(1200, 600, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, image.getWidth(), image.getHeight());
			element.draw(g2, 200, 300, print, zoom, new ScoreDrawContext());
		} finally {
			g2.dispose();
		}
	}
}
