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
package net.cadrian.macchiatogui.gui.editor;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefOctaveShift;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.TimeSig;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.Tonic;

final class InsertChoices {

	record TimeChoice(TimeSignature element, boolean custom) {
	}

	private record PreviewFrame(Graphics2D g, MusicFont musicFont, int width, int height, Color foreground) {
	}

	private static final char[] SHARP_ORDER = { 'F', 'C', 'G', 'D', 'A', 'E', 'B' };
	private static final char[] FLAT_ORDER = { 'B', 'E', 'A', 'D', 'G', 'C', 'F' };

	private InsertChoices() {
	}

	static List<List<InsertChoicePopup.Choice<Clef>>> clefRows(final ApplicationContext context) {
		final MusicFont musicFont = context.getMusicFont();
		final List<List<InsertChoicePopup.Choice<Clef>>> rows = new ArrayList<>();
		rows.add(clefRow(clef(musicFont, ClefType.TREBLE, ClefOctaveShift.NONE, "Treble"),
				clef(musicFont, ClefType.TREBLE, ClefOctaveShift.OCTAVE_UP, "Treble 8va")));
		rows.add(clefRow(clef(musicFont, ClefType.BASS, ClefOctaveShift.NONE, "Bass"),
				clef(musicFont, ClefType.BASS, ClefOctaveShift.OCTAVE_UP, "Bass 8va")));
		rows.add(clefRow(clef(musicFont, ClefType.PERCUSSION, ClefOctaveShift.NONE, "Percussion"), null));
		rows.add(clefRow(clef(musicFont, ClefType.ALTO, ClefOctaveShift.NONE, "Alto"),
				clef(musicFont, ClefType.TREBLE, ClefOctaveShift.OCTAVE_DOWN, "Treble 8vb")));
		rows.add(clefRow(clef(musicFont, ClefType.TENOR, ClefOctaveShift.NONE, "Tenor"),
				clef(musicFont, ClefType.BASS, ClefOctaveShift.OCTAVE_DOWN, "Bass 8vb")));
		return rows;
	}

	private static List<InsertChoicePopup.Choice<Clef>> clefRow(final InsertChoicePopup.Choice<Clef>... choices) {
		return Arrays.asList(choices);
	}

	private static InsertChoicePopup.Choice<Clef> clef(final MusicFont musicFont, final ClefType type,
			final ClefOctaveShift shift, final String label) {
		final Clef value = new Clef();
		value.setType(type);
		value.setOctaveShift(shift);
		return new InsertChoicePopup.Choice<>(value,
				(g, width, height, foreground) -> paintClef(new PreviewFrame(g, musicFont, width, height, foreground), type,
						shift, label));
	}

	private static void paintClef(final PreviewFrame frame, final ClefType type, final ClefOctaveShift shift,
			final String label) {
		final Graphics2D g = frame.g();
		final MusicFont musicFont = frame.musicFont();
		final int width = frame.width();
		final int height = frame.height();
		g.setColor(frame.foreground());
		final String glyph = switch (type) {
		case TREBLE -> switch (shift) {
		case NONE -> "gClef";
		case OCTAVE_UP -> "gClef8va";
		case OCTAVE_DOWN -> "gClef8vb";
		};
		case BASS -> switch (shift) {
		case NONE -> "fClef";
		case OCTAVE_UP -> "fClef8va";
		case OCTAVE_DOWN -> "fClef8vb";
		};
		case ALTO, TENOR -> switch (shift) {
		case NONE -> "cClef";
		case OCTAVE_UP -> "cClef8va";
		case OCTAVE_DOWN -> "cClef8vb";
		};
		case PERCUSSION -> "unpitchedPercussionClef1";
		};
		final String glyphString = Character.toString(musicFont.getGlyph(glyph).getCharacter());
		final double maxGlyphHeight = height - 8.0;
		double fontSize = height * 0.78;
		final GlyphVector treble = musicFont.getFont(fontSize).createGlyphVector(g.getFontRenderContext(),
				Character.toString(musicFont.getGlyph("gClef").getCharacter()));
		final double trebleHeight = treble.getVisualBounds().getHeight();
		if (trebleHeight > maxGlyphHeight) {
			fontSize *= maxGlyphHeight / trebleHeight;
		}
		final Font glyphFont = musicFont.getFont(fontSize);
		final GlyphVector glyphVector = glyphFont.createGlyphVector(g.getFontRenderContext(), glyphString);
		final Rectangle2D glyphBounds = glyphVector.getVisualBounds();
		g.drawGlyphVector(glyphVector, (float) (12 - glyphBounds.getX()),
				(float) ((height - glyphBounds.getHeight()) / 2 - glyphBounds.getY()));
		final Font labelFont = new Font(Font.SERIF, Font.PLAIN, Math.max(12, height / 2 - 6));
		g.setFont(labelFont);
		final FontMetrics textMetrics = g.getFontMetrics();
		final int labelX = (int) Math.min(width - 70, 52);
		final int labelBaseline = (height + textMetrics.getAscent() - textMetrics.getDescent()) / 2;
		g.drawString(label, labelX, labelBaseline);
	}

