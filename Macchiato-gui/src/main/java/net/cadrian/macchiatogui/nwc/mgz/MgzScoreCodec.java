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
package net.cadrian.macchiatogui.nwc.mgz;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzBar;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzEditor;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzFile;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzFont;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzInstrument;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzLyrics;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzMargins;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzPageSetup;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzPaperFormat;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzScore;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzScoreProperties;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzSongInfo;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzStaff;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzStaffProperties;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzWithNextStaff;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarNumbers;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.Editor;
import net.cadrian.macchiatogui.nwc.model.EndingBar;
import net.cadrian.macchiatogui.nwc.model.Font;
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.LyricsAlignment;
import net.cadrian.macchiatogui.nwc.model.LyricsPlacement;
import net.cadrian.macchiatogui.nwc.model.MarginUnits;
import net.cadrian.macchiatogui.nwc.model.Margins;
import net.cadrian.macchiatogui.nwc.model.PageFormatMode;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.ScoreProperties;
import net.cadrian.macchiatogui.nwc.model.SongInfo;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;
import net.cadrian.macchiatogui.nwc.model.StaffLabels;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.model.WithNextStaff;

public final class MgzScoreCodec {

	static final String FORMAT = "macchiato-score";
	static final int FORMAT_VERSION = 1;
	static final String DEFAULT_SCORE_HEADER = "Macchiato-gui";

	private MgzScoreCodec() {
	}

	static MgzFile toFile(final Score score, final MgzUiState uiState) {
		return new MgzFile(FORMAT, FORMAT_VERSION, uiState, toScore(score));
	}

	static Score toScore(final MgzFile file) {
		final Score result = new Score(DEFAULT_SCORE_HEADER);
		fillProperties(result.getProperties(), file.score().properties());
		for (final MgzStaff staff : file.score().staves()) {
			result.addStaff(toStaff(staff));
		}
		return result;
	}

	private static MgzScore toScore(final Score score) {
		return new MgzScore(toScoreProperties(score.getProperties()), toStaves(score));
	}

	private static MgzScoreProperties toScoreProperties(final ScoreProperties properties) {
		return new MgzScoreProperties(toEditor(properties.getEditor()), toSongInfo(properties.getSongInfo()),
				toPageSetup(properties.getPageSetup()));
	}

	private static MgzEditor toEditor(final Editor editor) {
		return new MgzEditor(editor.getActiveStaff(), editor.getCaretIndex(), editor.getCaretPos());
	}

	private static MgzSongInfo toSongInfo(final SongInfo songInfo) {
		return new MgzSongInfo(songInfo.getTitle(), songInfo.getAuthor(), songInfo.getLyricist(),
				songInfo.getCopyright1(), songInfo.getCopyright2(), songInfo.getComments());
	}

	private static MgzPageSetup toPageSetup(final PageSetup pageSetup) {
		final Map<String, MgzFont> fonts = new LinkedHashMap<>();
		for (final Map.Entry<String, Font> entry : pageSetup.getFonts().getFonts().entrySet()) {
			fonts.put(entry.getKey(), toFont(entry.getValue()));
		}
		return new MgzPageSetup(pageSetup.getStaffSize(), pageSetup.getZoom(), pageSetup.isTitlePage(),
				pageSetup.isJustifyVertically(), pageSetup.isPrintSystemSeparatorMark(),
				pageSetup.isExtendLastSystem(), pageSetup.isDurationPadding(), pageSetup.getPageNumbers(),
				pageSetup.getStaffLabels().name(), pageSetup.getBarNumbers().name(), pageSetup.getStartingBar(),
				toMargins(pageSetup.getMargins()), fonts, pageSetup.isAllowLayering(),
				pageSetup.getNotationTypeface(), pageSetup.getMarginUnits().name(),
				pageSetup.isProportionallyScaleStaffFonts(), pageSetup.getPageFormatMode().name(),
				toPaperFormat(pageSetup.getPaperFormat()));
	}

