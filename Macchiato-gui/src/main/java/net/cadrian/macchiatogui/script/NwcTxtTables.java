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
package net.cadrian.macchiatogui.script;

import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;

/**
 * Host-side implementation of the {@code nwc.txt} enumeration tables.
 */
final class NwcTxtTables {

	private NwcTxtTables() {
	}

	static LuaTable create() {
		final LuaTable txt = new LuaTable();
		txt.set("AttachLyricSyllable", list("Default", "Always", "Never"));
		txt.set("BarLineType", list("Single", "Double", "BrokenSingle", "BrokenDouble", "SectionOpen", "SectionClose",
				"LocalRepeatOpen", "LocalRepeatClose", "MasterRepeatOpen", "MasterRepeatClose", "Transparent"));
		txt.set("BoundaryTypes", list("Reset", "NewSize", "Collapse", "EndCollapse", "Gap", "NewSystem"));
		txt.set("ClefType", list("Treble", "Bass", "Alto", "Tenor", "Percussion"));
		txt.set("DrawFillStyle", list("fill", "stroke", "strokeandfill"));
		txt.set("DrawPenStyle", list("solid", "dot", "dash"));
		txt.set("DrawTextAlign", list("left", "center", "right"));
		txt.set("DrawTextVAlign", list("top", "middle", "baseline", "bottom"));
		txt.set("DynamicLevels", list("ppp", "pp", "p", "mp", "mf", "f", "ff", "fff"));
		txt.set("DynamicVariance", list("Crescendo", "Decrescendo", "Diminuendo", "Rinforzando", "Sforzando"));
		txt.set("ExpressionJustify", list("Left", "Center", "Right"));
		txt.set("ExpressionPlacement", list("BestFit", "BestFitForward", "AsStaffSignature", "AtNextNote"));
		txt.set("FlowDirTypes",
				list("Coda", "Segno", "Fine", "ToCoda", "DaCapo", "DCalCoda", "DCalFine", "DalSegno", "DSalCoda",
						"DSalFine"));
		txt.set("ItemColor",
				list("Default", "Highlight 1", "Highlight 2", "Highlight 3", "Highlight 4", "Highlight 5",
						"Highlight 6", "Highlight 7"));
		txt.set("ItemVisibility",
				list("Default", "Always", "TopStaff", "SingleStaff", "MultiStaff", "Never"));
		txt.set("Lyric2NoteAlignment", list("Start of Accidental/Note", "Standard Rules"));
		txt.set("LyricAlignment", list("Bottom", "Top"));
		txt.set("MPCControllers",
				list("tempo", "vol", "pan", "bc", "pitch", "mod", "foot", "portamento", "datamsb", "bal", "exp",
						"fx1", "fx2", "reverb", "tremolo", "chorus", "detune", "phaser"));
		txt.set("MPCStyle", list("Absolute", "Linear Sweep"));
		txt.set("MarkerTargets", list("Articulation", "Slur", "Triplet"));
		txt.set("MeasureNumStyles", list("None", "Plain", "Circled", "Boxed"));
		txt.set("NoteConnectState", list("None", "First", "Middle", "End"));
		txt.set("NoteDurBase", list("Whole", "Half", "4th", "8th", "16th", "32nd", "64th"));
		txt.set("NoteDuration", list("Whole", "Half", "Quarter", "Eighth", "Sixteenth", "Thirtysecond", "Sixtyfourth"));
		txt.set("NoteScale", list("A", "B", "C", "D", "E", "F", "G"));
		txt.set("ObjLabels", list("Clef", "Key", "Bar", "Ending", "Instrument", "TimeSig", "Tempo", "Dynamic", "Note",
				"Rest", "Chord", "SustainPedal", "Flow", "MPC", "TempoVariance", "DynamicVariance", "PerformanceStyle",
				"Text", "RestChord", "User", "Spacer", "RestMultiBar", "Boundary", "Marker"));
		txt.set("OctaveShift", list("None", "Octave Up", "Octave Down"));
		txt.set("PageMarginFields", list("Left", "Top", "Right", "Bottom", "Mirror"));
		txt.set("PageSetupFields", list("TitlePage", "JustifyVertically", "PrintSystemSepMark", "ExtendLastSystem",
				"DurationPadding", "PageNumbers", "StaffLabels", "BarNumbers", "StartingBar", "AllowLayering"));
		txt.set("PerformanceStyle", list("Ad Libitum", "Animato", "Cantabile", "Con brio", "Dolce", "Espressivo",
				"Grazioso", "Legato", "Maestoso", "Marcato", "Meno mosso", "Poco a poco", "Più mosso", "Semplice",
				"Simile", "Solo", "Sostenuto", "Sotto Voce", "Staccato", "Subito", "Tenuto", "Tutti", "Volta Subito"));
		txt.set("PlayMidiCmds",
				list("noteOff", "noteOn", "keyAftertouch", "controller", "patch", "channelAftertouch", "pitchBend"));
		txt.set("SongInfoFields", list("Title", "Author", "Lyricist", "Copyright1", "Copyright2", "Comments"));
		txt.set("SpanTypes", list("notes", "syllables", "bars", "ticks", "items"));
		txt.set("SpecialSignatures", list("Standard", "Common", "AllaBreve"));
		txt.set("StaffEndBarLineType", list("Section Close", "Master Repeat Close", "Single", "Double", "Open (hidden)"));
		txt.set("StaffLabelStyles", list("None", "First System", "Top Systems", "All Systems"));
		txt.set("StaffProperties", list("Name", "Label", "LabelAbbr", "Group", "EndingBar", "BoundaryTop",
				"BoundaryBottom", "Lines", "BracketWithNext", "BraceWithNext", "ConnectBarsWithNext", "LayerWithNext",
				"MultiPartDotPlacement", "Color", "Muted", "Volume", "StereoPan", "Device", "Channel"));
		txt.set("SustainPedalStatus", list("Down", "Released"));
		txt.set("TempoBase", list("Eighth", "Eighth Dotted", "Quarter", "Quarter Dotted", "Half", "Half Dotted"));
		txt.set("TempoVariance", list("Breath Mark", "Caesura", "Fermata", "Accelerando", "Allargando", "Rallentando",
				"Ritardando", "Ritenuto", "Rubato", "Stringendo"));
		txt.set("TextExpressionFonts", list("StaffSymbols", "StaffCueSymbols", "StaffItalic", "StaffBold", "StaffLyric",
				"PageTitleText", "PageText", "PageSmallText", "User1", "User2", "User3", "User4", "User5", "User6"));
		txt.set("TieDir", list("Default", "Upward", "Downward"));
		txt.set("UserObjClassTypes", list("Standard", "StaffSig", "Span"));
		txt.set("UserPropValueTypes", list("text", "enum", "bool", "int", "float"));
		return txt;
	}

	private static LuaTable list(final String... values) {
		final LuaTable result = new LuaTable();
		for (int i = 0; i < values.length; i++) {
			result.set(i + 1, LuaValue.valueOf(values[i]));
		}
		return result;
	}

}
