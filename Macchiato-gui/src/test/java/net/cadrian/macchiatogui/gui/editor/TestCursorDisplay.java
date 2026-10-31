package net.cadrian.macchiatogui.gui.editor;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import org.junit.Assert;
import org.junit.Test;

public class TestCursorDisplay {

	@Test
	public void highlightIsVisibleAndConfinedToItsBounds() {
		final BufferedImage image = new BufferedImage(60, 60, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = image.createGraphics();
		Cursor.drawHighlight(graphics, new Rectangle(28, 25, 4, 10));
		graphics.dispose();
		Assert.assertNotEquals(0, image.getRGB(30, 30));
		Assert.assertNotEquals(0, image.getRGB(20, 30));
		Assert.assertEquals(0, image.getRGB(13, 30));
		Assert.assertEquals(0, image.getRGB(47, 30));
	}

	@Test
	public void highlightRespectsClipAndPreservesGraphicsState() {
		final BufferedImage image = new BufferedImage(60, 60, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = image.createGraphics();
		graphics.setColor(Color.RED);
		graphics.setClip(30, 30, 2, 2);
		Cursor.drawHighlight(graphics, new Rectangle(28, 25, 4, 10));
		Assert.assertEquals(Color.RED, graphics.getColor());
		Assert.assertEquals(new Rectangle(30, 30, 2, 2), graphics.getClipBounds());
		graphics.dispose();
		Assert.assertEquals(0, image.getRGB(29, 30));
		Assert.assertNotEquals(0, image.getRGB(30, 30));
	}
}