	private record KeyEntry(String label, KeySignature key) {
	}

	static List<List<InsertChoicePopup.Choice<KeySignature>>> keySignatureRows(final ApplicationContext context) {
		final MusicFont musicFont = context.getMusicFont();
		final List<List<InsertChoicePopup.Choice<KeySignature>>> rows = new ArrayList<>();
		rows.add(keyRow(musicFont, entry("C", Tonic.C, 0), entry("F", Tonic.F, -1),
				entry("Am", Tonic.A, 0), entry("Dm", Tonic.D, -1)));
		rows.add(keyRow(musicFont, entry("G", Tonic.G, 1), entry("Bb", Tonic.B, -2),
				entry("Em", Tonic.E, 1), entry("Gm", Tonic.G, -2)));
		rows.add(keyRow(musicFont, entry("D", Tonic.D, 2), entry("Eb", Tonic.E, -3),
				entry("Bm", Tonic.B, 2), entry("Cm", Tonic.C, -3)));
		rows.add(keyRow(musicFont, entry("A", Tonic.A, 3), entry("Ab", Tonic.A, -4),
				entry("F#m", Tonic.F, 3), entry("Fm", Tonic.F, -4)));
		rows.add(keyRow(musicFont, entry("E", Tonic.E, 4), entry("Db", Tonic.D, -5),
				entry("C#m", Tonic.C, 4), entry("Bbm", Tonic.B, -5)));
		rows.add(keyRow(musicFont, entry("B", Tonic.B, 5), entry("Gb", Tonic.G, -6),
				entry("G#m", Tonic.G, 5), entry("Ebm", Tonic.E, -6)));
		rows.add(keyRow(musicFont, entry("F#", Tonic.F, 6), entry("Cb", Tonic.C, -7),
				entry("D#m", Tonic.D, 6), entry("Abm", Tonic.A, -7)));
		rows.add(keyRow(musicFont, entry("C#", Tonic.C, 7), null, entry("A#m", Tonic.A, 7), null));
		return rows;
	}

	private static List<InsertChoicePopup.Choice<KeySignature>> keyRow(final MusicFont musicFont,
			final KeyEntry... entries) {
		final List<InsertChoicePopup.Choice<KeySignature>> result = new ArrayList<>();
		for (final KeyEntry entry : entries) {
			if (entry == null) {
				result.add(null);
			} else {
				final KeySignature key = entry.key();
				final String label = entry.label();
				result.add(new InsertChoicePopup.Choice<>(key,
						(g, width, height, foreground) -> paintKeySignature(
								new PreviewFrame(g, musicFont, width, height, foreground), key, label)));
			}
		}
		return result;
	}