	private static MgzPaperFormat toPaperFormat(final PaperFormat paperFormat) {
		return new MgzPaperFormat(paperFormat.getName(), paperFormat.getPortraitWidthPoints(),
				paperFormat.getPortraitHeightPoints(), paperFormat.getOrientation().name(), paperFormat.getPrintDpi());
	}

	private static MgzFont toFont(final Font font) {
		return new MgzFont(font.getName(), font.getTypeface(), font.getSize(), font.isBold(), font.isItalic(),
				font.getCharSet());
	}

	private static MgzMargins toMargins(final Margins margins) {
		return new MgzMargins(margins.getLeft(), margins.getTop(), margins.getRight(), margins.getBottom(),
				margins.isMirror());
	}

	private static List<MgzStaff> toStaves(final Score score) {
		final List<MgzStaff> result = new ArrayList<>();
		for (int i = 0; i < score.getStaffCount(); i++) {
			result.add(toStaff(score.getStaff(i)));
		}
		return result;
	}

	private static MgzStaff toStaff(final Staff staff) {
		final List<JsonElement> elements = new ArrayList<>();
		for (int i = 0; i < staff.getElementsCount(); i++) {
			elements.add(MgzElementCodec.toJson(staff.getElement(i)));
		}
		return new MgzStaff(staff.getName(), staff.getLabel(), staff.getLabelAbbr(), staff.getGroup(),
				toInstrument(staff.getInstrument()), toLyrics(staff.getLyrics()),
				toStaffProperties(staff.getProperties()), elements, toBar(staff.getClosingBar()));
	}

	private static MgzBar toBar(final Bar bar) {
		return new MgzBar(bar.getVisibility() == null ? null : bar.getVisibility().name(), bar.isWide(),
				bar.getColor(), positions(bar), bar.getStyle().name(), bar.isSysBreak(),
				bar.isExcludeFromBarCount());
	}

	private static List<Float> positions(final VisibleElement element) {
		final List<Float> result = new ArrayList<>();
		for (int i = 0; i < element.getPositionCount(); i++) {
			result.add(element.getPosition(i));
		}
		return result;
	}

	private static MgzInstrument toInstrument(final StaffInstrument instrument) {
		final Map<String, Integer> dynVel = new LinkedHashMap<>();
		for (final Dynamics dynamic : Dynamics.values()) {
			dynVel.put(dynamic.name(), instrument.getDynVel(dynamic));
		}
		return new MgzInstrument(instrument.getName(), instrument.isSendPatch(), instrument.getPatch(),
				instrument.isSendBankSelect(), instrument.getBankMSB(), instrument.getBankLSB(),
				instrument.getTransposition(), instrument.isPitchBendRangeEnabled(), instrument.getPitchBendRange(),
				dynVel);
	}

	private static MgzLyrics toLyrics(final Lyrics lyrics) {
		final List<String> list = new ArrayList<>();
		for (int i = 0; i < lyrics.getLyricsCount(); i++) {
			list.add(lyrics.getLyrics(i));
		}
		return new MgzLyrics(lyrics.getPlacement().name(), lyrics.getAlignment().name(), lyrics.getOffset(),
				lyrics.getLineCount(), list);
	}

	private static MgzStaffProperties toStaffProperties(final StaffProperties properties) {
		final WithNextStaff withNext = properties.getWithNextStaff();
		return new MgzStaffProperties(endingBarName(properties.getEndingBar()), properties.isVisible(),
				properties.getBoundaryTop(), properties.getBoundaryBottom(), properties.getLines(),
				properties.isLinesSpecified(),
				new MgzWithNextStaff(withNext.isBracket(), withNext.isBrace(), withNext.isConnectBars(),
						withNext.isLayer()),
				properties.getColor(), properties.isMuted(), properties.getVolume(), properties.getStereoPan(),
				properties.getDevice(), properties.getChannel(), properties.isLayeredLowerVoiceDotPlacement());
	}

	static String endingBarName(final EndingBar endingBar) {
		return endingBar == EndingBar.MASTER_REPEAST_CLOSE ? "MASTER_REPEAT_CLOSE" : endingBar.name();
	}

