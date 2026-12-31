package net.cadrian.macchiatogui.gui.editor;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;
import net.cadrian.macchiatogui.nwc.parser.NwctxtModelWriter;

public class TestZeroLineStaff {

	@Test
	public void explicitZeroLinesIsPreservedAndDrawsNoStaffLinesOrBars() throws Exception {
		final Score score = parse("|AddStaff|Name:\"Pedal\"\n"
				+ "|StaffProperties|EndingBar:Open (hidden)|Visible:Y|BoundaryTop:10|BoundaryBottom:18|Lines:0\n");
		final var properties = score.getStaff(0).getProperties();
		Assert.assertTrue(properties.isLinesSpecified());
		Assert.assertEquals(0, properties.getLines());
		Assert.assertTrue(NwctxtModelWriter.writeText(score).contains("|Lines:0"));

		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		holder[0].awaitLayout();
		final StaffEditor staff = holder[0].getStaves().get(0);
		Assert.assertEquals(0, staff.getLines());
		Assert.assertEquals("", staff.getStaffGlyphName());

		final BufferedImage image = new BufferedImage(400, 120, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			staff.drawContent(g2, new ScoreDrawContext());
		} finally {
			g2.dispose();
		}
		int ink = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if (image.getRGB(x, y) >>> 24 != 0) {
					ink++;
				}
			}
		}
		Assert.assertEquals("zero-line staff must render no staff lines or barlines", 0, ink);
	}

	@Test
	public void omittedLinesDefaultsToFive() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n"
				+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:18|BoundaryBottom:12\n"
				+ "|Clef|Type:Treble\n");
		final var properties = score.getStaff(0).getProperties();
		Assert.assertFalse(properties.isLinesSpecified());
		Assert.assertEquals(5, properties.getLines());
		Assert.assertFalse(NwctxtModelWriter.writeText(score).contains("|Lines:"));
	}

	private static Score parse(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-zero-lines", ".nwctxt");
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			return new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
	}

}
