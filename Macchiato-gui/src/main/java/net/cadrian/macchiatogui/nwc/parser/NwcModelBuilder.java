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
package net.cadrian.macchiatogui.nwc.parser;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.cadrian.macchiato.common.parser.ParserException;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.BoundaryStyle;
import net.cadrian.macchiatogui.nwc.model.BarNumbers;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.BeamPosition;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefOctaveShift;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicVariance;
import net.cadrian.macchiatogui.nwc.model.DynamicVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.DynamicStyle;
import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.Editor;
import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.FlowStyle;
import net.cadrian.macchiatogui.nwc.model.Ending;
import net.cadrian.macchiatogui.nwc.model.EndingBar;
import net.cadrian.macchiatogui.nwc.model.Font;
import net.cadrian.macchiatogui.nwc.model.Fonts;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.LyricsAlignment;
import net.cadrian.macchiatogui.nwc.model.LyricSyllableMode;
import net.cadrian.macchiatogui.nwc.model.LyricsPlacement;
import net.cadrian.macchiatogui.nwc.model.Margins;
import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.MarkerTarget;
import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.MpcController;
import net.cadrian.macchiatogui.nwc.model.MpcPoint;
import net.cadrian.macchiatogui.nwc.model.MpcStyle;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.PageFormatMode;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SlurDirection;
import net.cadrian.macchiatogui.nwc.model.SongInfo;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;
import net.cadrian.macchiatogui.nwc.model.StaffLabels;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.TempoVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.TextPlacement;
import net.cadrian.macchiatogui.nwc.model.TieDirection;
import net.cadrian.macchiatogui.nwc.model.TimeSig;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.Tonic;
import net.cadrian.macchiatogui.nwc.model.TupletPosition;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.UserObjectClass;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.parser.NwcTextValue.Type;

public class NwcModelBuilder {

	private static final Pattern STANDARD_TIME_SIGNATURE = Pattern.compile("(?<num>\\d+)/(?<den>2|4|8|16|32)");
	private static final Pattern POSITION = Pattern
			.compile("(?<accidental>[nb#xv])?(?<position>-?\\d+(\\.\\d+)?)(?<extra>[)^]*)");

	private static final String ERROR_INVALID_TYPE = "Invalid type";
	private static final String ERROR_INVALID_VALUE = "Invalid value";

	private final String filename;

	public NwcModelBuilder(final String filename) {
		this.filename = filename;
	}

	public Score read() throws IOException {
		final NwcTextParser parser = new NwcTextParser(filename);
		final NwcText text = parser.parse();
		final Score result = parseNwcText(text);
		try {
			result.setSourceDocument(NwctxtDocument.parse(Path.of(filename)));
		} catch (final RuntimeException e) {
			// programmatic/diagnostic inputs need not be a full lose-less nwctxt document
		}
		return result;
	}

	private Score parseNwcText(final NwcText text) {
		final Score result = new Score(text.getHeader());
		int i = 0;
		while (i < text.size()) {
			final NwcTextElement element = text.get(i);
			switch (element.getElementType()) {
			case "Editor":
				parseEditorElement(result.getProperties().getEditor(), element);
				i++;
				break;
			case "SongInfo":
				parseSongInfoElement(result.getProperties().getSongInfo(), element);
				i++;
				break;
			case "PgSetup":
				parsePageSetupElement(result.getProperties().getPageSetup(), element);
				i++;
				break;
			case "PgMargins":
				parsePageMarginsElement(result.getProperties().getPageSetup().getMargins(), element);
				i++;
				break;
			case "Font":
				parseFontElement(result.getProperties().getPageSetup().getFonts(), element);
				i++;
				break;
			case "AddStaff":
				final int o = i;
				i = parseStaff(text, result, o, result.getProperties().getPageSetup().getStartingBar());
				if (i == o) {
					throw new ParserException(
							element.getStartPosition().error("Parse error: parser stuck at line " + i));
				}
				break;
			default:
				throw new ParserException(
						element.getStartPosition().error("Unexpected element: " + element.getElementType()));
			}
		}
		result.getProperties().getPageSetup().setPageFormatMode(PageFormatMode.NWC_COMPAT);
		return result;
	}

	private void parseEditorElement(final Editor editor, final NwcTextElement element) {
		final NwcTextValue activeStaff = element.getValue("ActiveStaff");
		if (activeStaff != null) {
			editor.setActiveStaff(getInteger(activeStaff));
		}
		final NwcTextValue caretIndex = element.getValue("CaretIndex");
		if (caretIndex != null) {
			editor.setCaretIndex(getInteger(caretIndex));
		}
		final NwcTextValue caretPos = element.getValue("CaretPos");
		if (caretPos != null) {
			editor.setCaretPos(getInteger(caretPos));
		}
	}

	private void parseSongInfoElement(final SongInfo songInfo, final NwcTextElement element) {
		final NwcTextValue title = element.getValue("Title");
		if (title != null) {
			songInfo.setTitle(getString(title));
		}
		final NwcTextValue author = element.getValue("Author");
		if (author != null) {
			songInfo.setAuthor(getString(author));
		}
		final NwcTextValue lyricist = element.getValue("Lyricist");
		if (lyricist != null) {
			songInfo.setLyricist(getString(lyricist));
		}
		final NwcTextValue copyright1 = element.getValue("Copyright1");
		if (copyright1 != null) {
			songInfo.setCopyright1(getString(copyright1));
		}
		final NwcTextValue copyright2 = element.getValue("Copyright2");
		if (copyright2 != null) {
			songInfo.setCopyright2(getString(copyright2));
		}
		final NwcTextValue comments = element.getValue("Comments");
		if (comments != null) {
			songInfo.setComments(getString(comments));
		}
	}

