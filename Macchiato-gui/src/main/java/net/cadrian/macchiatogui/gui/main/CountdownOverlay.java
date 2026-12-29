/*
 * This file is part of Macchiato.
 *
 * Macchiato is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * Macchiato is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.cadrian.macchiatogui.gui.main;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.LongConsumer;

import javax.swing.JComponent;

/**
 * Non-interactive glass-pane view for the countdown. Renders a cached glyph
 * sprite with layered shadows/glow; per-frame painting only composites and
 * transforms that sprite plus an optional ring.
 */
final class CountdownOverlay extends JComponent implements CountdownPresenter {

	private static final long serialVersionUID = 1L;
	private static final float FINAL_FADE_START = 0.0f;

	private final Font baseFont = new Font(Font.SANS_SERIF, Font.BOLD, 12);

	private volatile CountdownSnapshot snapshot;
	private volatile LongConsumer paintReporter = nanos -> {
	};

	private BufferedImage sprite;
	private String spriteText;
	private int spriteSize;
	private CountdownQuality spriteQuality;
	private int spriteAccentRgb;

	CountdownOverlay() {
		setOpaque(false);
		setFocusable(false);
		setVisible(false);
	}

	void setPaintReporter(final LongConsumer paintReporter) {
		this.paintReporter = paintReporter == null ? nanos -> {
		} : paintReporter;
	}

	@Override
	public boolean contains(final int x, final int y) {
		return false;
	}

	@Override
	public void showCountdown() {
		setVisible(true);
	}

	@Override
	public void updateCountdown(final CountdownSnapshot snapshot) {
		this.snapshot = snapshot;
		repaint();
	}

	@Override
	public void hideCountdown() {
		snapshot = null;
		setVisible(false);
	}

