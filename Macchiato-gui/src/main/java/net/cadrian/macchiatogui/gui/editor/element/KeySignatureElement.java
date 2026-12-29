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
package net.cadrian.macchiatogui.gui.editor.element;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.KeySignature;

public class KeySignatureElement extends AbstractTimelessMusicalElement {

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

	public static final class SignatureGlyph {
		public final Accidental accidental;
		public final int pos;

		SignatureGlyph(final Accidental accidental, final int pos) {
			this.accidental = accidental;
			this.pos = pos;
		}
	}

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

	public KeySignatureElement(final long startTime, final ApplicationContext context,
			final KeySignature keySignature) {
		super(startTime, keySignature.getColor(), keySignature.getVisibility(), keySignature.isWide());

		this.keySignature = keySignature;
		musicFont = context.getMusicFont();

		recomputeSignature();
	}

	@Override
	public KeySignature getModelElement() {
		return keySignature;
	}

	public static List<SignatureGlyph> computeSignatureGlyphs(final KeySignature current,
			final KeySignature previous, final ClefType clefType) {
		final int[] posFlat;
		final int[] posSharp;
		if (clefType == null) {
			posFlat = FLAT_POS_TREBLE;
			posSharp = SHARP_POS_TREBLE;
		} else {
			posSharp = switch (clefType) {
			case TREBLE, PERCUSSION -> {
				posFlat = FLAT_POS_TREBLE;
				yield SHARP_POS_TREBLE;
			}
			case BASS -> {
				posFlat = FLAT_POS_BASS;
				yield SHARP_POS_BASS;
			}
			case ALTO -> {
				posFlat = FLAT_POS_ALTO;
				yield SHARP_POS_ALTO;
			}
			case TENOR -> {
				posFlat = FLAT_POS_TENOR;
				yield SHARP_POS_TENOR;
			}
			default -> throw new IllegalStateException("invalid key type");
			};
		}

		final List<SignatureGlyph> result = new ArrayList<>();

		if (previous != null) {
			for (int i = 0; i < 7; i++) {
				final char flat = FLAT_KEYS[i];
				if (previous.get(flat).equals(Accidental.FLAT) && !current.get(flat).equals(Accidental.FLAT)) {
					result.add(new SignatureGlyph(Accidental.NATURAL, posFlat[i]));
				}
			}

			for (int i = 0; i < 7; i++) {
				final char sharp = SHARP_KEYS[i];
				if (previous.get(sharp).equals(Accidental.SHARP) && !current.get(sharp).equals(Accidental.SHARP)) {
					result.add(new SignatureGlyph(Accidental.NATURAL, posSharp[i]));
				}
			}
		}

		for (int i = 0; i < 7; i++) {
			final char flat = FLAT_KEYS[i];
			if (current.get(flat).equals(Accidental.FLAT)) {
				result.add(new SignatureGlyph(Accidental.FLAT, posFlat[i]));
			}
		}

		for (int i = 0; i < 7; i++) {
			final char sharp = SHARP_KEYS[i];
			if (current.get(sharp).equals(Accidental.SHARP)) {
				result.add(new SignatureGlyph(Accidental.SHARP, posSharp[i]));
			}
		}

		return result;
	}

	private void recomputeSignature() {
		final ClefType clefType = clef == null ? null : clef.getClef().getType();
		final KeySignature previousKey = previous == null ? null : previous.keySignature;

		final List<SignatureGlyph> glyphs = computeSignatureGlyphs(keySignature, previousKey, clefType);

		final Glyph natGlyph = musicFont.getGlyph("accidentalNatural");
		final Glyph flatGlyph = musicFont.getGlyph("accidentalFlat");
		final Glyph sharpGlyph = musicFont.getGlyph("accidentalSharp");

		signatureGlyphs.clear();
		for (final SignatureGlyph sg : glyphs) {
			final Glyph glyph = switch (sg.accidental) {
			case NATURAL -> natGlyph;
			case FLAT -> flatGlyph;
			case SHARP -> sharpGlyph;
			default -> throw new IllegalStateException("unexpected accidental: " + sg.accidental);
			};
			signatureGlyphs.add(new PosGlyphs(glyph, sg.pos));
		}
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitKeySignatureElement(this);
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		if (signatureGlyphs.isEmpty() || viewerMode && !isVisible()) {
			return 0;
		}
		double result = 0;
		for (final PosGlyphs posGlyphs : signatureGlyphs) {
			result += EditorUtils.getWidth(posGlyphs.glyphs, musicFont, zoom);
		}
		return result + (signatureGlyphs.size() - 1) * zoom / 10;
	}

