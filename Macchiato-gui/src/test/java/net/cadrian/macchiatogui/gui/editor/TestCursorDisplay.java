package net.cadrian.macchiatogui.gui.editor;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import org.junit.Assert;
import org.junit.Test;

public class TestCursorDisplay {

	@Test
	public void markerContrastsWithLightAndDarkBackgrounds() {
		for (final Color background : new Color[] { Color.BLACK, Color.WHITE, Color.BLUE }) {
			final BufferedImage image = new BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB);
			final Graphics2D graphics = image.createGraphics();
			graphics.setColor(background);
			graphics.fillRect(0, 0, 20, 20);
			Cursor.drawMarker(graphics, new Rectangle(5, 5, 5, 9));
			graphics.dispose();
			Assert.assertEquals(Color.BLACK.getRGB(), image.getRGB(5, 5));
			Assert.assertEquals(Color.WHITE.getRGB(), image.getRGB(6, 6));
			Assert.assertEquals(Color.BLACK.getRGB(), image.getRGB(7, 7));
			Assert.assertEquals(background.getRGB(), image.getRGB(4, 5));
		}
	}

	@Test
	public void markerRespectsClipAndPreservesGraphicsState() {
		final BufferedImage image = new BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB);
		final Graphics2D graphics = image.createGraphics();
		graphics.setColor(Color.RED);
		graphics.fillRect(0, 0, 20, 20);
		graphics.setClip(6, 6, 2, 2);
		Cursor.drawMarker(graphics, new Rectangle(5, 5, 5, 9));
		Assert.assertEquals(Color.RED, graphics.getColor());
		Assert.assertEquals(new Rectangle(6, 6, 2, 2), graphics.getClipBounds());
		graphics.dispose();
		Assert.assertEquals(Color.RED.getRGB(), image.getRGB(5, 5));
		Assert.assertEquals(Color.WHITE.getRGB(), image.getRGB(6, 6));
		Assert.assertEquals(Color.BLACK.getRGB(), image.getRGB(7, 7));
	}
}