	private static Staff toStaff(final MgzStaff dto) {
		final Staff result = new Staff();
		result.setName(dto.name());
		result.setLabel(dto.label());
		result.setLabelAbbr(dto.labelAbbr());
		result.setGroup(dto.group());
		fillInstrument(result.getInstrument(), dto.instrument());
		fillLyrics(result.getLyrics(), dto.lyrics());
		fillStaffProperties(result.getProperties(), dto.properties());
		for (final JsonElement element : dto.elements()) {
			result.addElement(MgzElementCodec.fromJson(element.getAsJsonObject()));
		}
		fillBar(result.getClosingBar(), dto.closingBar());
		return result;
	}

	private static void fillProperties(final ScoreProperties properties, final MgzScoreProperties dto) {
		fillEditor(properties.getEditor(), dto.editor());
		fillSongInfo(properties.getSongInfo(), dto.songInfo());
		fillPageSetup(properties.getPageSetup(), dto.pageSetup());
	}

	private static void fillEditor(final Editor editor, final MgzEditor dto) {
		editor.setActiveStaff(dto.activeStaff());
		editor.setCaretIndex(dto.caretIndex());
		editor.setCaretPos(dto.caretPos());
	}

	private static void fillSongInfo(final SongInfo songInfo, final MgzSongInfo dto) {
		songInfo.setTitle(dto.title());
		songInfo.setAuthor(dto.author());
		songInfo.setLyricist(dto.lyricist());
		songInfo.setCopyright1(dto.copyright1());
		songInfo.setCopyright2(dto.copyright2());
		songInfo.setComments(dto.comments());
	}

	private static void fillPageSetup(final PageSetup pageSetup, final MgzPageSetup dto) {
		pageSetup.setStaffSize(dto.staffSize());
		pageSetup.setZoom(dto.zoom());
		pageSetup.setTitlePage(dto.titlePage());
		pageSetup.setJustifyVertically(dto.justifyVertically());
		pageSetup.setPrintSystemSeparatorMark(dto.printSystemSeparatorMark());
		pageSetup.setExtendLastSystem(dto.extendLastSystem());
		pageSetup.setDurationPadding(dto.durationPadding() == null || dto.durationPadding());
		pageSetup.setPageNumbers(dto.pageNumbers());
		pageSetup.setStaffLabels(StaffLabels.valueOf(dto.staffLabels()));
		pageSetup.setBarNumbers(BarNumbers.valueOf(dto.barNumbers()));
		pageSetup.setStartingBar(dto.startingBar());
		if (dto.allowLayering() != null) {
			pageSetup.setAllowLayering(dto.allowLayering());
		}
		pageSetup.setNotationTypeface(dto.notationTypeface());
		if (dto.marginUnits() != null) {
			pageSetup.setMarginUnits(MarginUnits.valueOf(dto.marginUnits()));
		}
		if (dto.proportionallyScaleStaffFonts() != null) {
			pageSetup.setProportionallyScaleStaffFonts(dto.proportionallyScaleStaffFonts());
		}
		if (dto.pageFormatMode() != null) {
			pageSetup.setPageFormatMode(PageFormatMode.valueOf(dto.pageFormatMode()));
		}
		if (dto.paperFormat() != null) {
			pageSetup.setPaperFormat(fromPaperFormat(dto.paperFormat()));
		}
		fillMargins(pageSetup.getMargins(), dto.margins());
		for (final Map.Entry<String, MgzFont> entry : dto.fonts().entrySet()) {
			final Font font = pageSetup.getFonts().getFont(entry.getKey());
			final MgzFont value = entry.getValue();
			font.setTypeface(value.typeface());
			font.setSize(value.size());
			font.setBold(value.bold());
			font.setItalic(value.italic());
			font.setCharSet(value.charSet());
		}
	}

