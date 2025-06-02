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
package net.cadrian.macchiato.gui.editor.element;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.font.LineMetrics;
import java.util.ArrayList;
import java.util.List;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.gui.editor.MeasureElement;
import net.cadrian.macchiato.nwc.model.Accidental;
import net.cadrian.macchiato.nwc.model.KeySignature;

public class KeySignatureElement implements MeasureElement {

	private static final char[] FLAT_KEYS = { 'b', 'e', 'a', 'd', 'g', 'c', 'f' };
	private static final int[] FLAT_POS_TREBLE = { 4, 7, 3, 6, 2, 5, 1 };
	private static final int[] FLAT_POS_BASS = { 2, 5, 1, 4, 0, 3, -1 };
	private static final int[] FLAT_POS_ALTO = { 3, 6, 2, 5, 1, 4, 0 };
	private static final int[] FLAT_POS_TENOR = { 5, 8, 4, 7, 3, 6, 2 };

	private static final char[] SHARP_KEYS = { 'f', 'c', 'g', 'd', 'a', 'e', 'b' };
	private static final int[] SHARP_POS_TREBLE = { 8, 5, 9, 6, 3, 7, 4 };
	private static final int[] SHARP_POS_BASS = { 6, 3, 7, 4, 1, 5, 2 };
	private static final int[] SHARP_POS_ALTO = { 7, 4, 8, 5, 2, 6, 3 };
	private static final int[] SHARP_POS_TENOR = { 2, 6, 3, 7, 4, 8, 5 };

	private static final class PosGlyphs {
		final String glyphs;
		final int pos;

		PosGlyphs(final Glyph glyph, final int pos) {
			glyphs = Character.toString(glyph.getCharacter());
			this.pos = pos;
		}
	}

	private final KeySignature keySignature;
	private final MusicFont musicFont;
	private final List<PosGlyphs> signatureGlyphs = new ArrayList<>();

	private ClefElement clef;
	private KeySignatureElement previous;
	private KeySignatureElement next;

	public KeySignatureElement(final ApplicationContext context, final KeySignature keySignature) {
		this.keySignature = keySignature;
		musicFont = context.getMusicFont();

		recomputeSignature();
	}

	private void recomputeSignature() {
		// Given positions are for the treble key. To adapt
		final int[] posFlat;
		final int[] posSharp;
		if (clef == null) {
			posFlat = FLAT_POS_TREBLE;
			posSharp = SHARP_POS_TREBLE;
		} else {
			switch (clef.getClef().getType()) {
			case TREBLE, PERCUSSION:
				posFlat = FLAT_POS_TREBLE;
				posSharp = SHARP_POS_TREBLE;
				break;
			case BASS:
				posFlat = FLAT_POS_BASS;
				posSharp = SHARP_POS_BASS;
				break;
			case ALTO:
				posFlat = FLAT_POS_ALTO;
				posSharp = SHARP_POS_ALTO;
				break;
			case TENOR:
				posFlat = FLAT_POS_TENOR;
				posSharp = SHARP_POS_TENOR;
				break;
			default:
				throw new IllegalStateException("invalid key type");
			}
		}

		final Glyph natGlyph = musicFont.getGlyph("accidentalNatural");
		final Glyph flatGlyph = musicFont.getGlyph("accidentalFlat");
		final Glyph sharpGlyph = musicFont.getGlyph("accidentalSharp");

		signatureGlyphs.clear();

		if (previous != null) {
			for (int i = 0; i < 7; i++) {
				final char flat = FLAT_KEYS[i];
				if (!previous.keySignature.get(flat).equals(Accidental.FLAT)) {
					signatureGlyphs.add(new PosGlyphs(natGlyph, posFlat[i]));
				}
			}

			for (int i = 0; i < 7; i++) {
				final char sharp = SHARP_KEYS[i];
				if (!previous.keySignature.get(sharp).equals(Accidental.SHARP)) {
					signatureGlyphs.add(new PosGlyphs(natGlyph, posSharp[i]));
				}
			}
		}

		for (int i = 0; i < 7; i++) {
			final char flat = FLAT_KEYS[i];
			if (keySignature.get(flat).equals(Accidental.FLAT)) {
				signatureGlyphs.add(new PosGlyphs(flatGlyph, posFlat[i]));
			}
		}

		for (int i = 0; i < 7; i++) {
			final char sharp = SHARP_KEYS[i];
			if (keySignature.get(sharp).equals(Accidental.SHARP)) {
				signatureGlyphs.add(new PosGlyphs(sharpGlyph, posSharp[i]));
			}
		}
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		double result = 0;
		for (final PosGlyphs posGlyphs : signatureGlyphs) {
			result += EditorUtils.getWidth(posGlyphs.glyphs, musicFont, zoom) + zoom / 10;
		}
		return result;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom) {
		final Font font = musicFont.getFont(zoom);
		g2.setFont(font);

		final FontMetrics metrics = g2.getFontMetrics(font);
		final LineMetrics lineMetrics = metrics
				.getLineMetrics(Character.toString(musicFont.getGlyph("staff5Lines").getCharacter()), g2);

		double x0 = x;
		for (final PosGlyphs posGlyphs : signatureGlyphs) {
			final int posx = (int) (x0 + .5);
			// 16 may feel magical... division by 4 because of the 4 intervals between the
			// five staff lines; division by two, again, because the position is for both
			// lines and interlines. There is yet another division by 2 I am not sure of.
			// Maybe because the staff only occupies half the place?
			// Oh, well...
			final int posy = (int) (y + .5 - posGlyphs.pos * (lineMetrics.getAscent() / 16));

			g2.drawString(posGlyphs.glyphs, posx, posy);

			x0 += EditorUtils.getWidth(posGlyphs.glyphs, musicFont, zoom) + zoom / 10;
		}

	}

	@Override
	public double getGlyphWidth(final double zoom) {
		double result = 0;
		for (final PosGlyphs posGlyphs : signatureGlyphs) {
			result += EditorUtils.getWidth(posGlyphs.glyphs, musicFont, zoom);
		}
		return result;
	}

	public ClefElement getClef() {
		return clef;
	}

	public void setClef(final ClefElement clef) {
		this.clef = clef;
		recomputeSignature();
	}

	public KeySignatureElement getPrevious() {
		return previous;
	}

	public void setPrevious(final KeySignatureElement previous) {
		this.previous = previous;
		if (previous != null) {
			previous.next = this;
		}
		recomputeSignature();
	}

	public KeySignatureElement getNext() {
		return next;
	}

}
