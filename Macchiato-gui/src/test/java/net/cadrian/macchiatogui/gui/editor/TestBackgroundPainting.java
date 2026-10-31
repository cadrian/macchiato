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

	@Test
	public void clippedOutlineMatchesFullOutline() {
		for (int clipX = 0; clipX < 100; clipX++) {
			for (final double scale : new double[] { 1, 1.25, 2 }) {
				final BufferedImage expected = outline(clipX, scale, false);
				final BufferedImage actual = outline(clipX, scale, true);
				for (int y = 0; y < 40; y++) {
					for (int x = 0; x < 140; x++) {
						Assert.assertEquals("pixel " + x + "," + y + " clip " + clipX,
								expected.getRGB(x, y), actual.getRGB(x, y));
					}
				}
			}
		}
	}

	private BufferedImage outline(final int clipX, final double scale, final boolean optimized) {
		final BufferedImage image = new BufferedImage(140, 40, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = image.createGraphics();
		graphics.scale(scale, scale);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setColor(new Color(100, 50, 200, 180));
		graphics.clipRect(clipX, 0, 7, 40);
		if (optimized) {
			EditorUtils.drawPixelAlignedOutline(graphics, 10, 5, 80, 20);
		} else {
			graphics.drawRect(10, 5, 80, 20);
		}
		graphics.dispose();
		return image;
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