	private static PaperFormat fromPaperFormat(final MgzPaperFormat dto) {
		if (dto.widthPoints() <= 0 || dto.heightPoints() <= 0) {
			return PaperFormat.defaultFormat();
		}
		final PageOrientation orientation = dto.orientation() == null ? PageOrientation.PORTRAIT
				: PageOrientation.valueOf(dto.orientation());
		final String name = dto.name() == null ? PaperFormat.CUSTOM_NAME : dto.name();
		return new PaperFormat(name, dto.widthPoints(), dto.heightPoints(), orientation, dto.printDpi());
	}

	private static void fillMargins(final Margins margins, final MgzMargins dto) {
		margins.setLeft(dto.left());
		margins.setTop(dto.top());
		margins.setRight(dto.right());
		margins.setBottom(dto.bottom());
		margins.setMirror(dto.mirror());
	}

	private static void fillInstrument(final StaffInstrument instrument, final MgzInstrument dto) {
		instrument.setName(dto.name());
		instrument.setSendPatch(dto.sendPatch() == null || dto.sendPatch());
		instrument.setPatch(dto.patch());
		instrument.setSendBankSelect(dto.sendBankSelect() == null || dto.sendBankSelect());
		instrument.setBankMSB(dto.bankMSB());
		instrument.setBankLSB(dto.bankLSB());
		instrument.setTransposition(dto.transposition());
		instrument.setPitchBendRangeEnabled(dto.pitchBendRangeEnabled());
		instrument.setPitchBendRange(dto.pitchBendRange());
		for (final Map.Entry<String, Integer> entry : dto.dynVel().entrySet()) {
			instrument.setDynVel(Dynamics.valueOf(entry.getKey()), entry.getValue());
		}
	}

	private static void fillLyrics(final Lyrics lyrics, final MgzLyrics dto) {
		lyrics.setPlacement(LyricsPlacement.valueOf(dto.placement()));
		lyrics.setAlignment(LyricsAlignment.valueOf(dto.alignment()));
		lyrics.setOffset(dto.offset());
		lyrics.setLineCount(dto.lineCount());
		for (int i = 0; i < dto.lyrics().size(); i++) {
			lyrics.setLyrics(i, dto.lyrics().get(i));
		}
	}

	private static void fillStaffProperties(final StaffProperties properties, final MgzStaffProperties dto) {
		properties.setEndingBar(endingBar(dto.endingBar()));
		properties.setVisible(dto.visible());
		properties.setBoundaryTop(dto.boundaryTop());
		properties.setBoundaryBottom(dto.boundaryBottom());
		properties.setLines(dto.lines());
		if (Boolean.FALSE.equals(dto.linesSpecified())) {
			properties.clearLinesSpecified();
		}
		final WithNextStaff withNext = properties.getWithNextStaff();
		withNext.setBracket(dto.withNextStaff().bracket());
		withNext.setBrace(dto.withNextStaff().brace());
		withNext.setConnectBars(dto.withNextStaff().connectBars());
		withNext.setLayer(dto.withNextStaff().layer());
		properties.setColor(dto.color());
		properties.setMuted(dto.muted());
		properties.setVolume(dto.volume());
		properties.setStereoPan(dto.stereoPan());
		properties.setDevice(dto.device());
		properties.setChannel(dto.channel());
		properties.setLayeredLowerVoiceDotPlacement(dto.layeredLowerVoiceDotPlacement());
	}

	static EndingBar endingBar(final String name) {
		return "MASTER_REPEAT_CLOSE".equals(name) ? EndingBar.MASTER_REPEAST_CLOSE : EndingBar.valueOf(name);
	}

	private static void fillBar(final Bar bar, final MgzBar dto) {
		if (dto.visibility() != null) {
			bar.setVisibility(Visibility.valueOf(dto.visibility()));
		}
		bar.setWide(dto.wide());
		bar.setColor(dto.color());
		for (int i = 0; i < dto.positions().size(); i++) {
			bar.setPosition(i, dto.positions().get(i));
		}
		bar.setStyle(BarStyle.valueOf(dto.style()));
		bar.setSysBreak(dto.sysBreak());
		bar.setExcludeFromBarCount(dto.excludeFromBarCount());
	}

}