	private static KeyEntry entry(final String label, final Tonic tonic, final int fifths) {
		final KeySignature result = new KeySignature();
		result.setTonic(tonic);
		if (fifths > 0) {
			for (int i = 0; i < fifths; i++) {
				result.set(SHARP_ORDER[i], Accidental.SHARP);
			}
		} else if (fifths < 0) {
			for (int i = 0; i < -fifths; i++) {
				result.set(FLAT_ORDER[i], Accidental.FLAT);
			}
		}
		return new KeyEntry(label, result);
	}

	private static void paintKeySignature(final PreviewFrame frame, final KeySignature key, final String label) {
		final Graphics2D g = frame.g();
		final MusicFont musicFont = frame.musicFont();
		final int width = frame.width();
		final int height = frame.height();
		final Color foreground = frame.foreground();
		g.setColor(foreground);
		final List<KeySignatureElement.SignatureGlyph> glyphs = KeySignatureElement.computeSignatureGlyphs(key, null,
				ClefType.TREBLE);
		final boolean naturalC = glyphs.isEmpty();
		final int centerY = height / 2;
		final int lineSpacing = 8;
		final int posStep = lineSpacing / 2;
		g.setFont(musicFont.getFont(36));
		final FontMetrics musicMetrics = g.getFontMetrics();
		int staffWidth = 0;
		if (naturalC) {
			staffWidth = musicMetrics.stringWidth(
					Character.toString(musicFont.getGlyph("accidentalNatural").getCharacter()));
		} else {
			for (final KeySignatureElement.SignatureGlyph glyph : glyphs) {
				staffWidth += musicMetrics.stringWidth(Character.toString(accidentalGlyph(musicFont, glyph).getCharacter()))
						+ 2;
			}
		}
		final int staffLeft = 8;
		final int staffRight = staffLeft + Math.max(16, staffWidth + 4);
		for (int line = -2; line <= 2; line++) {
			final int y = centerY + line * lineSpacing;
			g.drawLine(staffLeft, y, staffRight, y);
		}
		if (naturalC) {
			final String natural = Character.toString(musicFont.getGlyph("accidentalNatural").getCharacter());
			g.setColor(ThemeColor.INACTIVE_HIDDEN_NOTATION.getColor());
			g.drawString(natural, staffLeft + 3, centerY - lineSpacing * 2);
			g.setColor(foreground);
		} else {
			double x = staffLeft + 3;
			for (final KeySignatureElement.SignatureGlyph glyph : glyphs) {
				final String glyphString = Character.toString(accidentalGlyph(musicFont, glyph).getCharacter());
				final int y = centerY + lineSpacing * 2 - glyph.pos * posStep;
				g.drawString(glyphString, (int) x, y);
				x += musicMetrics.stringWidth(glyphString) + 2;
			}
		}
		final Font labelFont = new Font(Font.SERIF, Font.PLAIN, Math.max(14, height / 4));
		g.setFont(labelFont);
		final FontMetrics metrics = g.getFontMetrics();
		final int labelX = Math.min(94, width - 44);
		final int labelBaseline = (height + metrics.getAscent() - metrics.getDescent()) / 2;
		g.drawString(label, labelX, labelBaseline);
	}

	private static Glyph accidentalGlyph(final MusicFont musicFont,
			final KeySignatureElement.SignatureGlyph glyph) {
		final String glyphName = switch (glyph.accidental) {
		case NATURAL -> "accidentalNatural";
		case FLAT -> "accidentalFlat";
		case SHARP -> "accidentalSharp";
		default -> throw new IllegalStateException("unexpected accidental: " + glyph.accidental);
		};
		return musicFont.getGlyph(glyphName);
	}