	/**
	 * Width of the reminder key signature (current accidentals only, no cancel
	 * naturals).
	 */
	public double getReminderWidth(final double zoom) {
		final ClefType clefType = clef == null ? null : clef.getClef().getType();
		final List<SignatureGlyph> glyphs = computeSignatureGlyphs(keySignature, null, clefType);
		if (glyphs.isEmpty()) {
			return 0;
		}
		final Glyph flatGlyph = musicFont.getGlyph("accidentalFlat");
		final Glyph sharpGlyph = musicFont.getGlyph("accidentalSharp");
		double result = 0;
		for (final SignatureGlyph sg : glyphs) {
			final Glyph glyph = switch (sg.accidental) {
			case NATURAL -> musicFont.getGlyph("accidentalNatural");
			case FLAT -> flatGlyph;
			case SHARP -> sharpGlyph;
			default -> throw new IllegalStateException("unexpected accidental: " + sg.accidental);
			};
			result += EditorUtils.getWidth(Character.toString(glyph.getCharacter()), musicFont, zoom);
		}
		return result + (glyphs.size() - 1) * zoom / 10;
	}

	/**
	 * Draw the reminder key signature (current accidentals only, no cancel
	 * naturals).
	 */
	public void drawReminder(final Graphics2D g2, final double x, final double y, final double zoom) {
		final ClefType clefType = clef == null ? null : clef.getClef().getType();
		final List<SignatureGlyph> glyphs = computeSignatureGlyphs(keySignature, null, clefType);
		if (glyphs.isEmpty()) {
			return;
		}
		g2.setFont(musicFont.getFont(zoom));

		final Glyph flatGlyph = musicFont.getGlyph("accidentalFlat");
		final Glyph sharpGlyph = musicFont.getGlyph("accidentalSharp");

		double x0 = x;
		for (final SignatureGlyph sg : glyphs) {
			final Glyph glyph = switch (sg.accidental) {
			case NATURAL -> musicFont.getGlyph("accidentalNatural");
			case FLAT -> flatGlyph;
			case SHARP -> sharpGlyph;
			default -> throw new IllegalStateException("unexpected accidental: " + sg.accidental);
			};
			final String glyphStr = Character.toString(glyph.getCharacter());
			final int posx = (int) (x0 + .5);
			final int posy = (int) (y + .5 - EditorUtils.getPosition(sg.pos, musicFont, zoom));
			g2.drawString(glyphStr, posx, posy);
			x0 += EditorUtils.getWidth(glyphStr, musicFont, zoom) + zoom / 10;
		}
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (viewerMode && !isVisible()) {
			return;
		}

		g2.setFont(musicFont.getFont(zoom));

		final Color color = getColor();
		if (color != null) {
			// one of the highlight colors
			g2.setColor(color);
		}

		double x0 = x;
		for (final PosGlyphs posGlyphs : signatureGlyphs) {
			final int posx = (int) (x0 + .5);
			final int posy = (int) (y + .5 - EditorUtils.getPosition(posGlyphs.pos, musicFont, zoom));
			g2.drawString(posGlyphs.glyphs, posx, posy);
			x0 += EditorUtils.getWidth(posGlyphs.glyphs, musicFont, zoom) + zoom / 10;
		}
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

	@Override
	public String toString() {
		return "KeySignatureElement [keySignature=" + keySignature + ", musicFont=" + musicFont + ", signatureGlyphs="
				+ signatureGlyphs + ", clef=" + clef + ", previous=" + previous + ", next=" + next + ", toString()="
				+ super.toString() + "]";
	}

}
