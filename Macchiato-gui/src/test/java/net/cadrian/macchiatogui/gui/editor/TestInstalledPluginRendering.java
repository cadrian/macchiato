/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertNotNull;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Assume;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestInstalledPluginRendering {

	@Test
	public void representativeInstalledPluginsRenderWithoutHostCrash() throws Exception {
		final Path plugins = Paths.get(System.getProperty("user.home"),
				".wine/drive_c/users/Public/Application Data/Noteworthy Software/nwc2/UserPlugins");
		Assume.assumeTrue("NWC Wine UserPlugins not installed", Files.isDirectory(plugins));
		final String[] names = { "BarCounter.nw", "BarLabel.ms", "Breve.hmm", "Acciaccatura.ms", "CueHeads.ms",
				"Glissando.ms" };
		for (final String name : names) {
			Assume.assumeTrue("missing plugin " + name, Files.isRegularFile(plugins.resolve(name + ".nwcuser.lua")));
		}
		final Path file = Files.createTempFile("macchiato-installed-render", ".nwctxt");
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|Clef|Type:Treble\n"
					+ "|TimeSig|Signature:4/4\n"
					+ "|User|BarCounter.nw|Pos:7\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|User|BarLabel.ms|Pos:0\n"
					+ "|User|Breve.hmm|Pos:0\n"
					+ "|Note|Dur:Whole|Pos:0|Opts:Notehead=Blank\n"
					+ "|Note|Dur:Whole|Pos:0|Opts:Notehead=Blank\n"
					+ "|User|Acciaccatura.ms|Pos:0\n"
					+ "|User|CueHeads.ms|Pos:0\n"
					+ "|Chord|Dur:4th|Pos:0,4|Opts:Notehead=Blank\n"
					+ "|User|Glissando.ms|Pos:0\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|Note|Dur:4th|Pos:4\n"
					+ "|Bar\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(file.toString()).read();
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(plugins));
			context.getPluginCatalog().refresh();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("test", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				int count = 0;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) instanceof final UserObjectElement element) {
						count++;
						assertNotNull(element.getModelElement());
						final BufferedImage image = new BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB);
						final Graphics2D g2 = image.createGraphics();
						try {
							g2.setColor(Color.WHITE);
							g2.fillRect(0, 0, 600, 300);
							element.draw(g2, 100 + count * 50, 150, false, editor.getZoom(),
									new ScoreDrawContext());
						} finally {
							g2.dispose();
						}
					}
				}
				assertNotNull(count > 0 ? Boolean.TRUE : null);
			});
		} finally {
			Files.deleteIfExists(file);
		}
	}

}