	static List<List<InsertChoicePopup.Choice<TimeChoice>>> timeSignatureRows(final ApplicationContext context) {
		final MusicFont musicFont = context.getMusicFont();
		final List<List<InsertChoicePopup.Choice<TimeChoice>>> rows = new ArrayList<>();
		rows.add(timeRow(time(musicFont, 4, NoteDuration.QUARTER), time(musicFont, TimeSig.COMMON_TIME),
				time(musicFont, 6, NoteDuration.EIGHTH)));
		rows.add(timeRow(time(musicFont, 2, NoteDuration.HALF), time(musicFont, TimeSig.ALLA_BREVE),
				time(musicFont, 9, NoteDuration.EIGHTH)));
		rows.add(timeRow(time(musicFont, 3, NoteDuration.QUARTER), time(musicFont, 3, NoteDuration.HALF),
				time(musicFont, 12, NoteDuration.EIGHTH)));
		rows.add(timeRow(time(musicFont, 2, NoteDuration.QUARTER), time(musicFont, 3, NoteDuration.EIGHTH),
				customTime(musicFont)));
		return rows;
	}

	private static List<InsertChoicePopup.Choice<TimeChoice>> timeRow(
			final InsertChoicePopup.Choice<TimeChoice>... choices) {
		return Arrays.asList(choices);
	}

	private static InsertChoicePopup.Choice<TimeChoice> time(final MusicFont musicFont, final int beats,
			final NoteDuration beatValue) {
		final TimeSignature element = new TimeSignature();
		element.setSig(TimeSig.STANDARD);
		element.setBeats(beats);
		element.setBeatValue(beatValue);
		return new InsertChoicePopup.Choice<>(new TimeChoice(element, false),
				(g, width, height, foreground) -> paintTimeSignature(new PreviewFrame(g, musicFont, width, height, foreground),
						element));
	}

	private static InsertChoicePopup.Choice<TimeChoice> time(final MusicFont musicFont, final TimeSig sig) {
		final TimeSignature element = new TimeSignature();
		element.setSig(sig);
		return new InsertChoicePopup.Choice<>(new TimeChoice(element, false),
				(g, width, height, foreground) -> paintTimeSignature(new PreviewFrame(g, musicFont, width, height, foreground),
						element));
	}

	private static InsertChoicePopup.Choice<TimeChoice> customTime(final MusicFont musicFont) {
		return new InsertChoicePopup.Choice<>(new TimeChoice(null, true),
				(g, width, height, foreground) -> paintCustomTimeSignature(
						new PreviewFrame(g, musicFont, width, height, foreground)));
	}

	private static void paintCustomTimeSignature(final PreviewFrame frame) {
		final Graphics2D g = frame.g();
		final MusicFont musicFont = frame.musicFont();
		final int width = frame.width();
		final int height = frame.height();
		g.setColor(frame.foreground());
		final String numerator = EditorUtils.getGlyphsNumber(4, "timeSig", musicFont);
		final String denominator = EditorUtils.getGlyphsNumber(4, "timeSig", musicFont);
		final Font dotsFont = new Font(Font.SERIF, Font.PLAIN, Math.max(12, height / 2 - 8));
		g.setFont(dotsFont);
		final FontMetrics dotsMetrics = g.getFontMetrics();
		final String dots = "\u2026";
		final int dotsWidth = dotsMetrics.stringWidth(dots);
		final int dotsLeft = width - dotsWidth - 6;
		drawTimePair(frame, numerator, denominator, Math.max(1, dotsLeft - 4));
		g.setFont(dotsFont);
		g.drawString(dots, dotsLeft, (height + dotsMetrics.getAscent() - dotsMetrics.getDescent()) / 2);
	}

	private static void paintTimeSignature(final PreviewFrame frame, final TimeSignature element) {
		final Graphics2D g = frame.g();
		final MusicFont musicFont = frame.musicFont();
		g.setColor(frame.foreground());
		if (element.getSig() != TimeSig.STANDARD) {
			final String glyphName = element.getSig() == TimeSig.COMMON_TIME ? "timeSigCommon" : "timeSigCutCommon";
			final String text = Character.toString(musicFont.getGlyph(glyphName).getCharacter());
			drawVisualCentered(frame, text, 0.9, 6);
			return;
		}
		final String numerator = EditorUtils.getGlyphsNumber(element.getBeats(), "timeSig", musicFont);
		final String denominator = EditorUtils.getGlyphsNumber(beatValueDigits(element.getBeatValue()), "timeSig",
				musicFont);
		drawTimePair(frame, numerator, denominator, frame.width());
	}

