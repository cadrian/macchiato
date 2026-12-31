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
package net.cadrian.macchiatogui.script.plugin;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Translates the legacy NWC StaffSymbols/StaffCueSymbols character repertoire
 * (ASCII mapped to U+F0xx in NWC's NWC2STDA font, plus direct U+F0xx codepoints)
 * to bundled SMuFL glyphs in Bravura. Only NWC-compatible object plugins use this
 * mapping; Macchiato must keep working without NWC installed.
 */
public final class NwcSymbolMap {

	private static final Map<Integer, Character> MAP = new HashMap<>();

	static {
		MAP.put(0xF020, ' '); // blank / spacer
		MAP.put(0xF026, '\uE567'); // ornamentTurn
		MAP.put(0xF027, '\uE4D1'); // caesura
		MAP.put(0xF028, '\uE0F5'); // noteheadParenthesisLeft
		MAP.put(0xF029, '\uE0F6'); // noteheadParenthesisRight
		MAP.put(0xF02B, '\uE08C'); // timeSigPlus
		MAP.put(0xF02D, '\uE59D'); // ornamentZigZagLineNoRightEnd
		MAP.put(0xF030, '\uE080'); // timeSig0
		MAP.put(0xF031, '\uE081'); // timeSig1
		MAP.put(0xF032, '\uE082'); // timeSig2
		MAP.put(0xF033, '\uE083'); // timeSig3
		MAP.put(0xF034, '\uE084'); // timeSig4
		MAP.put(0xF035, '\uE085'); // timeSig5
		MAP.put(0xF036, '\uE086'); // timeSig6
		MAP.put(0xF037, '\uE087'); // timeSig7
		MAP.put(0xF038, '\uE088'); // timeSig8
		MAP.put(0xF039, '\uE089'); // timeSig9
		MAP.put(0xF03A, '\uE4A9'); // articStaccatissimoWedgeBelow
		MAP.put(0xF03B, '\uE4A8'); // articStaccatissimoWedgeAbove
		MAP.put(0xF03C, '\uE610'); // stringsDownBow
		MAP.put(0xF03D, '\uE014'); // staff5Lines
		MAP.put(0xF03E, '\uE612'); // stringsUpBow
		MAP.put(0xF040, '\uE4AD'); // articMarcatoBelow
		MAP.put(0xF041, '\uE4A0'); // articAccentAbove
		MAP.put(0xF042, '\uE4AC'); // articMarcatoAbove
		MAP.put(0xF043, '\uE4A4'); // articTenutoAbove
		MAP.put(0xF044, '\uE08A'); // timeSigCommon
		MAP.put(0xF045, '\uE08B'); // timeSigCutCommon
		MAP.put(0xF046, '\uE1D3'); // noteHalfUp
		MAP.put(0xF047, '\uE1D5'); // noteQuarterUp
		MAP.put(0xF048, '\uE1D7'); // note8thUp
		MAP.put(0xF049, '\uE4CE'); // breathMarkComma
		MAP.put(0xF04A, '\uE043'); // repeatDots
		MAP.put(0xF04B, '\uE7FF'); // pictCenter2
		MAP.put(0xF04C, '\uE61F'); // stringsOverpressureNoDirection
		MAP.put(0xF04D, '\uE888'); // tuplet8
		MAP.put(0xF04E, '\uE5BD'); // ornamentPrecompTrillWithMordent
		MAP.put(0xF04F, '\uE624'); // stringsThumbPosition
		MAP.put(0xF050, '\uE52A'); // dynamicPPP
		MAP.put(0xF051, '\uE52B'); // dynamicPP
		MAP.put(0xF052, '\uE520'); // dynamicPiano
		MAP.put(0xF053, '\uE52C'); // dynamicMP
		MAP.put(0xF054, '\uE52D'); // dynamicMF
		MAP.put(0xF055, '\uE522'); // dynamicForte
		MAP.put(0xF056, '\uE52F'); // dynamicFF
		MAP.put(0xF057, '\uE530'); // dynamicFFF
		MAP.put(0xF058, '\uE0A9'); // noteheadXBlack
		MAP.put(0xF059, '\uE0DD'); // noteheadDiamondWhite
		MAP.put(0xF05A, '\uE0DB'); // noteheadDiamondBlack
		MAP.put(0xF05B, '\uE0A0'); // noteheadDoubleWhole
		MAP.put(0xF05C, ' '); // blank / spacer
		MAP.put(0xF05D, '\uE120'); // noteheadClusterSquareWhite
		MAP.put(0xF05F, ' '); // blank / spacer
		MAP.put(0xF060, '\uE566'); // ornamentTrill
		MAP.put(0xF061, '\uE050'); // gClef
		MAP.put(0xF062, '\uE062'); // fClef
		MAP.put(0xF063, '\uE05C'); // cClef
		MAP.put(0xF064, '\uE262'); // accidentalSharp
		MAP.put(0xF065, '\uE261'); // accidentalNatural
		MAP.put(0xF066, '\uE260'); // accidentalFlat
		MAP.put(0xF067, '\uE263'); // accidentalDoubleSharp
		MAP.put(0xF068, '\uE264'); // accidentalDoubleFlat
		MAP.put(0xF069, '\uE0A2'); // noteheadWhole
		MAP.put(0xF06A, '\uE0A3'); // noteheadHalf
		MAP.put(0xF06B, '\uE0A4'); // noteheadBlack
		MAP.put(0xF06C, '\uE4E3'); // restWhole
		MAP.put(0xF06D, '\uE4E4'); // restHalf
		MAP.put(0xF06E, '\uE4E5'); // restQuarter
		MAP.put(0xF06F, '\uE4E6'); // rest8th
		MAP.put(0xF070, '\uE4E7'); // rest16th
		MAP.put(0xF071, '\uE4E8'); // rest32nd
		MAP.put(0xF072, '\uE4E9'); // rest64th
		MAP.put(0xF073, '\uE883'); // tuplet3
		MAP.put(0xF074, '\uE4C1'); // fermataBelow
		MAP.put(0xF075, '\uE650'); // keyboardPedalPed
		MAP.put(0xF076, '\uE655'); // keyboardPedalUp
		MAP.put(0xF077, '\uE048'); // coda
		MAP.put(0xF078, '\uE047'); // segno
		MAP.put(0xF079, '\uE4C0'); // fermataAbove
		MAP.put(0xF07A, '\uE1E7'); // augmentationDot
		MAP.put(0xF07B, '\uE4E2'); // restDoubleWhole
		MAP.put(0xF07C, '\uE583'); // ornamentVerticalLine
		MAP.put(0xF07D, ' '); // blank / spacer
		MAP.put(0xF07E, '\uEAA4'); // wiggleTrill
		MAP.put(0xF082, '\uE240'); // flag8thUp
		MAP.put(0xF083, '\uE242'); // flag16thUp
		MAP.put(0xF084, '\uE244'); // flag32ndUp
		MAP.put(0xF085, '\uE246'); // flag64thUp
		MAP.put(0xF087, '\uE241'); // flag8thDown
		MAP.put(0xF088, '\uE243'); // flag16thDown
		MAP.put(0xF089, '\uE245'); // flag32ndDown
		MAP.put(0xF08A, '\uE247'); // flag64thDown
		MAP.put(0xF090, '\uE0BD'); // noteheadTriangleUpWhite
		MAP.put(0xF091, '\uE0BE'); // noteheadTriangleUpBlack
		MAP.put(0xF092, '\uE0CA'); // noteheadMoonWhite
		MAP.put(0xF093, '\uE0CB'); // noteheadMoonBlack
		MAP.put(0xF094, '\uE0DD'); // noteheadDiamondWhite
		MAP.put(0xF095, '\uE0DB'); // noteheadDiamondBlack
		MAP.put(0xF096, '\uE0C8'); // noteheadTriangleUpRightWhite
		MAP.put(0xF097, '\uE0C9'); // noteheadTriangleUpRightBlack
		MAP.put(0xF098, '\uE0BF'); // noteheadTriangleLeftWhite
		MAP.put(0xF099, '\uE0C0'); // noteheadTriangleLeftBlack
		MAP.put(0xF09A, '\uE114'); // noteheadRoundWhite
		MAP.put(0xF09B, '\uE113'); // noteheadRoundBlack
		MAP.put(0xF09C, '\uE0B8'); // noteheadSquareWhite
		MAP.put(0xF09D, '\uE0B9'); // noteheadSquareBlack
		MAP.put(0xF09E, '\uE0CC'); // noteheadTriangleRoundDownWhite
		MAP.put(0xF09F, '\uE0CD'); // noteheadTriangleRoundDownBlack
	}

	private NwcSymbolMap() {
	}

	public static boolean isSymbolFontClass(final String styleKey) {
		return "StaffSymbols".equals(styleKey) || "StaffCueSymbols".equals(styleKey);
	}

	public static boolean isNwcSymbolFontName(final String family) {
		if (family == null) {
			return false;
		}
		final String normalized = family.trim().toLowerCase(Locale.ENGLISH);
		return "nwc2stda".equals(normalized) || "nwc2stdastaffsymbols".equals(normalized);
	}

	public static String translate(final String text) {
		if (text == null || text.isEmpty()) {
			return text;
		}
		StringBuilder result = null;
		for (int i = 0; i < text.length(); i++) {
			final char ch = text.charAt(i);
			final int key;
			if (ch >= 0xF020 && ch <= 0xF09F) {
				key = ch;
			} else if (ch >= 0x20 && ch <= 0x7E) {
				key = 0xF000 | ch;
			} else if (ch >= 0x80 && ch <= 0x9F) {
				key = 0xF000 | ch;
			} else {
				key = ch;
			}
			final Character mapped = MAP.get(key);
			if (mapped != null) {
				if (result == null) {
					result = new StringBuilder(text.length());
					result.append(text, 0, i);
				}
				result.append(mapped.charValue());
			} else if (result != null) {
				result.append(ch);
			}
		}
		return result == null ? text : result.toString();
	}

}