	private void parsePageSetupElement(final PageSetup pageSetup, final NwcTextElement element) {
		final NwcTextValue staffSize = element.getValue("StaffSize");
		if (staffSize != null) {
			pageSetup.setStaffSize(getFloat(staffSize));
		}
		final NwcTextValue zoom = element.getValue("Zoom");
		if (zoom != null) {
			pageSetup.setZoom(getInteger(zoom));
		}
		final NwcTextValue titlePage = element.getValue("TitlePage");
		if (titlePage != null) {
			pageSetup.setTitlePage(getBoolean(titlePage));
		}
		final NwcTextValue justifyVertically = element.getValue("JustifyVertically");
		if (justifyVertically != null) {
			pageSetup.setJustifyVertically(getBoolean(justifyVertically));
		}
		final NwcTextValue printSystemSepMark = element.getValue("PrintSystemSepMark");
		if (printSystemSepMark != null) {
			pageSetup.setPrintSystemSeparatorMark(getBoolean(printSystemSepMark));
		}
		final NwcTextValue extendLastSystem = element.getValue("ExtendLastSystem");
		if (extendLastSystem != null) {
			pageSetup.setExtendLastSystem(getBoolean(extendLastSystem));
		}
		final NwcTextValue durationPadding = element.getValue("DurationPadding");
		if (durationPadding != null) {
			pageSetup.setDurationPadding(getBoolean(durationPadding));
		}
		final NwcTextValue pageNumbers = element.getValue("PageNumbers");
		if (pageNumbers != null) {
			pageSetup.setPageNumbers(getInteger(pageNumbers));
		}
		final NwcTextValue staffLabels = element.getValue("StaffLabels");
		if (staffLabels != null) {
			final StaffLabels value = StaffLabels.of(getSpecial(staffLabels));
			if (value == null) {
				throw new ParserException(staffLabels.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			pageSetup.setStaffLabels(value);
		}
		final NwcTextValue barNumbers = element.getValue("BarNumbers");
		if (barNumbers != null) {
			final BarNumbers value = BarNumbers.of(getSpecial(barNumbers));
			if (value == null) {
				throw new ParserException(barNumbers.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			pageSetup.setBarNumbers(value);
		}
		final NwcTextValue startingBar = element.getValue("StartingBar");
		if (startingBar != null) {
			pageSetup.setStartingBar(getInteger(startingBar));
		}
		final NwcTextValue allowLayering = element.getValue("AllowLayering");
		if (allowLayering != null) {
			pageSetup.setAllowLayering(getBoolean(allowLayering));
		}
		final NwcTextValue notationTypeface = element.getValue("NotationTypeface");
		if (notationTypeface != null) {
			pageSetup.setNotationTypeface(getString(notationTypeface));
		}
		final NwcTextValue proportional = element.getValue("ProportionallyScaleStaffFonts");
		if (proportional != null) {
			pageSetup.setProportionallyScaleStaffFonts(getBoolean(proportional));
		}
	}

	private void parsePageMarginsElement(final Margins margins, final NwcTextElement element) {
		final NwcTextValue left = element.getValue("Left");
		if (left != null) {
			margins.setLeft(getFloat(left));
		}
		final NwcTextValue top = element.getValue("Top");
		if (top != null) {
			margins.setTop(getFloat(top));
		}
		final NwcTextValue right = element.getValue("Right");
		if (right != null) {
			margins.setRight(getFloat(right));
		}
		final NwcTextValue bottom = element.getValue("Bottom");
		if (bottom != null) {
			margins.setBottom(getFloat(bottom));
		}
		final NwcTextValue mirror = element.getValue("Mirror");
		if (mirror != null) {
			margins.setMirror(getBoolean(mirror));
		}
	}

	private void parseFontElement(final Fonts fonts, final NwcTextElement element) {
		final Font font;
		final NwcTextValue style = element.getValue("Style");
		if (style == null) {
			throw new ParserException(element.getStartPosition().error("Missing font Style"));
		}
		font = fonts.getFont(getSpecial(style));
		final NwcTextValue typeface = element.getValue("Typeface");
		if (typeface == null) {
			throw new ParserException(element.getStartPosition().error("Missing font Typeface"));
		}
		font.setTypeface(getString(typeface));
		final NwcTextValue size = element.getValue("Size");
		if (size == null) {
			throw new ParserException(element.getStartPosition().error("Missing font Size"));
		}
		font.setSize(getFloat(size));
		final NwcTextValue bold = element.getValue("Bold");
		if (bold != null) {
			font.setBold(getBoolean(bold));
		}
		final NwcTextValue italic = element.getValue("Italic");
		if (italic != null) {
			font.setItalic(getBoolean(italic));
		}
		final NwcTextValue charSet = element.getValue("CharSet");
		if (charSet != null) {
			font.setCharSet(getInteger(charSet));
		}
	}

	private int parseStaff(final NwcText text, final Score score, int i, final int startingBar) {
		final Staff staff = new Staff();

		parseStaffHeader(staff, text.get(i));
		i++;

		boolean done = false;
		do {
			final NwcTextElement element = text.get(i);
			switch (element.getElementType()) {
			case "StaffProperties":
				parseStaffPropertiesElement(staff.getProperties(), element);
				i++;
				break;
			case "StaffInstrument":
				parseStaffInstrumentElement(staff.getInstrument(), element);
				i++;
				break;
			case "Lyrics":
				parseLyricsElement(staff.getLyrics(), element);
				i++;
				break;
			case "Lyric1", "Lyric2", "Lyric3", "Lyric4", "Lyric5", "Lyric6", "Lyric7", "Lyric8":
				parseLyricsTextElement(staff.getLyrics(), element);
				i++;
				break;
			case "AddStaff":
				done = true;
				break;
			default:
				try {
					parseStaffElement(staff, element);
				} catch (final ParserException e) {
					throw new ParserException(e.getMessage(), e);
				}
				i++;
			}
		} while (i < text.size() && !done);

		score.addStaff(staff);
		return i;
	}

	private void parseStaffHeader(final Staff staff, final NwcTextElement element) {
		final NwcTextValue name = element.getValue("Name");
		if (name != null) {
			staff.setName(getString(name));
		}
		final NwcTextValue label = element.getValue("Label");
		if (label != null) {
			staff.setLabel(getString(label));
		}
		final NwcTextValue labelAbbr = element.getValue("LabelAbbr");
		if (labelAbbr != null) {
			staff.setLabelAbbr(getString(labelAbbr));
		}
		final NwcTextValue group = element.getValue("Group");
		if (group != null) {
			staff.setGroup(getString(group));
		}
	}

	private void parseStaffPropertiesElement(final StaffProperties properties, final NwcTextElement element) {
		final NwcTextValue endingBar = element.getValue("EndingBar");
		if (endingBar != null) {
			final EndingBar value = EndingBar.of(getSpecial(endingBar));
			if (value == null) {
				throw new ParserException(endingBar.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			properties.setEndingBar(value);
		}
		final NwcTextValue visible = element.getValue("Visible");
		if (visible != null) {
			properties.setVisible(getBoolean(visible));
		}
		final NwcTextValue boundaryTop = element.getValue("BoundaryTop");
		if (boundaryTop != null) {
			properties.setBoundaryTop(getInteger(boundaryTop));
		}
		final NwcTextValue boundaryBottom = element.getValue("BoundaryBottom");
		if (boundaryBottom != null) {
			properties.setBoundaryBottom(getInteger(boundaryBottom));
		}
		final NwcTextValue lines = element.getValue("Lines");
		if (lines != null) {
			properties.setLines(getInteger(lines));
		}
		final NwcTextValue withNextStaff = element.getValue("WithNextStaff");
		if (withNextStaff != null) {
			for (final NwcTextSpecial<?> special : getSpecials(withNextStaff)) {
				if (!(special instanceof final NwcTextString opt)) {
					throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
				}
				switch (opt.getValue()) {
				case "Bracket":
					properties.getWithNextStaff().setBracket(true);
					break;
				case "Brace":
					properties.getWithNextStaff().setBrace(true);
					break;
				case "ConnectBars":
					properties.getWithNextStaff().setConnectBars(true);
					break;
				case "Layer":
					properties.getWithNextStaff().setLayer(true);
					break;
				default:
					throw new ParserException(opt.getStartPosition().error(ERROR_INVALID_VALUE));
				}
			}
		}
		final NwcTextValue layeredLowerVoiceDotPlacement = element.getValue("LayeredLowerVoiceDotPlacement");
		final NwcTextValue lowerVoiceDotPlacement = layeredLowerVoiceDotPlacement != null ? layeredLowerVoiceDotPlacement
				: element.getValue("LowerVoiceDotPlacement");
		if (lowerVoiceDotPlacement != null) {
			properties.setLayeredLowerVoiceDotPlacement(getBoolean(lowerVoiceDotPlacement));
		}
		final NwcTextValue color = element.getValue("Color");
		if (color != null) {
			properties.setColor(parseColorValue(color));
		}
		final NwcTextValue muted = element.getValue("Muted");
		if (muted != null) {
			properties.setMuted(getBoolean(muted));
		}
		final NwcTextValue volume = element.getValue("Volume");
		if (volume != null) {
			properties.setVolume(getInteger(volume));
		}
		final NwcTextValue stereoPan = element.getValue("StereoPan");
		if (stereoPan != null) {
			properties.setStereoPan(getInteger(stereoPan));
		}
		final NwcTextValue device = element.getValue("Device");
		if (device != null) {
			properties.setDevice(getInteger(device));
		}
		final NwcTextValue channel = element.getValue("Channel");
		if (channel != null) {
			properties.setChannel(getInteger(channel));
		}
	}

	private void parseStaffInstrumentElement(final StaffInstrument instrument, final NwcTextElement element) {
		final NwcTextValue name = element.getValue("Name");
		if (name != null) {
			instrument.setName(getString(name));
		}
		final NwcTextValue patch = element.getValue("Patch");
		if (patch != null) {
			instrument.setPatch(getInteger(patch));
			instrument.setSendPatch(true);
		}
		final NwcTextValue sendPatch = element.getValue("SendPatch");
		if (sendPatch != null) {
			instrument.setSendPatch(getBoolean(sendPatch));
		}
		final NwcTextValue bank = element.getValue("Bank");
		if (bank != null) {
			final List<Integer> bankValues = getIntegers(bank);
			if (bankValues.size() != 2) {
				throw new ParserException(bank.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			instrument.setBankMSB(bankValues.get(0));
			instrument.setBankLSB(bankValues.get(1));
			instrument.setSendBankSelect(true);
		}
		final NwcTextValue sendBankSelect = element.getValue("SendBankSelect");
		if (sendBankSelect != null) {
			instrument.setSendBankSelect(getBoolean(sendBankSelect));
		}
		final NwcTextValue transposition = element.getValue("Trans");
		if (transposition != null) {
			instrument.setTransposition(getInteger(transposition));
		}
		final NwcTextValue pitchBendRange = element.getValue("PitchBendRange");
		if (pitchBendRange != null) {
			instrument.setPitchBendRange(getInteger(pitchBendRange));
			instrument.setPitchBendRangeEnabled(true);
		}
		final NwcTextValue dynVel = element.getValue("DynVel");
		if (dynVel != null) {
			final List<Integer> dynVelValues = getIntegers(dynVel);
			if (dynVelValues.size() != 8) {
				throw new ParserException(dynVel.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			instrument.setDynVel(Dynamics.PIANISSISSIMO, dynVelValues.get(0));
			instrument.setDynVel(Dynamics.PIANISSIMO, dynVelValues.get(1));
			instrument.setDynVel(Dynamics.PIANO, dynVelValues.get(2));
			instrument.setDynVel(Dynamics.MEZZO_PIANO, dynVelValues.get(3));
			instrument.setDynVel(Dynamics.MEZZO_FORTE, dynVelValues.get(4));
			instrument.setDynVel(Dynamics.FORTE, dynVelValues.get(5));
			instrument.setDynVel(Dynamics.FORTISSIMO, dynVelValues.get(6));
			instrument.setDynVel(Dynamics.FORTISSIMIMO, dynVelValues.get(7));
		}
	}

	private void parseLyricsElement(final Lyrics lyrics, final NwcTextElement element) {
		final NwcTextValue placement = element.getValue("Placement");
		if (placement != null) {
			final LyricsPlacement value = LyricsPlacement.of(getSpecial(placement));
			if (value == null) {
				throw new ParserException(placement.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			lyrics.setPlacement(value);
		}
		final NwcTextValue alignment = element.getValue("Align");
		if (alignment != null) {
			final LyricsAlignment value = LyricsAlignment.of(getSpecial(alignment));
			if (value == null) {
				throw new ParserException(alignment.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			lyrics.setAlignment(value);
		}
		final NwcTextValue offset = element.getValue("Offset");
		if (offset != null) {
			lyrics.setOffset(getInteger(offset));
		}
	}

	private void parseLyricsTextElement(final Lyrics lyrics, final NwcTextElement element) {
		final NwcTextValue textValue = element.getValue("Text");
		if (textValue == null) {
			throw new ParserException(element.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		final String text = getString(textValue);
		if (text == null) {
			throw new ParserException(textValue.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		switch (element.getElementType()) {
		case "Lyric1":
			lyrics.setLyrics(0, text);
			break;
		case "Lyric2":
			lyrics.setLyrics(1, text);
			break;
		case "Lyric3":
			lyrics.setLyrics(2, text);
			break;
		case "Lyric4":
			lyrics.setLyrics(3, text);
			break;
		case "Lyric5":
			lyrics.setLyrics(4, text);
			break;
		case "Lyric6":
			lyrics.setLyrics(5, text);
			break;
		case "Lyric7":
			lyrics.setLyrics(6, text);
			break;
		case "Lyric8":
			lyrics.setLyrics(7, text);
			break;
		default:
			throw new ParserException(
					element.getStartPosition().error("Unexpected element: " + element.getElementType()));
		}
	}

	private void parseStaffElement(final Staff staff, final NwcTextElement element) {
		switch (element.getElementType()) {
		case "Bar":
			parseBar(staff, element);
			break;
		case "Boundary":
			parseBoundary(staff, element);
			break;
		case "Chord":
			parseChord(staff, element);
			break;
		case "Clef":
			parseClef(staff, element);
			break;
		case "Dynamic":
			parseDynamic(staff, element);
			break;
		case "DynamicVariance":
			parseDynamicVariance(staff, element);
			break;
		case "Ending":
			parseEnding(staff, element);
			break;
		case "Flow":
			parseFlow(staff, element);
			break;
		case "Instrument":
			parseInstrument(staff, element);
			break;
		case "Key":
			parseKey(staff, element);
			break;
		case "Marker":
			parseMarker(staff, element);
			break;
		case "MPC":
			parseMPC(staff, element);
			break;
		case "Note":
			parseNote(staff, element);
			break;
		case "PerformanceStyle":
			parsePerformanceStyle(staff, element);
			break;
		case "Rest":
			parseRest(staff, element);
			break;
		case "RestChord":
			parseRestChord(staff, element);
			break;
		case "RestMultiBar":
			parseMultiRestBar(staff, element);
			break;
		case "SustainPedal":
			parseSustainPedal(staff, element);
			break;
		case "Tempo":
			parseTempo(staff, element);
			break;
		case "TempoVariance":
			parseTempoVariance(staff, element);
			break;
		case "Text":
			parseText(staff, element);
			break;
		case "TimeSig":
			parseTimeSig(staff, element);
			break;
		case "User":
			parseUser(staff, element);
			break;
		default:
			throw new ParserException(
					element.getStartPosition().error("Unexpected element: " + element.getElementType()));
		}
	}

	private void parseBar(final Staff staff, final NwcTextElement element) {
		final Bar bar = new Bar();
		final NwcTextValue sysBreak = element.getValue("SysBreak");
		if (sysBreak != null) {
			bar.setSysBreak(getBoolean(sysBreak));
		}
		final NwcTextValue xBarCnt = element.getValue("XBarCnt");
		if (xBarCnt != null) {
			bar.setExcludeFromBarCount(getBoolean(xBarCnt));
		}
		final NwcTextValue style = element.getValue("Style");
		if (style != null) {
			final BarStyle bs = BarStyle.of(getSpecial(style));
			if (bs == null) {
				throw new ParserException(style.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			bar.setStyle(bs);
		}
		parseVisibility(bar, element);
		staff.addElement(bar);
	}

	private void parseBoundary(final Staff staff, final NwcTextElement element) {
		final Boundary boundary = new Boundary();
		final NwcTextValue style = element.getValue("Style");
		if (style == null) {
			throw new ParserException(element.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		final BoundaryStyle bs = BoundaryStyle.of(getSpecial(style));
		if (bs == null) {
			throw new ParserException(style.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		boundary.setStyle(bs);
		final NwcTextValue width = element.getValue("Width");
		if (width != null) {
			boundary.setWidth(getInteger(width));
		}
		final NwcTextValue systemConnections = element.getValue("SystemConnections");
		if (systemConnections != null) {
			boundary.setSystemConnections(getBoolean(systemConnections));
		}
		final NwcTextValue newPage = element.getValue("NewPage");
		if (newPage != null) {
			boundary.setNewPage(getBoolean(newPage));
		}
		final NwcTextValue upper = element.getValue("Upper");
		if (upper != null) {
			boundary.setUpper(getInteger(upper));
		}
		final NwcTextValue lower = element.getValue("Lower");
		if (lower != null) {
			boundary.setLower(getInteger(lower));
		}
		parseVisibility(boundary, element, false);
		staff.addElement(boundary);
	}

	private void parseChord(final Staff staff, final NwcTextElement element) {
		final Chord chord = new Chord();
		chord.setDuration(parseDuration(element, chord, false));
		chord.setDuration2(parseDuration(element, chord, true));

		parsePosition(element, chord, false);
		parsePosition(element, chord, true);

		parseNoteOptions(element, chord);

		parseVisibility(chord, element, false);
		staff.addElement(chord);
	}

	private void parseClef(final Staff staff, final NwcTextElement element) {
		final Clef clef = new Clef();
		final NwcTextValue type = element.getValue("Type");
		if (type != null) {
			final ClefType value = ClefType.of(getSpecial(type));
			if (value == null) {
				throw new ParserException(type.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			clef.setType(value);
		}
		final NwcTextValue octaveShift = element.getValue("OctaveShift");
		if (octaveShift != null) {
			final ClefOctaveShift value = ClefOctaveShift.of(getSpecial(octaveShift));
			if (value == null) {
				throw new ParserException(octaveShift.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			clef.setOctaveShift(value);
		}
		parseVisibility(clef, element);
		staff.addElement(clef);
	}

	private void parseDynamic(final Staff staff, final NwcTextElement element) {
		final Dynamic dynamic = new Dynamic();
		final NwcTextValue styleValue = element.getValue("Style");
		if (styleValue == null) {
			throw new ParserException(element.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		final DynamicStyle style = DynamicStyle.of(((NwcTextString) getSpecials(styleValue).get(0)).getValue());
		if (style == null) {
			throw new ParserException(styleValue.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		dynamic.setStyle(style);

		final NwcTextValue opts = element.getValue("Opts");
		if (opts != null) {
			final List<NwcTextSpecial<?>> specials = getSpecials(opts);
			if (specials != null) {
				for (final NwcTextSpecial<?> special : specials) {
					if (special instanceof final NwcTextProperty property) {
						switch (property.getKey()) {
						case "Velocity":
							final int velocity = getInteger(property.getValue());
							dynamic.setVelocityOverride(velocity);
							break;
						case "Volume":
							final int volume = getInteger(property.getValue());
							dynamic.setVolumeOverride(volume < 0 ? null : volume);
							break;
						default:
							throw new ParserException(property.getStartPosition().error(ERROR_INVALID_VALUE));
						}
					} else {
						throw new ParserException(special.getStartPosition().error(ERROR_INVALID_TYPE));
					}
				}
			}
		}

		parseVisibility(dynamic, element);
		staff.addElement(dynamic);
	}

	private void parseDynamicVariance(final Staff staff, final NwcTextElement element) {
		final DynamicVariance variance = new DynamicVariance();
		final NwcTextValue styleValue = element.getValue("Style");
		if (styleValue == null) {
			throw new ParserException(element.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		final DynamicVarianceStyle style = DynamicVarianceStyle.of(getSpecial(styleValue));
		if (style == null) {
			throw new ParserException(styleValue.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		variance.setStyle(style);
		parseVisibility(variance, element);
		staff.addElement(variance);
	}

	private void parseInstrument(final Staff staff, final NwcTextElement element) {
		final InstrumentChange instrumentChange = new InstrumentChange();
		parseStaffInstrumentElement(instrumentChange.getInstrument(), element);
		parseVisibility(instrumentChange, element);
		staff.addElement(instrumentChange);
	}

	private void parseKey(final Staff staff, final NwcTextElement element) {
		final KeySignature key = new KeySignature();
		final NwcTextValue signature = element.getValue("Signature");
		if (signature != null) {
			final List<NwcTextSpecial<?>> sig = getSpecials(signature, Type.SIGNATURE);
			if (sig == null) {
				throw new ParserException(signature.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			for (final NwcTextSpecial<?> special : sig) {
				if (!(special instanceof final NwcTextString tone)) {
					throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
				}
				switch (tone.getValue()) {
				case "A":
					key.setA(Accidental.NATURAL);
					break;
				case "B":
					key.setB(Accidental.NATURAL);
					break;
				case "C":
					key.setC(Accidental.NATURAL);
					break;
				case "D":
					key.setD(Accidental.NATURAL);
					break;
				case "E":
					key.setE(Accidental.NATURAL);
					break;
				case "F":
					key.setF(Accidental.NATURAL);
					break;
				case "G":
					key.setG(Accidental.NATURAL);
					break;
				case "Ab":
					key.setA(Accidental.FLAT);
					break;
				case "Bb":
					key.setB(Accidental.FLAT);
					break;
				case "Cb":
					key.setC(Accidental.FLAT);
					break;
				case "Db":
					key.setD(Accidental.FLAT);
					break;
				case "Eb":
					key.setE(Accidental.FLAT);
					break;
				case "Fb":
					key.setF(Accidental.FLAT);
					break;
				case "Gb":
					key.setG(Accidental.FLAT);
					break;
				case "A#":
					key.setA(Accidental.SHARP);
					break;
				case "B#":
					key.setB(Accidental.SHARP);
					break;
				case "C#":
					key.setC(Accidental.SHARP);
					break;
				case "D#":
					key.setD(Accidental.SHARP);
					break;
				case "E#":
					key.setE(Accidental.SHARP);
					break;
				case "F#":
					key.setF(Accidental.SHARP);
					break;
				case "G#":
					key.setG(Accidental.SHARP);
					break;
				default:
					throw new ParserException(tone.getStartPosition().error(ERROR_INVALID_VALUE));
				}
			}
		}
		final NwcTextValue tonic = element.getValue("Tonic");
		if (tonic != null) {
			final Tonic t = Tonic.valueOf(getSpecial(tonic));
			if (t == null) {
				throw new ParserException(tonic.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			key.setTonic(t);
		}
		parseVisibility(key, element);
		staff.addElement(key);
	}

	private void parseMarker(final Staff staff, final NwcTextElement element) {
		final Marker marker = new Marker();
		final NwcTextValue targetValue = element.getValue("Target");
		if (targetValue != null) {
			final EnumSet<MarkerTarget> targets = EnumSet.noneOf(MarkerTarget.class);
			for (final NwcTextSpecial<?> special : getSpecials(targetValue)) {
				if (!(special instanceof final NwcTextString string)) {
					throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
				}
				final MarkerTarget target = MarkerTarget.of(string.getValue());
				if (target == null) {
					throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
				}
				targets.add(target);
			}
			marker.setTargets(targets);
		}
		parseVisibility(marker, element);
		staff.addElement(marker);
	}

	private void parseFlow(final Staff staff, final NwcTextElement element) {
		final Flow flow = new Flow();
		final NwcTextValue styleValue = element.getValue("Style");
		if (styleValue == null) {
			throw new ParserException(element.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		final FlowStyle style = FlowStyle.of(getSpecial(styleValue));
		if (style == null) {
			throw new ParserException(styleValue.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		flow.setStyle(style);
		final NwcTextValue justifyValue = element.getValue("Justify");
		if (justifyValue != null) {
			final TextJustify justify = TextJustify.of(getSpecial(justifyValue));
			if (justify == null) {
				throw new ParserException(justifyValue.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			flow.setJustify(justify);
		}
		parseVisibility(flow, element);
		staff.addElement(flow);
	}

	private void parseMPC(final Staff staff, final NwcTextElement element) {
		final Mpc mpc = new Mpc();
		final NwcTextValue controller = element.getValue("Controller");
		if (controller != null) {
			final String name = getText(controller);
			final MpcController parsed = MpcController.of(name);
			if (parsed == null) {
				mpc.setRawController(name);
			} else {
				mpc.setController(parsed);
			}
		}
		final NwcTextValue styleValue = element.getValue("Style");
		if (styleValue != null) {
			final MpcStyle style = MpcStyle.of(getText(styleValue));
			if (style == null) {
				throw new ParserException(styleValue.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			mpc.setStyle(style);
		}
		final NwcTextValue timeRes = element.getValue("TimeRes");
		if (timeRes != null) {
			mpc.setTimeResolution(parseMpcTimeResolution(timeRes));
		}
		final NwcTextValue sweepRes = element.getValue("SweepRes");
		if (sweepRes != null) {
			mpc.setSweepResolution(getInteger(sweepRes));
		}
		final NwcTextValue placement = element.getValue("Placement");
		if (placement != null) {
			final TextPlacement value = TextPlacement.of(getText(placement));
			if (value == null) {
				throw new ParserException(placement.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			mpc.setPlacement(value);
		}
		mpc.clearPoints();
		for (int i = 1; i <= 4; i++) {
			final NwcTextValue point = element.getValue("Pt" + i);
			if (point != null) {
				mpc.addPoint(parseMpcPoint(point));
			}
		}
		parseVisibility(mpc, element);
		staff.addElement(mpc);
	}

	private String getText(final NwcTextValue value) {
		return switch (value.getType()) {
		case STRING -> getString(value);
		case SPECIAL -> getSpecial(value);
		default -> throw new ParserException(value.getStartPosition().error(ERROR_INVALID_TYPE));
		};
	}

	private NoteDuration parseMpcTimeResolution(final NwcTextValue value) {
		final String name = getText(value).trim().toLowerCase();
		return switch (name) {
		case "whole" -> NoteDuration.WHOLE;
		case "half" -> NoteDuration.HALF;
		case "quarter" -> NoteDuration.QUARTER;
		case "eighth" -> NoteDuration.EIGHTH;
		case "sixteenth" -> NoteDuration.SIXTEENTH;
		case "thirtysecond", "thirty-second", "thirty_second" -> NoteDuration.THIRTY_SECOND;
		case "sixtyfourth", "sixty-fourth", "sixty_fourth" -> NoteDuration.SIXTY_FOURTH;
		default -> throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
		};
	}

	private MpcPoint parseMpcPoint(final NwcTextValue value) {
		if (value.getType() == Type.NUMBER) {
			final List<BigDecimal> numbers = getBigDecimals(value);
			if (numbers.size() != 2) {
				throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			try {
				return new MpcPoint(numbers.get(0).intValueExact(), numbers.get(1).intValueExact());
			} catch (final ArithmeticException e) {
				throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE), e);
			}
		}
		if (value.getType() == Type.SPECIAL) {
			final List<NwcTextSpecial<?>> specials = getSpecials(value);
			if (specials.size() != 2 || !(specials.get(0) instanceof final NwcTextString offset)
					|| !(specials.get(1) instanceof final NwcTextString controllerValue)) {
				throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			try {
				final Integer timeOffset = offset.getValue() == null || offset.getValue().isBlank() ? null
						: Integer.valueOf(offset.getValue().trim());
				return new MpcPoint(timeOffset, Integer.parseInt(controllerValue.getValue().trim()));
			} catch (final NumberFormatException e) {
				throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE), e);
			}
		}
		throw new ParserException(value.getStartPosition().error(ERROR_INVALID_TYPE));
	}

	private void parseNote(final Staff staff, final NwcTextElement element) {
		final Note note = new Note();
		note.setDuration(parseDuration(element, note, false));

		parseNoteOptions(element, note);

		parseVisibility(note, element);
		staff.addElement(note);
	}

	private void parseNoteOptions(final NwcTextElement element, final SoundingElement soundingElement) {
		final NwcTextValue opts = element.getValue("Opts");
		if (opts != null) {
			final List<NwcTextSpecial<?>> specials = getSpecials(opts);
			if (specials != null) {
				for (final NwcTextSpecial<?> special : specials) {
					if (special instanceof final NwcTextProperty property) {
						switch (property.getKey()) {
						case "Stem":
							final StemDirection stemDirection = StemDirection.of(getSpecial(property.getValue()));
							if (stemDirection == null) {
								throw new ParserException(property.getStartPosition()
										.error(ERROR_INVALID_VALUE + ": " + getSpecial(property.getValue())));
							}
							soundingElement.setStemDirection(stemDirection);
							break;
						case "Beam":
							final BeamPosition beamPosition = BeamPosition.of(getSpecial(property.getValue()));
							if (beamPosition == null) {
								throw new ParserException(property.getStartPosition().error(ERROR_INVALID_VALUE));
							}
							soundingElement.setBeamPosition(beamPosition);
							break;
						case "StemLength":
							soundingElement.setStemLength(getFloat(property.getValue()));
							break;
						case "Slur":
							final SlurDirection slurDirection = SlurDirection.of(getSpecial(property.getValue()));
							if (slurDirection == null) {
								throw new ParserException(property.getStartPosition()
										.error(ERROR_INVALID_VALUE + ": " + getSpecial(property.getValue())));
							}
							soundingElement.setSlurDirection(slurDirection);
							soundingElement.setSlur(true);
							break;
						case "Tie":
							final TieDirection tieDirection = TieDirection.of(getSpecial(property.getValue()));
							if (tieDirection == null) {
								throw new ParserException(property.getStartPosition()
										.error(ERROR_INVALID_VALUE + ": " + getSpecial(property.getValue())));
							}
							soundingElement.setTieDirection(tieDirection);
							soundingElement.setTie(true);
							break;
						case "XNoteSpace":
							soundingElement.setExtraNoteSpace(getFloat(property.getValue()));
							break;
						case "ExtraDotSpace", "XDotSpace":
							soundingElement.setExtraDotSpacing(getFloat(property.getValue()));
							break;
						case "XAccSpace", "ExtraAccidentalSpace":
							soundingElement.setExtraAccidentalSpace(getFloat(property.getValue()));
							break;
						case "NoLegerLines":
							soundingElement.setNoLegerLines(getBoolean(property.getValue()));
							break;
						case "NoteheadColor", "NoteColor", "HeadColor":
							soundingElement.setNoteheadColor(parseColorValue(property.getValue()));
							break;
						case "Notehead", "NoteheadType":
							final NoteheadShape shape = NoteheadShape.of(getSpecial(property.getValue()));
							if (shape == null) {
								throw new ParserException(property.getStartPosition().error(ERROR_INVALID_VALUE));
							}
							soundingElement.setNoteheadShape(shape);
							break;
						case "Lyric":
							final LyricSyllableMode lyricMode = LyricSyllableMode
									.of(getSpecial(property.getValue()));
							if (lyricMode == null) {
								throw new ParserException(property.getStartPosition().error(ERROR_INVALID_VALUE));
							}
							soundingElement.setLyricSyllableMode(lyricMode);
							break;
						default:
							throw new ParserException(property.getStartPosition().error(ERROR_INVALID_VALUE));
						}
					} else if (special instanceof final NwcTextString string) {
						switch (string.getValue()) {
						case "Beam":
							soundingElement.setBeamPosition(BeamPosition.MIDDLE);
							break;
						case "Muted":
							soundingElement.setMuted(true);
							break;
						case "ArticulationsOnStem":
							soundingElement.setArticulationsOnStem(true);
							break;
						case "NoLegerLines":
							soundingElement.setNoLegerLines(true);
							break;
						case "Crescendo":
							soundingElement.setHairPin(HairPin.CRESCENDO);
							break;
						case "Diminuendo":
							soundingElement.setHairPin(HairPin.DIMINUENDO);
							break;
						default:
							throw new ParserException(string.getStartPosition().error(ERROR_INVALID_VALUE));
						}
					} else {
						throw new ParserException(special.getStartPosition().error(ERROR_INVALID_TYPE));
					}
				}
			}
		}
	}

	private void parsePerformanceStyle(final Staff staff, final NwcTextElement element) {
		// TODO Auto-generated method stub

	}

	private void parseRest(final Staff staff, final NwcTextElement element) {
		final Rest rest = new Rest();
		rest.setDuration(parseDuration(element, null, false));

		// The rest position is an option "VertOffset". Because why not.
		final NwcTextValue opts = element.getValue("Opts");
		if (opts != null) {
			final List<NwcTextSpecial<?>> specials = getSpecials(opts);
			if (specials != null) {
				for (final NwcTextSpecial<?> special : specials) {
					if (special instanceof final NwcTextProperty property) {
						switch (property.getKey()) {
						case "VertOffset":
							rest.setPosition(0, getInteger(property.getValue()));
							break;
						case "Slur":
							final SlurDirection slurDirection = SlurDirection.of(getSpecial(property.getValue()));
							if (slurDirection == null) {
								throw new ParserException(property.getStartPosition().error(ERROR_INVALID_VALUE));
							}
							rest.setSlurDirection(slurDirection);
							break;
						case "Lyric":
							final LyricSyllableMode restLyricMode = LyricSyllableMode
									.of(getSpecial(property.getValue()));
							if (restLyricMode == null) {
								throw new ParserException(property.getStartPosition().error(ERROR_INVALID_VALUE));
							}
							rest.setLyricSyllableMode(restLyricMode);
							break;
						case "ExtraDotSpace", "XDotSpace":
							rest.setExtraDotSpacing(getFloat(property.getValue()));
							break;
						default:
							break;
						}
					}
				}
			}
		}

		parseVisibility(rest, element, false);
		staff.addElement(rest);
	}

	private void parseRestChord(final Staff staff, final NwcTextElement element) {
		final RestChord restChord = new RestChord();
		final Chord chord = restChord.getChord();
		chord.setDuration(parseDuration(element, chord, false));
		chord.setDuration2(parseDuration(element, chord, true));
		parsePosition(element, chord, true);
		parseNoteOptions(element, chord);
		parseVisibility(restChord, element);
		staff.addElement(restChord);
	}

	private void parseMultiRestBar(final Staff staff, final NwcTextElement element) {
		final NwcTextValue count = element.getValue("NumBars");
		if (count == null) {
			throw new ParserException(element.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		final MultiRestBar multiRestBar = new MultiRestBar();
		multiRestBar.setBarCount(getInteger(count));
		final NwcTextValue printOnce = element.getValue("PrintOnce");
		if (printOnce != null) {
			multiRestBar.setPrintOnce(getBoolean(printOnce));
		}
		final NwcTextValue whenHidden = element.getValue("WhenHidden");
		if (whenHidden != null) {
			for (final NwcTextSpecial<?> special : getSpecials(whenHidden)) {
				if (!(special instanceof final NwcTextString string)) {
					throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
				}
				switch (string.getValue()) {
				case "ShowBars":
					multiRestBar.setShowBars(true);
					break;
				case "ShowRests":
					multiRestBar.setShowRests(true);
					break;
				default:
					throw new ParserException(string.getStartPosition().error(ERROR_INVALID_VALUE));
				}
			}
		}
		parseVisibility(multiRestBar, element);
		staff.addElement(multiRestBar);
	}

	private void parseSustainPedal(final Staff staff, final NwcTextElement element) {
		final SustainPedal sustain = new SustainPedal();
		final NwcTextValue statusValue = element.getValue("Status");
		if (statusValue != null) {
			final SustainPedal.Status status = SustainPedal.Status
					.of(((NwcTextString) getSpecials(statusValue).get(0)).getValue());
			if (status == null) {
				throw new ParserException(statusValue.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			sustain.setStatus(status);
		}

		parseVisibility(sustain, element);
		staff.addElement(sustain);
	}

	private void parseTempo(final Staff staff, final NwcTextElement element) {
		final Tempo tempo = new Tempo();
		final NwcTextValue bpmValue = element.getValue("Tempo");
		if (bpmValue != null) {
			final int bpm = getInteger(bpmValue);
			tempo.setTempo(bpm);
		}
		final NwcTextValue baseValue = element.getValue("Base");
		if (baseValue != null) {
			final List<NwcTextSpecial<?>> specials = getSpecials(baseValue, Type.DURATION);
			if (specials.isEmpty()) {
				throw new ParserException(element.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			final Duration duration = parseDurationSpecials(specials, null);
			if (duration == null) {
				throw new ParserException(baseValue.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			tempo.setBase(duration);
		}
		final NwcTextValue textValue = element.getValue("Text");
		if (textValue != null) {
			tempo.setText(getString(textValue));
		}
		parsePosition(element, tempo);
		parseVisibility(tempo, element);
		staff.addElement(tempo);
	}

	private void parseTempoVariance(final Staff staff, final NwcTextElement element) {
		final TempoVariance variance = new TempoVariance();
		final NwcTextValue style = element.getValue("Style");
		if (style != null) {
			final TempoVarianceStyle value = TempoVarianceStyle.of(getSpecial(style));
			if (value == null) {
				throw new ParserException(style.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			variance.setStyle(value);
		}
		final NwcTextValue pause = element.getValue("Pause");
		if (pause != null) {
			variance.setPause(getInteger(pause));
		}
		final NwcTextValue justify = element.getValue("Justify");
		if (justify != null) {
			final TextJustify value = TextJustify.of(getSpecial(justify));
			if (value == null) {
				throw new ParserException(justify.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			variance.setJustify(value);
		}
		final NwcTextValue placement = element.getValue("Placement");
		if (placement != null) {
			final TextPlacement value = TextPlacement.of(getSpecial(placement));
			if (value == null) {
				throw new ParserException(placement.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			variance.setPlacement(value);
		}
		parseVisibility(variance, element);
		staff.addElement(variance);
	}

	private void parseText(final Staff staff, final NwcTextElement element) {
		final Text text = new Text();
		final NwcTextValue value = element.getValue("Text");
		if (value != null) {
			text.setText(getString(value));
		}
		final NwcTextValue font = element.getValue("Font");
		if (font != null) {
			text.setFont(getSpecial(font));
		}
		final NwcTextValue scale = element.getValue("Scale");
		if (scale != null) {
			text.setScale(getFloat(scale));
		}
		final NwcTextValue justify = element.getValue("Justify");
		if (justify != null) {
			final TextJustify parsed = TextJustify.of(getSpecial(justify));
			if (parsed == null) {
				throw new ParserException(justify.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			text.setJustify(parsed);
		}
		final NwcTextValue placement = element.getValue("Placement");
		if (placement != null) {
			final TextPlacement parsed = TextPlacement.of(getSpecial(placement));
			if (parsed == null) {
				throw new ParserException(placement.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			text.setPlacement(parsed);
		}
		parseVisibility(text, element);
		staff.addElement(text);
	}

	private void parseTimeSig(final Staff staff, final NwcTextElement element) {
		final TimeSignature timeSignature = new TimeSignature();
		final NwcTextValue signature = element.getValue("Signature");
		if (signature != null) {
			final String sig = getSpecial(signature, Type.SIGNATURE);
			if (sig == null) {
				throw new ParserException(signature.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			final TimeSig timeSig = TimeSig.of(sig);
			if (timeSig == null) {
				timeSignature.setSig(TimeSig.STANDARD);
				final Matcher m = STANDARD_TIME_SIGNATURE.matcher(sig);
				if (!m.matches()) {
					throw new ParserException(signature.getStartPosition().error(ERROR_INVALID_VALUE));
				}
				timeSignature.setBeats(Integer.parseInt(m.group("num")));
				timeSignature.setBeatValue(NoteDuration.of(Integer.parseInt(m.group("den"))));
			} else {
				timeSignature.setSig(timeSig);
			}
		}
		parseVisibility(timeSignature, element);
		staff.addElement(timeSignature);
	}

	private void parseUser(final Staff staff, final NwcTextElement element) {
		final String objectType = element.getTag();
		if (objectType == null || objectType.isBlank()) {
			throw new ParserException(element.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		final UserObject user = new UserObject();
		user.setObjectType(objectType);
		for (final Map.Entry<String, NwcTextValue> entry : element.getValues().entrySet()) {
			final String key = entry.getKey();
			final NwcTextValue value = entry.getValue();
			switch (key) {
			case "Class" -> {
				final String className = getText(value);
				final UserObjectClass objectClass = UserObjectClass.of(className);
				if (objectClass == null) {
					throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
				}
				user.setObjectClass(objectClass);
			}
			case "Pos", "Visibility", "Wide", "Color" -> {
				// common VisibleElement fields are parsed below
			}
			default -> user.setProperty(key, NwctxtWriter.valueText(value));
			}
		}
		parseVisibility(user, element);
		staff.addElement(user);
	}

	private void parseEnding(final Staff staff, final NwcTextElement element) {
		final Ending ending = new Ending();
		ending.setNwcCompat(true);
		final NwcTextValue endings = element.getValue("Endings");
		if (endings != null) {
			final List<NwcTextSpecial<?>> specials = getSpecials(endings);
			final List<String> tokens = new ArrayList<>(specials.size());
			for (final NwcTextSpecial<?> special : specials) {
				if (!(special instanceof final NwcTextString string)) {
					throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
				}
				tokens.add(string.getValue());
			}
			ending.setEndings(tokens);
		}
		parseVisibility(ending, element, false);
		final NwcTextValue closedBracket = element.getValue("ClosedBracket");
		if (closedBracket != null) {
			ending.setClosedBracket(getBoolean(closedBracket));
		}
		staff.addElement(ending);
	}

	private Duration parseDuration(final NwcTextElement element, final SoundingElement soundingElement,
			final boolean isDur2) {
		final NwcTextValue durValue = element.getValue(isDur2 ? "Dur2" : "Dur");
		if (durValue == null) {
			if (isDur2) {
				return null;
			}
			throw new ParserException(element.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		final List<NwcTextSpecial<?>> specials = getSpecials(durValue, Type.DURATION);
		if (specials.isEmpty()) {
			throw new ParserException(element.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		return parseDurationSpecials(specials, soundingElement);
	}

	public Duration parseDurationSpecials(final List<NwcTextSpecial<?>> durationSpecials,
			final SoundingElement soundingElement) {
		final Duration duration = new Duration();
		if (!(durationSpecials.get(0) instanceof NwcTextString)) {
			throw new ParserException(durationSpecials.get(0).getStartPosition().error(ERROR_INVALID_VALUE));
		}
		final NoteDuration dur = NoteDuration.of(((NwcTextString) durationSpecials.get(0)).getValue());
		if (dur == null) {
			throw new ParserException(durationSpecials.get(0).getStartPosition().error(ERROR_INVALID_VALUE));
		}
		for (int i = 1; i < durationSpecials.size(); i++) {
			final NwcTextSpecial<?> special = durationSpecials.get(i);
			if (special instanceof final NwcTextString opt) {
				switch (opt.getValue()) {
				case "Slur":
					if (soundingElement != null) {
						soundingElement.setSlur(true);
					}
					break;
				case "Dotted":
					duration.setDotted(1);
					break;
				case "DblDotted":
					duration.setDotted(2);
					break;
				case "Triplet":
					duration.setTupletDivisor(3);
					duration.setTupletTime(2);
					duration.setTupletPosition(TupletPosition.MIDDLE);
					break;
				default:
					if (soundingElement == null) {
						throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
					}
					final Articulation articulation = Articulation.of(opt.getValue());
					if (articulation == null) {
						throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
					}
					if (articulation == Articulation.SLUR) {
						// slur is not a played/drawn articulation, it drives the
						// slur arc and playback duration
						soundingElement.setSlur(true);
					} else {
						soundingElement.addArticulation(articulation);
					}
					break;
				}
			} else if (special instanceof final NwcTextProperty prop) {
				switch (prop.getKey()) {
				case "Triplet":
					duration.setTupletDivisor(3);
					duration.setTupletTime(2);
					@SuppressWarnings("unchecked")
					final List<NwcTextSpecial<?>> pos = (List<NwcTextSpecial<?>>) prop.getValue().getValue();
					if (pos == null || pos.size() != 1 || !(pos.get(0) instanceof final NwcTextString string)) {
						throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
					}
					final TupletPosition position = TupletPosition.of(string.getValue());
					if (position == null) {
						throw new ParserException(string.getStartPosition().error(ERROR_INVALID_VALUE));
					}
					duration.setTupletPosition(position);
					break;
				default:
					throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
				}
			} else {
				throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
			}
		}
		duration.setDuration(dur);
		return duration;
	}

	private void parsePosition(final NwcTextElement element, final VisibleElement visibleElement) {
		parsePosition(element, visibleElement, false);
	}

	private void parsePosition(final NwcTextElement element, final VisibleElement visibleElement,
			final boolean isPos2) {
		final NwcTextValue posValue = element.getValue(isPos2 ? "Pos2" : "Pos");
		if (posValue == null) {
			return;
		}
		final List<NwcTextSpecial<?>> specials = getSpecials(posValue, Type.POSITION);
		int index = 0;
		for (final NwcTextSpecial<?> special : specials) {
			if (!(special instanceof final NwcTextString string)) {
				throw new ParserException(special.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			final String value = string.getValue();
			if (value == null || value.isBlank()) {
				throw new ParserException(string.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			try {
				final Matcher m = POSITION.matcher(value);
				if (m.matches()) {
					if (visibleElement instanceof final SoundingElement soundingElement) {
						if (isPos2 && visibleElement instanceof final Chord chord) {
							chord.setPosition2(index, Float.valueOf(m.group("position")));
						} else {
							soundingElement.setPosition(index, Float.valueOf(m.group("position")));
						}
						final String extra = m.group("extra");
						if (extra != null) {
							if (extra.indexOf('^') != -1) {
								if (isPos2 && visibleElement instanceof final Chord chord) {
									chord.setTie2(index, true);
								} else {
									soundingElement.setTie(index, true);
								}
							}
							if (extra.indexOf(')') != -1) {
								if (isPos2 && visibleElement instanceof final Chord chord) {
									chord.setCourtesyAccidental2(index, true);
								} else {
									soundingElement.setCourtesyAccidental(index, true);
								}
							}
						}
						final String accidental = m.group("accidental");
						if (accidental != null) {
							if (isPos2 && visibleElement instanceof final Chord chord) {
								chord.setAccidental2(index, Accidental.of(accidental));
							} else {
								soundingElement.setAccidental(index, Accidental.of(accidental));
							}
						}
					} else {
						visibleElement.setPosition(index, Float.valueOf(m.group("position")));
					}
				} else {
					throw new ParserException(string.getStartPosition().error(ERROR_INVALID_VALUE));
				}
			} catch (final NumberFormatException e) {
				throw new ParserException(string.getStartPosition().error(ERROR_INVALID_VALUE), e);
			}
			index++;
		}
	}

	private void parseVisibility(final VisibleElement visibleElement, final NwcTextElement element) {
		parseVisibility(visibleElement, element, true);
	}

	private void parseVisibility(final VisibleElement visibleElement, final NwcTextElement element,
			final boolean parsePosition) {
		final NwcTextValue visibility = element.getValue("Visibility");
		if (visibility != null) {
			final Visibility value = Visibility.of(getSpecial(visibility));
			if (value == null) {
				throw new ParserException(visibility.getStartPosition().error(ERROR_INVALID_VALUE));
			}
			visibleElement.setVisibility(value);
		}
		final NwcTextValue wideValue = element.getValue("Wide");
		if (wideValue != null) {
			final String wide;
			switch (wideValue.getType()) {
			case STRING:
				wide = getString(wideValue);
				break;
			case SPECIAL:
				wide = getSpecial(wideValue);
				break;
			default:
				throw new ParserException(visibility.getStartPosition().error(ERROR_INVALID_TYPE));
			}
			visibleElement.setWide(wide != null && wide.equalsIgnoreCase("Y"));
		}
		final NwcTextValue color = element.getValue("Color");
		if (color != null) {
			visibleElement.setColor(parseColorValue(color));
		}
		if (parsePosition) {
			parsePosition(element, visibleElement);
		}
	}

	// Basic value getters

	private int getInteger(final NwcTextValue value) {
		try {
			return getBigDecimal(value).intValueExact();
		} catch (final ArithmeticException e) {
			throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
		}
	}

	private List<Integer> getIntegers(final NwcTextValue value) {
		try {
			final List<BigDecimal> values = getBigDecimals(value);
			final List<Integer> result = new ArrayList<>(values.size());
			for (final BigDecimal val : values) {
				result.add(val.intValueExact());
			}
			return result;
		} catch (final ArithmeticException e) {
			throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
		}
	}

	private String parseColorValue(final NwcTextValue value) {
		return switch (value.getType()) {
		case NUMBER -> getBigDecimal(value).toString();
		case SPECIAL -> getSpecial(value);
		case STRING -> getString(value);
		default -> throw new ParserException(value.getStartPosition().error(ERROR_INVALID_TYPE));
		};
	}

	private float getFloat(final NwcTextValue value) {
		try {
			return getBigDecimal(value).floatValue();
		} catch (final ArithmeticException e) {
			throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
		}
	}

	private BigDecimal getBigDecimal(final NwcTextValue value) {
		final List<BigDecimal> values = getBigDecimals(value);
		if (values.size() != 1) {
			throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		final BigDecimal result = values.get(0);
		if (result == null) {
			throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		return result;
	}

	@SuppressWarnings("unchecked")
	private List<BigDecimal> getBigDecimals(final NwcTextValue value) {
		if (value.getType() != Type.NUMBER) {
			throw new ParserException(value.getStartPosition().error(ERROR_INVALID_TYPE));
		}
		return (List<BigDecimal>) value.getValue();
	}

	private String getString(final NwcTextValue value) {
		if (value.getType() != Type.STRING) {
			throw new ParserException(value.getStartPosition().error(ERROR_INVALID_TYPE));
		}
		return (String) value.getValue();
	}

	private String getSpecial(final NwcTextValue value) {
		return getSpecial(value, Type.SPECIAL);
	}

	private String getSpecial(final NwcTextValue value, final Type type) {
		if (value.getType() != type) {
			throw new ParserException(value.getStartPosition().error(ERROR_INVALID_TYPE));
		}
		@SuppressWarnings("unchecked")
		final List<NwcTextSpecial<?>> values = (List<NwcTextSpecial<?>>) value.getValue();
		if (values.size() != 1 || !(values.get(0) instanceof final NwcTextString string)) {
			throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		final String result = string.getValue();
		if (result == null) {
			throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
		}
		return result;
	}

	private List<NwcTextSpecial<?>> getSpecials(final NwcTextValue value) {
		return getSpecials(value, Type.SPECIAL);
	}

	private List<NwcTextSpecial<?>> getSpecials(final NwcTextValue value, final Type type) {
		if (value.getType() != type) {
			throw new ParserException(value.getStartPosition().error(ERROR_INVALID_TYPE + ": " + value.getType()));
		}
		@SuppressWarnings("unchecked")
		final List<NwcTextSpecial<?>> result = (List<NwcTextSpecial<?>>) value.getValue();
		for (final NwcTextSpecial<?> val : result) {
			if (val instanceof final NwcTextString string) {
				if (string.getValue() == null) {
					throw new ParserException(val.getStartPosition().error(ERROR_INVALID_VALUE));
				}
			} else if (val instanceof final NwcTextProperty property) {
				if (property.getKey() == null || property.getValue() == null) {
					throw new ParserException(val.getStartPosition().error(ERROR_INVALID_VALUE));
				}
			} else {
				throw new ParserException(val.getStartPosition().error(ERROR_INVALID_VALUE));
			}
		}
		return result;
	}

	private boolean getBoolean(final NwcTextValue value) {
		final String special = getSpecial(value);
		return switch (special) {
		case "Y" -> true;
		case "N" -> false;
		default -> throw new ParserException(value.getStartPosition().error(ERROR_INVALID_VALUE));
		};
	}

}
