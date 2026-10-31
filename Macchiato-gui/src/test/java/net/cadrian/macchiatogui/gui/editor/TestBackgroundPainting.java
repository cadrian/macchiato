package net.cadrian.macchiatogui.gui.editor;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;

import org.junit.Assert;
import org.junit.Test;

public class TestBackgroundPainting {

	@Test
	public void optimizedFillMatchesOriginalAcrossTransformsAndClips() {
		final AffineTransform[] transforms = { new AffineTransform(), AffineTransform.getTranslateInstance(2, 3),
				AffineTransform.getTranslateInstance(0.5, 0.5), AffineTransform.getScaleInstance(1.25, 1.25),
				AffineTransform.getScaleInstance(2, 2) };
		for (final AffineTransform transform : transforms) {
			for (final Color color : new Color[] { Color.RED, new Color(0, 0, 255, 100) }) {
				for (final boolean clipped : new boolean[] { false, true }) {
					final BufferedImage reference = render(transform, color, clipped, false);
					final BufferedImage actual = render(transform, color, clipped, true);
					for (int y = 0; y < reference.getHeight(); y++) {
						for (int x = 0; x < reference.getWidth(); x++) {
							Assert.assertEquals("pixel " + x + "," + y, reference.getRGB(x, y), actual.getRGB(x, y));
						}
					}
				}
			}
		}
	}

	private BufferedImage render(final AffineTransform transform, final Color color, final boolean clipped,
			final boolean optimized) {
		final BufferedImage image = new BufferedImage(50, 50, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = image.createGraphics();
		graphics.setColor(Color.WHITE);
		graphics.fillRect(0, 0, 50, 50);
		graphics.transform(transform);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setComposite(AlphaComposite.SrcOver);
		graphics.setColor(color);
		if (clipped) {
			graphics.clip(new Ellipse2D.Double(5, 5, 23, 19));
		}
		if (optimized) {
			EditorUtils.fillBackground(graphics, 3, 3, 28, 25);
		} else {
			graphics.fillRect(3, 3, 28, 25);
		}
		Assert.assertEquals(RenderingHints.VALUE_ANTIALIAS_ON,
				graphics.getRenderingHint(RenderingHints.KEY_ANTIALIASING));
		graphics.dispose();
		return image;
	}
}