	@Override
	protected void paintComponent(final Graphics g) {
		final long startNanos = System.nanoTime();
		try {
			final CountdownSnapshot current = snapshot;
			if (current == null || !isVisible() || getWidth() <= 0 || getHeight() <= 0) {
				return;
			}
			final Graphics2D g2 = (Graphics2D) g.create();
			try {
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
						RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
				g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
				g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
						RenderingHints.VALUE_FRACTIONALMETRICS_ON);

				final double alpha = alphaFor(current);
				if (alpha <= 0.0) {
					return;
				}
				final String text = Integer.toString(current.remainingTicks());
				final int fontSize = fontSizeFor(text, getWidth(), getHeight(), g2);
				final BufferedImage image = spriteFor(text, fontSize, current.quality());
				final int cx = getWidth() / 2;
				final int cy = getHeight() / 2;

				if (current.quality() == CountdownQuality.RICH) {
					drawRing(g2, current, cx, cy, alpha);
				}

				final double scale = scaleFor(current);
				final AffineTransform old = g2.getTransform();
				g2.translate(cx, cy);
				g2.scale(scale, scale);
				g2.translate(-cx, -cy);
				g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1.0, alpha)));
				g2.drawImage(image, cx - image.getWidth() / 2, cy - image.getHeight() / 2, null);
				g2.setTransform(old);
			} finally {
				g2.dispose();
			}
		} finally {
			paintReporter.accept(System.nanoTime() - startNanos);
		}
	}

	static double alphaFor(final CountdownSnapshot snapshot) {
		final double progress = clamp(snapshot.tickProgress());
		if (snapshot.remainingTicks() <= 1) {
			final double fade = 1.0 - progress;
			return Math.max(0.0, fade);
		}
		return Math.max(0.25, 0.95 - 0.60 * progress);
	}

	static double scaleFor(final CountdownSnapshot snapshot) {
		if (snapshot.quality() != CountdownQuality.RICH) {
			return 1.0;
		}
		final double progress = clamp(snapshot.tickProgress());
		double result = 1.0;
		if (progress < 0.18) {
			result *= 1.0 + 0.08 * (1.0 - progress / 0.18);
		}
		if (snapshot.remainingTicks() <= 1) {
			result *= Math.max(0.90, 1.0 - 0.04 * progress);
		}
		return result;
	}

	private static double clamp(final double value) {
		return Math.max(0.0, Math.min(1.0, value));
	}

	private void drawRing(final Graphics2D g2, final CountdownSnapshot snapshot, final int cx, final int cy,
			final double alpha) {
		final double progress = clamp(snapshot.tickProgress());
		final int minDim = Math.min(getWidth(), getHeight());
		final double radius = minDim * (0.22 + 0.14 * progress);
		final float ringAlpha = (float) (0.28 * (1.0 - progress) * alpha);
		if (ringAlpha <= 0.0f) {
			return;
		}
		g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, ringAlpha));
		g2.setColor(ThemeColor.PLAY_HIGHLIGHT.getColor());
		g2.setStroke(new BasicStroke(Math.max(2.0f, minDim * 0.006f), BasicStroke.CAP_ROUND,
				BasicStroke.JOIN_ROUND));
		g2.draw(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2));
	}

	private int fontSizeFor(final String text, final int width, final int height, final Graphics2D g2) {
		final int minDim = Math.min(width, height);
		int size = Math.max(48, Math.min(360, (int) Math.round(minDim * 0.36)));
		final int maxWidth = Math.max(24, (int) (width * 0.85));
		Font font = baseFont.deriveFont((float) size);
		double textWidth = font.getStringBounds(text, g2.getFontRenderContext()).getWidth();
		if (textWidth > maxWidth) {
			size = Math.max(24, (int) (size * maxWidth / textWidth));
			font = baseFont.deriveFont((float) size);
			textWidth = font.getStringBounds(text, g2.getFontRenderContext()).getWidth();
		}
		return size;
	}

	private BufferedImage spriteFor(final String text, final int fontSize, final CountdownQuality quality) {
		final Color accent = ThemeColor.PLAY_HIGHLIGHT.getColor();
		final int accentRgb = accent.getRGB();
		if (sprite != null && text.equals(spriteText) && fontSize == spriteSize && quality == spriteQuality
				&& accentRgb == spriteAccentRgb) {
			return sprite;
		}
		final Font font = baseFont.deriveFont((float) fontSize);
		final java.awt.font.FontRenderContext frc = new java.awt.font.FontRenderContext(null, true, true);
		final Shape textShape = font.createGlyphVector(frc, text).getOutline();
		final Rectangle2D bounds = textShape.getBounds2D();
		final int padding = Math.max(8, fontSize / 3 + (quality == CountdownQuality.RICH ? fontSize / 6 : 0));
		final int width = Math.max(1, (int) Math.ceil(bounds.getWidth()) + padding * 2);
		final int height = Math.max(1, (int) Math.ceil(bounds.getHeight()) + padding * 2);
		final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = image.createGraphics();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			final AffineTransform placedTransform = AffineTransform.getTranslateInstance(padding - bounds.getX(),
					padding - bounds.getY());
			final Shape placed = placedTransform.createTransformedShape(textShape);

			if (quality == CountdownQuality.RICH) {
				g.setStroke(new BasicStroke(Math.max(4.0f, fontSize * 0.10f), BasicStroke.CAP_ROUND,
						BasicStroke.JOIN_ROUND));
				g.setColor(withAlpha(accent, 0.20f));
				g.draw(placed);
				g.setStroke(new BasicStroke(Math.max(2.0f, fontSize * 0.045f), BasicStroke.CAP_ROUND,
						BasicStroke.JOIN_ROUND));
				g.setColor(withAlpha(accent, 0.22f));
				g.draw(placed);
			}

			final int shadowStep = Math.max(1, fontSize / 45);
			final int[] shadowOffsets = { 1, 2, 4, 6 };
			final float[] shadowAlphas = { 0.30f, 0.22f, 0.14f, 0.08f };
			for (int i = 0; i < shadowOffsets.length; i++) {
				final int offset = shadowOffsets[i] * shadowStep;
				final Shape shadow = AffineTransform.getTranslateInstance(offset, offset)
						.createTransformedShape(placed);
				g.setColor(new Color(0.0f, 0.0f, 0.0f, shadowAlphas[i]));
				g.fill(shadow);
			}

			final GradientPaint fill = new GradientPaint(0.0f, padding, lighten(accent, 0.38f), 0.0f,
					height - padding, accent);
			g.setPaint(fill);
			g.fill(placed);
			g.setStroke(new BasicStroke(Math.max(1.0f, fontSize * 0.012f), BasicStroke.CAP_ROUND,
					BasicStroke.JOIN_ROUND));
			g.setColor(new Color(1.0f, 1.0f, 1.0f, 0.22f));
			g.draw(placed);
		} finally {
			g.dispose();
		}
		sprite = image;
		spriteText = text;
		spriteSize = fontSize;
		spriteQuality = quality;
		spriteAccentRgb = accentRgb;
		return image;
	}

	private static Color withAlpha(final Color color, final float alpha) {
		return new Color(color.getRed() / 255.0f, color.getGreen() / 255.0f, color.getBlue() / 255.0f,
				Math.max(0.0f, Math.min(1.0f, alpha)));
	}

	private static Color lighten(final Color color, final float amount) {
		final float a = Math.max(0.0f, Math.min(1.0f, amount));
		final int r = Math.round(color.getRed() + (255 - color.getRed()) * a);
		final int gr = Math.round(color.getGreen() + (255 - color.getGreen()) * a);
		final int b = Math.round(color.getBlue() + (255 - color.getBlue()) * a);
		return new Color(r, gr, b, color.getAlpha());
	}

}