	private static void drawVisualCentered(final PreviewFrame frame, final String text, final double scale,
			final int padding) {
		final Graphics2D g = frame.g();
		final MusicFont musicFont = frame.musicFont();
		final int width = frame.width();
		final int height = frame.height();
		final FontRenderContext frc = g.getFontRenderContext();
		Font font = musicFont.getFont(height * scale);
		GlyphVector gv = font.createGlyphVector(frc, text);
		Rectangle2D bounds = gv.getVisualBounds();
		final double maxHeight = height - padding * 2.0;
		if (bounds.getHeight() > maxHeight) {
			font = musicFont.getFont(height * scale * maxHeight / bounds.getHeight());
			gv = font.createGlyphVector(frc, text);
			bounds = gv.getVisualBounds();
		}
		final double maxWidth = width - padding * 2.0;
		if (bounds.getWidth() > maxWidth) {
			final double resolvedScale = height * scale * maxWidth / bounds.getWidth();
			font = musicFont.getFont(resolvedScale);
			gv = font.createGlyphVector(frc, text);
			bounds = gv.getVisualBounds();
		}
		g.drawGlyphVector(gv, (float) ((width - bounds.getWidth()) / 2 - bounds.getX()),
				(float) ((height - bounds.getHeight()) / 2 - bounds.getY()));
	}

	private static void drawTimePair(final PreviewFrame frame, final String numerator, final String denominator,
			final int width) {
		final Graphics2D g = frame.g();
		final MusicFont musicFont = frame.musicFont();
		final int height = frame.height();
		final FontRenderContext frc = g.getFontRenderContext();
		final int padding = 5;
		double fontPixels = height * 0.58;
		Font font = musicFont.getFont(fontPixels);
		GlyphVector ngv = font.createGlyphVector(frc, numerator);
		GlyphVector dgv = font.createGlyphVector(frc, denominator);
		Rectangle2D nb = ngv.getVisualBounds();
		Rectangle2D db = dgv.getVisualBounds();
		final double gap = Math.max(1.0, height * 0.02);
		double total = nb.getHeight() + db.getHeight() + gap;
		final double maxHeight = height - padding * 2.0;
		final double maxWidth = width - padding * 2.0;
		final double maxSingleWidth = Math.max(nb.getWidth(), db.getWidth());
		double scale = 1.0;
		if (total > maxHeight) {
			scale = Math.min(scale, maxHeight / total);
		}
		if (maxSingleWidth > maxWidth) {
			scale = Math.min(scale, maxWidth / maxSingleWidth);
		}
		if (scale < 1.0) {
			fontPixels *= scale;
			font = musicFont.getFont(fontPixels);
			ngv = font.createGlyphVector(frc, numerator);
			dgv = font.createGlyphVector(frc, denominator);
			nb = ngv.getVisualBounds();
			db = dgv.getVisualBounds();
			total = nb.getHeight() + db.getHeight() + gap;
		}
		final double top = (height - total) / 2;
		g.drawGlyphVector(ngv, (float) ((width - nb.getWidth()) / 2 - nb.getX()),
				(float) (top - nb.getY()));
		final double denominatorTop = top + nb.getHeight() + gap;
		g.drawGlyphVector(dgv, (float) ((width - db.getWidth()) / 2 - db.getX()),
				(float) (denominatorTop - db.getY()));
	}

	private static int beatValueDigits(final NoteDuration beatValue) {
		return switch (beatValue) {
		case WHOLE -> 1;
		case HALF -> 2;
		case QUARTER -> 4;
		case EIGHTH -> 8;
		case SIXTEENTH -> 16;
		case THIRTY_SECOND -> 32;
		case SIXTY_FOURTH -> 64;
		};
	}

}
