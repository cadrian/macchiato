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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.sound.midi.ShortMessage;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;

import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalElement;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.ScoreFonts;
import net.cadrian.macchiatogui.gui.editor.ScoreViewContext;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.MusicalElementsGroup;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.Ending;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.SlurDirection;
import net.cadrian.macchiatogui.nwc.model.SongInfo;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.TupletPosition;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.parser.NwctxtValue;
import net.cadrian.macchiatogui.script.LuaSession;
import net.cadrian.macchiatogui.script.host.LuaHostBridge;

/**
 * Host adapter behind Lua nwc/nwcdraw/nwcplay/nwcui/reference calls for one
 * plugin instance/session. A single instance is used sequentially on its owning
 * thread.
 */
final class PluginEventBridge implements LuaHostBridge {

	private static final class Ref {
		final int id;
		final String kind;
		int index;

		Ref(final int id, final String kind, final int index) {
			this.id = id;
			this.kind = kind;
			this.index = index;
		}
	}

	private final PluginRuntime runtime;
	private PluginInstance instance;
	private LuaSession session;
	private boolean cancelled;

	private Staff modelStaff;
	private int currentIndex = -1;
	private UserObject currentObject;
	private StaffEditor viewStaff;
	private UserObjectElement viewElement;
	private ScoreViewContext viewContext;
	private ScoreDrawContext drawContext;
	private Graphics2D g2;
	private double anchorX;
	private double anchorY;
	private double zoom = PluginRuntime.WIDTH_ZOOM;
	private boolean drawing;
	private boolean viewerMode;
	private boolean printMode;
	private String target = "edit";
	private String eventContext = "init";
	private double reservedWidthUnits;
	private PluginPlaybackContext playback;
	private final Map<Integer, Ref> refs = new HashMap<>();

	private Font currentFont;
	private boolean symbolFont;
	private String typeface = "Linux Libertine O";
	private int fontStyle;
	private double fontSizeY;
	private boolean explicitFont;
	private String textV = "baseline";
	private String textH = "left";
	private double drawX;
	private double drawY;
	private String penStyle = "solid";
	private double penMicrons = 100;
	private boolean whiteout;
	private boolean opaque;
	private Path2D.Double path;
	private double pathStartX;
	private double pathStartY;
	private boolean pathOpen;
	private final Graphics2D metricsGraphics;

	PluginEventBridge(final PluginRuntime runtime) {
		this.runtime = runtime;
		metricsGraphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		currentFont = new Font(typeface, fontStyle, 12);
		fontSizeY = 12;
	}

	void setInstance(final PluginInstance instance) {
		this.instance = instance;
	}

	void setSession(final LuaSession session) {
		this.session = session;
	}

	boolean isCancelled() {
		return cancelled;
	}

	void beginModel(final PluginInstance instance, final UserObject object, final Staff staff, final int index,
			final String event) {
		this.instance = instance;
		currentObject = object;
		modelStaff = staff;
		currentIndex = index >= 0 ? index : staff == null ? -1 : staff.indexOf(object);
		viewStaff = null;
		viewElement = null;
		viewContext = null;
		drawContext = null;
		g2 = null;
		drawing = false;
		playback = null;
		eventContext = event;
		cancelled = false;
		reservedWidthUnits = 0;
		initFont();
		resetRefs();
	}

	void beginWidth(final PluginInstance instance, final UserObject object, final StaffEditor staff,
			final String target) {
		this.instance = instance;
		currentObject = object;
		viewStaff = staff;
		modelStaff = staff == null ? null : staff.getModelStaff();
		currentIndex = modelStaff == null ? -1 : modelStaff.indexOf(object);
		viewElement = staff == null ? null : (UserObjectElement) findViewElement(staff, object);
		viewContext = staff == null ? null : staff.getViewContext();
		drawContext = null;
		g2 = null;
		drawing = false;
		playback = null;
		viewerMode = "view".equals(target);
		printMode = "print".equals(target);
		this.target = target;
		zoom = PluginRuntime.WIDTH_ZOOM;
		eventContext = "width";
		cancelled = false;
		reservedWidthUnits = 0;
		initFont();
		resetRefs();
	}

	void beginDraw(final PluginInstance instance, final UserObject object, final StaffEditor staff,
			final UserObjectElement element, final Graphics2D g2, final double x, final double y,
			final boolean viewerMode, final double zoom, final ScoreDrawContext sdc) {
		this.instance = instance;
		currentObject = object;
		viewStaff = staff;
		modelStaff = staff.getModelStaff();
		currentIndex = modelStaff.indexOf(object);
		viewElement = element;
		viewContext = staff.getViewContext();
		drawContext = sdc;
		this.g2 = g2;
		this.zoom = zoom;
		this.viewerMode = viewerMode;
		playback = null;
		printMode = viewContext.isPrintMode();
		target = printMode ? "print" : viewerMode ? "view" : "edit";
		eventContext = "draw";
		cancelled = false;
		reservedWidthUnits = viewElement == null ? 0 : Math.max(0, viewElement.getReservedWidthUnits());
		anchorX = x + reservedWidthUnits * noteheadWidthPx();
		final double pos = object.getPosition();
		anchorY = y - EditorUtils.getPosition(pos, viewContext.getMusicFont(), zoom);
		drawing = true;
		drawX = 0;
		drawY = 0;
		initFont();
		initGraphics();
		resetRefs();
	}

	void beginPlay(final PluginInstance instance, final UserObject object, final Staff staff, final int index,
			final PluginPlaybackContext context) {
		this.instance = instance;
		currentObject = object;
		modelStaff = staff;
		currentIndex = index;
		playback = context;
		viewStaff = null;
		viewElement = null;
		viewContext = null;
		g2 = null;
		drawing = false;
		eventContext = "play";
		cancelled = false;
		reservedWidthUnits = 0;
		resetRefs();
	}

	private void resetRefs() {
		for (final Ref ref : refs.values()) {
			ref.index = currentIndex;
		}
	}

	private void initFont() {
		final ScoreViewContext context = viewContext;
		final double fz = zoom;
		if (context != null) {
			currentFont = context.getScoreFonts().getFont("StaffItalic", 1.0, fz);
		} else {
			currentFont = new Font(typeface, fontStyle, 12);
		}
		typeface = currentFont.getFamily();
		fontStyle = currentFont.getStyle();
		fontSizeY = currentFont.getSize2D() / yUnitPx();
		symbolFont = false;
		explicitFont = false;
		textV = "baseline";
		textH = "left";
		penStyle = "solid";
		penMicrons = 100;
		whiteout = false;
		opaque = false;
		path = null;
		pathOpen = false;
	}

	private void initGraphics() {
		if (g2 == null) {
			return;
		}
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setColor(viewElement == null ? Color.BLACK : viewElement.getColor());
	}

	private double noteheadWidthPx() {
		if (viewContext == null) {
			return Math.max(1, zoom * 0.6);
		}
		final MusicFont musicFont = viewContext.getMusicFont();
		final String glyph = Character.toString(musicFont.getGlyph("noteheadHalfFilled").getCharacter());
		return Math.max(1, EditorUtils.getWidth(glyph, musicFont, zoom));
	}

	private double yUnitPx() {
		if (viewContext == null) {
			return Math.max(1, zoom * 0.25);
		}
		return Math.max(1, EditorUtils.getPixelsPerStaffSpace(viewContext.getMusicFont(), zoom) / 2.0);
	}

	private double pps() {
		return yUnitPx() * 2.0;
	}

	private double pixelsPerMicron() {
		final PageSetup pageSetup = viewContext == null ? null : viewContext.getPageSetup();
		final float staffSize = pageSetup == null || pageSetup.getStaffSize() <= 0 ? 26.25f
				: pageSetup.getStaffSize();
		final double spaceMicrons = staffSize / 4.0 * 352.7777778;
		return pps() / spaceMicrons;
	}

	private double[] toPx(final double x, final double y) {
		return new double[] { anchorX + x * noteheadWidthPx(), anchorY - y * yUnitPx() };
	}

	private double xToUnits(final double px) {
		return (px - anchorX) / noteheadWidthPx();
	}

	private double yToUnits(final double py) {
		return (anchorY - py) / yUnitPx();
	}

	private FontMetrics metrics(final Font font) {
		if (g2 != null) {
			return g2.getFontMetrics(font);
		}
		if (viewContext != null) {
			return viewContext.getFontMetrics(font);
		}
		return metricsGraphics.getFontMetrics(font);
	}

	@Override
	public Varargs call(final String name, final Varargs args) {
		try {
			return dispatch(name, args);
		} catch (final LuaError e) {
			throw e;
		} catch (final RuntimeException e) {
			throw new LuaError(name + ": " + e.getMessage());
		}
	}

	private Varargs dispatch(final String name, final Varargs args) {
		if (name.startsWith("nwc.")) {
			return nwcCall(name, args);
		}
		if (name.startsWith("nwcdraw.")) {
			return drawCall(name.substring("nwcdraw.".length()), args);
		}
		if (name.startsWith("nwcplay.")) {
			return playCall(name.substring("nwcplay.".length()), args);
		}
		if (name.startsWith("nwcui.")) {
			return uiCall(name.substring("nwcui.".length()), args);
		}
		if (name.startsWith("ref.")) {
			return refCall(name.substring("ref.".length()), args);
		}
		return LuaValue.NIL;
	}

	private Varargs nwcCall(final String name, final Varargs args) {
		switch (name) {
		case "nwc.hasTypeface":
			return LuaValue.valueOf(hasTypeface(args.arg1().optjstring("")));
		case "nwc.getRunContext":
			return runContext();
		case "nwc.toolbox.genSigName":
			return LuaValue.valueOf(PluginRuntime.signatureName(args.arg1().optjstring("")));
		case "nwc.toolbox.drawStaffSigLabel":
			return staffSigLabel(args.arg1().optjstring(""));
		default:
			return LuaValue.NIL;
		}
	}

	private Varargs runContext() {
		switch (eventContext) {
		case "init":
			return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf("init"), LuaValue.NIL });
		case "audit":
		case "create":
		case "spin":
		case "onChar":
		case "menuClick":
			return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf("obj"), LuaValue.valueOf("edit") });
		case "menuInit":
		case "span":
			return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf("obj"), LuaValue.valueOf("fetch") });
		case "width":
			return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf("obj"), LuaValue.valueOf("predraw") });
		case "draw":
			return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf("obj"), LuaValue.valueOf("draw") });
		case "transpose":
			return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf("obj"), LuaValue.valueOf("vplay") });
		case "play":
			return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf("obj"), LuaValue.valueOf("play") });
		default:
			return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf("obj"), LuaValue.valueOf(eventContext) });
		}
	}

	private Varargs staffSigLabel(final String requestedLabel) {
		String label = requestedLabel == null ? "" : requestedLabel;
		if (label.isEmpty() && currentObject != null) {
			label = PluginRuntime.signatureName(currentObject.getObjectType());
		}
		final float labelPixelSize = (float) Math.max(6.0, zoom * 0.28);
		final Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 1).deriveFont(labelPixelSize);
		final FontMetrics fm = metrics(font);
		final double padding = Math.max(1.5, zoom * 0.05);
		final double boxWidth = fm.getAscent() + fm.getDescent() + 2 * padding;
		final double boxHeight = Math.max(fm.stringWidth(label), fm.getAscent() + fm.getDescent()) + 2 * padding;
		final double widthUnits = boxWidth / noteheadWidthPx();
		if (!drawing || g2 == null || !"edit".equals(target)) {
			return LuaValue.valueOf(widthUnits);
		}
		final StaffEditor staff = viewStaff;
		final double centerY = staff != null ? staff.getStaffCenterY() : toPx(0, 0)[1];
		final double rightEdge = toPx(drawX, 0)[0];
		final double left = rightEdge - boxWidth;
		final double top = centerY - boxHeight / 2.0;
		final float strokeWidth = (float) Math.max(1.0, zoom / 35.0);
		final Graphics2D tg = (Graphics2D) g2.create();
		try {
			tg.setColor(viewElement == null ? g2.getColor() : viewElement.getColor());
			tg.setStroke(new BasicStroke(strokeWidth));
			tg.draw(new RoundRectangle2D.Double(left, top, boxWidth, boxHeight, boxWidth, boxWidth));
			tg.setFont(font);
			final double textWidth = fm.stringWidth(label);
			final double ascent = fm.getAscent();
			final double descent = fm.getDescent();
			tg.translate(left + boxWidth / 2.0, centerY);
			tg.rotate(-Math.PI / 2.0);
			tg.drawString(label, (float) (-textWidth / 2.0), (float) ((ascent - descent) / 2.0));
		} finally {
			tg.dispose();
		}
		return LuaValue.valueOf(widthUnits);
	}

	private static boolean hasTypeface(final String typeface) {
		if (typeface == null || typeface.isBlank()) {
			return false;
		}
		for (final String name : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
			if (name.equalsIgnoreCase(typeface)) {
				return true;
			}
		}
		return false;
	}

	private Varargs refCall(final String method, final Varargs args) {
		if ("create".equals(method)) {
			final int id = args.arg(1).toint();
			final String kind = args.arg(2).optjstring("ntnidx");
			refs.put(id, new Ref(id, kind, currentIndex));
			return LuaValue.valueOf(id);
		}
		if ("index".equals(method)) {
			final LuaValue value = args.arg1();
			final int id = value.istable() ? value.get("_id").toint() : value.toint();
			final Ref target = refs.get(id);
			return LuaValue.valueOf(target == null ? currentIndex : target.index);
		}
		if ("lt".equals(method) || "le".equals(method)) {
			final Ref a = refFor(args.arg1());
			final Ref b = refFor(args.arg(2));
			if (b == null && args.arg(2).isnumber()) {
				return LuaValue.valueOf("lt".equals(method) ? a.index < args.arg(2).toint()
						: a.index <= args.arg(2).toint());
			}
			if (a == null || b == null) {
				return LuaValue.FALSE;
			}
			return LuaValue.valueOf("lt".equals(method) ? a.index < b.index : a.index <= b.index);
		}
		final Ref ref = refFor(args.arg1());
		if (ref == null) {
			return LuaValue.NIL;
		}
		switch (method) {
		case "reset":
			ref.index = currentIndex;
			return LuaValue.NIL;
		case "find":
			return find(ref, args);
		case "objType":
			return LuaValue.valueOf(objectType(modelAt(ref.index)));
		case "userType": {
			final VisibleElement elt = modelAt(ref.index);
			return elt instanceof final UserObject user ? LuaValue.valueOf(user.getObjectType()) : LuaValue.NIL;
		}
		case "userProp":
			return userProp(ref, args.arg(2).optjstring(""));
		case "objProp":
			return objProp(ref, args.arg(2).optjstring(""));
		case "propTable":
			return propTable(ref);
		case "syllableCounter":
			return LuaValue.valueOf(syllableCounter(ref.index));
		case "noteCount": {
			final VisibleElement elt = modelAt(ref.index);
			if (elt instanceof final SoundingElement sounding) {
				return LuaValue.valueOf(sounding.getPositionCount());
			}
			if (elt instanceof final RestChord restChord) {
				return LuaValue.valueOf(restChord.getChord().getPositionCount());
			}
			return LuaValue.ZERO;
		}
		case "notePos":
			return notePos(ref, args.arg(2).optint(1));
		case "notePitchPos":
			return notePitchPos(ref, args.arg(2).optint(1));
		case "durationBase":
			return durationBase(ref, args.arg(2).optint(1), true);
		case "noteDurBase":
			return durationBase(ref, args.arg(2).optint(1), false);
		case "stemDir":
			return LuaValue.valueOf(stemDir(ref, args.arg(2).optint(1)));
		case "isBeamed":
			return isBeamed(ref, args.arg(2).optint(1));
		case "isDotted":
			return isDotted(ref, args.arg(2).optint(1));
		case "isGrace":
			return booleanOrNil(ref, e -> e instanceof SoundingElement s ? s.isGrace() : null);
		case "isMute":
			return booleanOrNil(ref, e -> e instanceof SoundingElement s ? s.isMuted() : null);
		case "isSlurOut":
			return booleanOrNil(ref, e -> e instanceof SoundingElement s ? s.isSlur() : null);
		case "isSlurIn":
			return booleanOrNil(ref, e -> e instanceof SoundingElement s ? isSlurIn(e) : null);
		case "isTieOut":
			return booleanOrNil(ref, e -> e instanceof SoundingElement s ? s.isTie() || s.hasAnyTie() : null);
		case "isTieIn":
			return booleanOrNil(ref, e -> e instanceof SoundingElement s ? isTieIn(ref.index) : null);
		case "isTriplet":
			return isTriplet(ref, args.arg(2).optint(1));
		case "isSplitVoice":
			return booleanOrNil(ref, e -> e instanceof Chord c && c.getDuration2() != null
					|| e instanceof RestChord);
		case "isHidden":
			return LuaValue.valueOf(isHidden(modelAt(ref.index)));
		case "isAutoInsert":
			return LuaValue.valueOf(ref.index == currentIndex && viewElement != null && viewElement.isAutoInsert());
		case "isLyricPos":
			return booleanOrNil(ref, e -> e instanceof Note || e instanceof Chord || e instanceof Rest
					|| e instanceof RestChord ? Boolean.TRUE : hasLyric(e));
		case "isMelisma":
			return booleanOrNil(ref, e -> e instanceof SoundingElement || e instanceof Rest ? isMelisma(ref.index) : null);
		case "isCresc":
		case "isDecresc":
		case "isAccented":
		case "isMarcato":
		case "isStaccatissimo":
		case "isStaccato":
		case "isTenuto":
			return booleanOrNil(ref, e -> hasArticulation(e, method));
		case "articulationCount":
			return LuaValue.valueOf(articulationCount(modelAt(ref.index)));
		case "staffPos":
			return LuaValue.valueOf(staffPosition(modelAt(ref.index)));
		case "sppOffset":
			return LuaValue.valueOf(startTick(ref.index) - startTick(currentIndex));
		case "indexOffset":
			return LuaValue.valueOf(ref.index - currentIndex);
		case "xyAnchor":
			return pair(geometryX(ref), relativeY(ref));
		case "xyTimeslot":
			return pair(geometryX(ref), relativeY(ref));
		case "xyRight":
			return pair(geometryRight(ref), relativeY(ref));
		case "xyNoteHead":
			return xyNoteHead(ref, args.arg(2).optint(1));
		case "xyNoteAccidental":
			return xyNoteHead(ref, args.arg(2).optint(1));
		case "xyStemAnchor":
			return xyStemAnchor(ref, args.arg(2).optint(0));
		case "xyStemTip":
			return xyStemTip(ref, args.arg(2).optint(0));
		case "xyAlignAnchor":
			return xyStemAnchor(ref, args.arg(2).optint(0));
		case "xyLyric":
			return xyLyric(ref, args.arg(2).optint(1));
		case "lyricSyllable":
			return lyricSyllable(ref, args.arg(2).optint(1), args.narg() >= 3 ? args.arg(3).optint(0) : 0);
		case "barCounter":
			return LuaValue.valueOf(barCounter(ref.index));
		case "width":
			return LuaValue.valueOf(reservedWidthUnits);
		default:
			return LuaValue.NIL;
		}
	}

	private static Varargs pair(final double x, final double y) {
		return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(x), LuaValue.valueOf(y) });
	}

	private Ref refFor(final LuaValue value) {
		if (!value.istable() || value.get("_id").isnil()) {
			return null;
		}
		final int id = value.get("_id").toint();
		Ref ref = refs.get(id);
		if (ref == null) {
			ref = new Ref(id, value.get("_kind").optjstring("ntnidx"), currentIndex);
			refs.put(id, ref);
		}
		return ref;
	}

	private Varargs find(final Ref ref, final Varargs args) {
		final LuaValue actionValue = args.arg(2);
		if (actionValue.istable()) {
			final Ref other = refFor(actionValue);
			if (other != null) {
				ref.index = other.index;
				return LuaValue.TRUE;
			}
			return LuaValue.FALSE;
		}
		final String action = actionValue.optjstring("");
		if ("first".equals(action)) {
			return search(ref, 0, 1, args);
		}
		if ("last".equals(action)) {
			return search(ref, modelSize() - 1, -1, args);
		}
		if ("prior".equals(action)) {
			return search(ref, ref.index - 1, -1, args);
		}
		if ("next".equals(action)) {
			return search(ref, ref.index + 1, 1, args);
		}
		if ("span".equals(action)) {
			final LuaValue spanArg = args.arg(3);
			final double requested = spanArg.istable() ? spanArg.get(1).optdouble(0) : spanArg.optdouble(0);
			if (requested <= 0) {
				return LuaValue.FALSE;
			}
			int found = 0;
			int idx = ref.index + 1;
			while (idx < modelSize()) {
				final VisibleElement elt = modelAt(idx);
				if (isNoteOrRest(elt) && !isGrace(elt)) {
					found++;
					if (found >= requested) {
						ref.index = idx;
						return LuaValue.TRUE;
					}
				}
				idx++;
			}
			return LuaValue.FALSE;
		}
		return LuaValue.FALSE;
	}

	private Varargs search(final Ref ref, final int start, final int step, final Varargs args) {
		final String what = args.arg(3).optjstring("");
		if (what.isEmpty()) {
			if (start >= 0 && start < modelSize()) {
				ref.index = start;
				return LuaValue.TRUE;
			}
			return LuaValue.FALSE;
		}
		for (int i = start; i >= 0 && i < modelSize(); i += step) {
			if (matches(modelAt(i), what, args)) {
				ref.index = i;
				return LuaValue.TRUE;
			}
		}
		return LuaValue.FALSE;
	}

	private boolean matches(final VisibleElement elt, final String what, final Varargs args) {
		if (elt == null) {
			return false;
		}
		return switch (what) {
		case "user" -> {
			if (!(elt instanceof final UserObject user)) {
				yield false;
			}
			final String type = args.arg(4).optjstring("");
			if (!type.isEmpty() && !type.equals(user.getObjectType())) {
				yield false;
			}
			final String prop = args.narg() >= 5 ? args.arg(5).optjstring("") : "";
			yield prop.isEmpty() || user.getProperties().containsKey(prop);
		}
		case "objType" -> {
			boolean matches = false;
			for (int i = 4; i <= args.narg(); i++) {
				if (objectType(elt).equals(args.arg(i).optjstring(""))) {
					matches = true;
					break;
				}
			}
			yield matches;
		}
		case "noteAt" -> {
			final float wanted = (float) args.arg(4).optdouble(Double.NaN);
			yield hasNoteAt(elt, wanted);
		}
		case "note" -> elt instanceof Note || elt instanceof Chord || elt instanceof RestChord;
		case "noteOrRest" -> elt instanceof Note || elt instanceof Chord || elt instanceof Rest
				|| elt instanceof RestChord;
		case "noteRestBar" -> elt instanceof Note || elt instanceof Chord || elt instanceof Rest
				|| elt instanceof RestChord || elt instanceof Bar || elt instanceof MultiRestBar;
		case "duration" -> elt instanceof Rest || elt instanceof Chord || elt instanceof RestChord
				|| elt instanceof Note n && !n.isGrace() || elt instanceof Chord c && !c.isGrace();
		case "bar" -> elt instanceof Bar;
		case "clef" -> elt instanceof Clef;
		case "key" -> elt instanceof KeySignature;
		case "timesig" -> elt instanceof TimeSignature;
		case "dynamic" -> elt instanceof Dynamic;
		default -> false;
		};
	}

	private static boolean isNoteOrRest(final VisibleElement elt) {
		return elt instanceof Note || elt instanceof Chord || elt instanceof Rest || elt instanceof RestChord;
	}

	private VisibleElement modelAt(final int index) {
		if (modelStaff == null || index < 0 || index >= modelStaff.getElementsCount()) {
			return null;
		}
		return modelStaff.getElement(index);
	}

	private int modelSize() {
		return modelStaff == null ? 0 : modelStaff.getElementsCount();
	}

	private static String objectType(final VisibleElement elt) {
		if (elt == null) {
			return "";
		}
		if (elt instanceof UserObject) {
			return "User";
		}
		if (elt instanceof Note) {
			return "Note";
		}
		if (elt instanceof Chord) {
			return "Chord";
		}
		if (elt instanceof Rest) {
			return "Rest";
		}
		if (elt instanceof RestChord) {
			return "RestChord";
		}
		if (elt instanceof MultiRestBar) {
			return "RestMultiBar";
		}
		if (elt instanceof Bar) {
			return "Bar";
		}
		if (elt instanceof Clef) {
			return "Clef";
		}
		if (elt instanceof KeySignature) {
			return "Key";
		}
		if (elt instanceof TimeSignature) {
			return "TimeSig";
		}
		if (elt instanceof Dynamic) {
			return "Dynamic";
		}
		if (elt instanceof Tempo) {
			return "Tempo";
		}
		if (elt instanceof TempoVariance) {
			return "TempoVariance";
		}
		if (elt instanceof InstrumentChange) {
			return "Instrument";
		}
		if (elt instanceof Text) {
			return "Text";
		}
		if (elt instanceof Ending) {
			return "Ending";
		}
		if (elt instanceof Boundary) {
			return "Boundary";
		}
		if (elt instanceof Marker) {
			return "Marker";
		}
		if (elt instanceof Flow) {
			return "Flow";
		}
		if (elt instanceof Mpc) {
			return "MPC";
		}
		if (elt instanceof SustainPedal) {
			return "SustainPedal";
		}
		return elt.getClass().getSimpleName();
	}

	private Varargs userProp(final Ref ref, final String prop) {
		final VisibleElement elt = modelAt(ref.index);
		if (!(elt instanceof final UserObject user)) {
			return LuaValue.NIL;
		}
		final String raw = user.getProperty(prop);
		if (raw == null) {
			return LuaValue.NIL;
		}
		final String decoded = decodeScalar(raw);
		if (decoded.equalsIgnoreCase("Y") || decoded.equalsIgnoreCase("true")) {
			return LuaValue.TRUE;
		}
		if (decoded.equalsIgnoreCase("N") || decoded.equalsIgnoreCase("false")) {
			return LuaValue.FALSE;
		}
		try {
			return LuaValue.valueOf(Double.parseDouble(decoded));
		} catch (final NumberFormatException e) {
			return LuaValue.valueOf(decoded);
		}
	}

	private Varargs objProp(final Ref ref, final String prop) {
		final VisibleElement elt = modelAt(ref.index);
		if (elt == null) {
			return LuaValue.NIL;
		}
		if ("Visibility".equals(prop)) {
			final String visibility = objVisibilityName(elt.getVisibility());
			return LuaValue.valueOf(visibility == null ? "Default" : visibility);
		}
		if ("Pos".equals(prop)) {
			return LuaValue.valueOf(staffPosition(elt));
		}
		if ("Color".equals(prop)) {
			return elt.getColor() == null ? LuaValue.NIL : LuaValue.valueOf(elt.getColor());
		}
		if ("Wide".equals(prop)) {
			return LuaValue.valueOf(elt.isWide());
		}
		if (elt instanceof final MultiRestBar rest && "NumBars".equals(prop)) {
			return LuaValue.valueOf(rest.getBarCount());
		}
		if (elt instanceof final InstrumentChange instrument && "Trans".equals(prop)) {
			return LuaValue.valueOf(instrument.getInstrument().getTransposition());
		}
		if (elt instanceof final Bar bar && "Style".equals(prop)) {
			return bar.getStyle() == null ? LuaValue.NIL : LuaValue.valueOf(bar.getStyle().name());
		}
		if (elt instanceof final Text text && "Text".equals(prop)) {
			return LuaValue.valueOf(text.getText() == null ? "" : text.getText());
		}
		if (elt instanceof final UserObject user) {
			if ("Class".equals(prop)) {
				return LuaValue.valueOf(user.getObjectClass().getLabel());
			}
			final String raw = user.getProperty(prop);
			if (raw != null) {
				return nwctxtToLua(NwctxtValue.parse(raw));
			}
		}
		if ("Dur".equals(prop)) {
			final Duration duration = durationOf(elt);
			if (duration != null) {
				return LuaValue.valueOf(durationToken(duration));
			}
		}
		if ("Opts".equals(prop) && elt instanceof final SoundingElement sounding) {
			final StringBuilder sb = new StringBuilder();
			if (sounding.isSlur()) {
				if (sb.length() > 0) {
					sb.append(',');
				}
				sb.append("Slur=").append(sounding.getSlurDirection() == SlurDirection.DOWNWARD ? "Downward"
						: "Upward");
			}
			if (sounding.getBeamPosition() != null) {
				if (sb.length() > 0) {
					sb.append(',');
				}
				sb.append("Beam=").append(sounding.getBeamPosition().name());
			}
			if (sounding.getStemDirection() != StemDirection.AUTO) {
				if (sb.length() > 0) {
					sb.append(',');
				}
				sb.append("Stem=").append(sounding.getStemDirection() == StemDirection.DOWN ? "Down" : "Up");
			}
			return LuaValue.valueOf(sb.toString());
		}
		if ("Opts".equals(prop) && elt instanceof final Dynamic dynamic) {
			return LuaValue.valueOf("Velocity=" + dynamic.getVelocity());
		}
		if ("Type".equals(prop) && elt instanceof final Clef clef) {
			return LuaValue.valueOf(clef.getType().getValue());
		}
		if ("OctaveShift".equals(prop) && elt instanceof final Clef clef) {
			return LuaValue.valueOf(clef.getOctaveShift().getValue());
		}
		if ("Status".equals(prop) && elt instanceof final SustainPedal pedal) {
			return LuaValue.valueOf(pedal.getStatus().name());
		}
		return LuaValue.NIL;
	}

	private Varargs propTable(final Ref ref) {
		final LuaTable result = new LuaTable();
		final VisibleElement elt = modelAt(ref.index);
		if (elt == null) {
			return result;
		}
		result.set("Pos", LuaValue.valueOf(staffPosition(elt)));
		final String visibility = objVisibilityName(elt.getVisibility());
		if (visibility != null) {
			result.set("Visibility", LuaValue.valueOf(visibility));
		}
		if (elt.getColor() != null) {
			result.set("Color", LuaValue.valueOf(elt.getColor()));
		}
		if (elt.isWide()) {
			result.set("Wide", LuaValue.TRUE);
		}
		if (elt instanceof final Bar bar && bar.getStyle() != null) {
			result.set("Style", LuaValue.valueOf(bar.getStyle().name()));
		}
		if (elt instanceof final SustainPedal pedal) {
			result.set("Status", LuaValue.valueOf(pedal.getStatus().name()));
		}
		if (elt instanceof final UserObject user) {
			result.set("Class", LuaValue.valueOf(user.getObjectClass().getLabel()));
			for (final Map.Entry<String, String> entry : user.getProperties().entrySet()) {
				result.set(entry.getKey(), nwctxtToLua(NwctxtValue.parse(entry.getValue())));
			}
		}
		if (modelElementHasDuration(elt)) {
			final Duration duration = durationOf(elt);
			if (duration != null) {
				result.set("Dur", LuaValue.valueOf(durationToken(duration)));
			}
		}
		return result;
	}

	private static boolean modelElementHasDuration(final VisibleElement elt) {
		return elt instanceof SoundingElement || elt instanceof Rest || elt instanceof RestChord;
	}

	private static Duration durationOf(final VisibleElement elt) {
		if (elt instanceof final SoundingElement sounding) {
			return sounding.getDuration();
		}
		if (elt instanceof final Rest rest) {
			return rest.getDuration();
		}
		if (elt instanceof final RestChord restChord) {
			return restChord.getChord().getDuration();
		}
		return null;
	}

	private static String durationToken(final Duration duration) {
		if (duration == null) {
			return "";
		}
		final String base = switch (duration.getDuration()) {
		case WHOLE -> "Whole";
		case HALF -> "Half";
		case QUARTER -> "4th";
		case EIGHTH -> "8th";
		case SIXTEENTH -> "16th";
		case THIRTY_SECOND -> "32nd";
		case SIXTY_FOURTH -> "64th";
		};
		final StringBuilder sb = new StringBuilder(base);
		if (duration.getDotted() == 1) {
			sb.append('.');
		} else if (duration.getDotted() == 2) {
			sb.append("..");
		}
		if (duration.getTupletDivisor() > 1) {
			sb.append('x').append(duration.getTupletTime()).append('/').append(duration.getTupletDivisor());
		}
		return sb.toString();
	}

	private static LuaValue nwctxtToLua(final NwctxtValue value) {
		if (value == null || value.getItems().isEmpty()) {
			return LuaValue.NIL;
		}
		boolean hasProperty = false;
		boolean hasScalar = false;
		for (final NwctxtValue.Item item : value.getItems()) {
			if (item instanceof NwctxtValue.Property) {
				hasProperty = true;
			} else {
				hasScalar = true;
			}
		}
		if (!hasProperty && hasScalar && value.getItems().size() == 1
				&& value.getItems().get(0) instanceof final NwctxtValue.Scalar scalar) {
			return scalarToLua(scalar.text());
		}
		final LuaTable table = new LuaTable();
		int index = 1;
		for (final NwctxtValue.Item item : value.getItems()) {
			if (item instanceof final NwctxtValue.Property property) {
				table.set(property.key(), nwctxtToLua(property.value()));
			} else if (item instanceof final NwctxtValue.Scalar scalar) {
				table.set(index++, scalarToLua(scalar.text()));
			}
		}
		return table;
	}

	private static LuaValue scalarToLua(final String text) {
		if (text == null) {
			return LuaValue.NIL;
		}
		if ("Y".equalsIgnoreCase(text) || "true".equalsIgnoreCase(text)) {
			return LuaValue.TRUE;
		}
		if ("N".equalsIgnoreCase(text) || "false".equalsIgnoreCase(text)) {
			return LuaValue.FALSE;
		}
		try {
			return LuaValue.valueOf(Double.parseDouble(text));
		} catch (final NumberFormatException e) {
			return LuaValue.valueOf(text);
		}
	}

	private static String objVisibilityName(final Visibility visibility) {
		if (visibility == null) {
			return null;
		}
		return switch (visibility) {
		case DEFAULT -> "Default";
		case ALWAYS -> "Always";
		case TOP_STAFF -> "TopStaff";
		case SINGLE_STAFF_PRINTS -> "SingleStaff";
		case MULTI_STAFF_PRINTS -> "MultiStaff";
		case NEVER -> "Never";
		};
	}

	private static boolean hasNoteAt(final VisibleElement elt, final float wanted) {
		if (Float.isNaN(wanted)) {
			return false;
		}
		SoundingElement sounding = null;
		if (elt instanceof final SoundingElement s) {
			sounding = s;
		} else if (elt instanceof final RestChord rc) {
			sounding = rc.getChord();
		}
		if (sounding == null) {
			return false;
		}
		for (int i = 0; i < sounding.getPositionCount(); i++) {
			if (Math.abs(sounding.getPosition(i) - wanted) < 0.001f) {
				return true;
			}
		}
		if (sounding instanceof final Chord chord) {
			for (int i = 0; i < chord.getPosition2Count(); i++) {
				if (Math.abs(chord.getPosition2(i) - wanted) < 0.001f) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean isGrace(final VisibleElement elt) {
		return elt instanceof SoundingElement s && s.isGrace();
	}

	private boolean isSlurIn(final VisibleElement elt) {
		final MusicalElement view = viewElementFor(elt);
		return view instanceof final PositionedMusicalElement p && !p.getIncomingSlurTies().isEmpty();
	}

	private boolean isTieIn(final int index) {
		final VisibleElement current = modelAt(index);
		if (!(current instanceof final SoundingElement currentSounding) || currentSounding.isGrace()) {
			return false;
		}
		for (int i = index - 1; i >= 0; i--) {
			final VisibleElement previous = modelAt(i);
			if (previous instanceof final SoundingElement prev && !prev.isGrace()) {
				if (!prev.hasAnyTie()) {
					return false;
				}
				for (int p = 0; p < currentSounding.getPositionCount(); p++) {
					final float pos = currentSounding.getPosition(p);
					for (int q = 0; q < prev.getPositionCount(); q++) {
						if (Math.abs(prev.getPosition(q) - pos) < 0.001f
								&& (prev.isTie() || prev.isTie(q))) {
							return true;
						}
					}
				}
				return false;
			}
		}
		return false;
	}

	private boolean hasLyric(final VisibleElement elt) {
		final MusicalElement view = viewElementFor(elt);
		return view instanceof final PositionedMusicalElement p && !p.getLyrics().isEmpty();
	}

	private boolean isMelisma(final int index) {
		final VisibleElement elt = modelAt(index);
		final MusicalElement view = viewElementFor(elt);
		if (view instanceof final PositionedMusicalElement p) {
			for (final var syllable : p.getLyrics()) {
				if (syllable.hyphenAfter() || syllable.text().endsWith("_")) {
					return true;
				}
			}
		}
		return false;
	}

	private int syllableCounter(final int index) {
		int count = 0;
		for (int i = 0; i <= index && i < modelSize(); i++) {
			if (hasLyric(modelAt(i))) {
				count++;
			}
		}
		return count;
	}

	private Varargs xyLyric(final Ref ref, final int lyricRow) {
		final VisibleElement elt = modelAt(ref.index);
		final MusicalElement view = viewElementFor(elt);
		if (view instanceof final PositionedMusicalElement p) {
			boolean found = false;
			for (final var syllable : p.getLyrics()) {
				if (syllable.line() == lyricRow - 1) {
					found = true;
					break;
				}
			}
			if (!found && lyricRow > 1) {
				return LuaValue.NIL;
			}
			final double x = (p.getPosition() - (currentView() == null ? 0 : currentView().getPosition()))
					/ noteheadWidthPx() - reservedWidthUnits;
			return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(x), LuaValue.valueOf(relativeY(ref)),
					LuaValue.valueOf("Center") });
		}
		return LuaValue.NIL;
	}

	private Varargs lyricSyllable(final Ref ref, final int lyricLine, final int offset) {
		int idx = ref.index;
		final int step = Integer.signum(offset);
		int remaining = Math.abs(offset);
		while (true) {
			final VisibleElement elt = modelAt(idx);
			final MusicalElement view = viewElementFor(elt);
			if (view instanceof final PositionedMusicalElement p) {
				for (final var syllable : p.getLyrics()) {
					if (syllable.line() == lyricLine - 1 && !syllable.skip()) {
						if (remaining == 0) {
							final String sep = syllable.hyphenAfter() ? "-"
									: syllable.spaceAfter() ? " " : null;
							return sep == null
									? LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(syllable.text()),
											LuaValue.NIL })
									: LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(syllable.text()),
											LuaValue.valueOf(sep) });
						}
						remaining--;
						break;
					}
				}
			}
			if (step == 0) {
				break;
			}
			idx += step;
			if (idx < 0 || idx >= modelSize()) {
				break;
			}
		}
		return LuaValue.varargsOf(new LuaValue[] { LuaValue.NIL, LuaValue.NIL });
	}

	private Varargs uiCall(final String method, final Varargs args) {
		if (!"create".equals(eventContext) && !"menuClick".equals(eventContext)) {
			return LuaValue.NIL;
		}
		if (session != null) {
			session.suspendTimeout();
		}
		try {
			return onEdt(() -> runUiDialog(method, args));
		} catch (final RuntimeException e) {
			if (e.getCause() instanceof final RuntimeException cause) {
				throw cause;
			}
			throw e;
		} finally {
			if (session != null) {
				session.resumeTimeout();
			}
		}
	}

	private static Varargs onEdt(final java.util.concurrent.Callable<Varargs> action) {
		if (SwingUtilities.isEventDispatchThread()) {
			try {
				return action.call();
			} catch (final Exception e) {
				throw new IllegalStateException(e);
			}
		}
		final Varargs[] result = new Varargs[1];
		final RuntimeException[] error = new RuntimeException[1];
		try {
			SwingUtilities.invokeAndWait(() -> {
				try {
					result[0] = action.call();
				} catch (final Exception e) {
					error[0] = new IllegalStateException(e);
				}
			});
		} catch (final Exception e) {
			throw new IllegalStateException(e);
		}
		if (error[0] != null) {
			throw error[0];
		}
		return result[0];
	}

	private Varargs runUiDialog(final String method, final Varargs args) {
		switch (method) {
		case "msgbox": {
			JOptionPane.showMessageDialog(null, args.arg1().optjstring(""),
					args.arg(2).optjstring("NoteWorthy Composer"), JOptionPane.INFORMATION_MESSAGE);
			return LuaValue.valueOf(1);
		}
		case "askbox": {
			final int flags = args.arg(3).optint(1);
			final int result = JOptionPane.showOptionDialog(null, args.arg1().optjstring(""),
					args.arg(2).optjstring("NoteWorthy Composer"), JOptionPane.YES_NO_OPTION,
					JOptionPane.QUESTION_MESSAGE, null, new Object[] { "Yes", "No" },
					flags == 2 ? "No" : "Yes");
			if (result == JOptionPane.YES_OPTION) {
				return LuaValue.valueOf(1);
			}
			if (result == JOptionPane.NO_OPTION) {
				return LuaValue.valueOf(0);
			}
			cancelled = true;
			return LuaValue.NIL;
		}
		case "prompt":
			return uiPrompt(args);
		case "fontdlg":
			return uiFontDialog(args);
		default:
			return LuaValue.NIL;
		}
	}

	private Varargs uiPrompt(final Varargs args) {
		final String message = args.arg1().optjstring("");
		String datatype = args.narg() >= 2 && args.arg(2).isstring() ? args.arg(2).tojstring() : "*";
		if (datatype.startsWith("|")) {
			return uiListPrompt(message, datatype, args.narg() >= 3 ? args.arg(3).optjstring("") : null);
		}
		if ("&".equals(datatype)) {
			return uiMultiPrompt(message, args.arg(3), args.narg() >= 4 ? args.arg(4) : null);
		}
		if ((datatype.isEmpty() || "*".equals(datatype) || "_".equals(datatype) || datatype.startsWith("#")
				|| datatype.startsWith("@")) && args.narg() >= 3) {
			// Non-list prompts: the third argument is the default value.
			return uiScalarPrompt(message, datatype, args.arg(3));
		}
		return uiScalarPrompt(message, datatype, LuaValue.NIL);
	}

	private Varargs uiListPrompt(final String message, final String encoded, final String defaultValue) {
		final List<String> values = new ArrayList<>();
		for (final String part : encoded.split("\\|")) {
			if (!part.isEmpty()) {
				values.add(part);
			}
		}
		if (values.isEmpty()) {
			return LuaValue.NIL;
		}
		final JComboBox<String> combo = new JComboBox<>(values.toArray(String[]::new));
		if (defaultValue != null && values.contains(defaultValue)) {
			combo.setSelectedItem(defaultValue);
		}
		final int result = JOptionPane.showConfirmDialog(null, combo, message, JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.QUESTION_MESSAGE);
		if (result != JOptionPane.OK_OPTION) {
			cancelled = true;
			return LuaValue.NIL;
		}
		final Object selected = combo.getSelectedItem();
		return selected == null ? LuaValue.NIL : LuaValue.valueOf(selected.toString());
	}

	private Varargs uiMultiPrompt(final String message, final LuaValue listValue, final LuaValue defaultValue) {
		final DefaultListModel<String> model = new DefaultListModel<>();
		if (listValue.istable()) {
			final LuaTable list = listValue.checktable();
			for (int i = 1; i <= list.length(); i++) {
				model.addElement(list.get(i).tojstring());
			}
		}
		final JList<String> jlist = new JList<>(model);
		jlist.setSelectionMode(javax.swing.ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
		if (defaultValue != null && defaultValue.istable()) {
			final LuaTable def = defaultValue.checktable();
			final List<Integer> indexes = new ArrayList<>();
			for (int i = 1; i <= def.length(); i++) {
				final String wanted = def.get(i).tojstring();
				for (int k = 0; k < model.size(); k++) {
					if (model.get(k).equals(wanted)) {
						indexes.add(k);
					}
				}
			}
			jlist.setSelectedIndices(indexes.stream().mapToInt(Integer::intValue).toArray());
		}
		final int result = JOptionPane.showConfirmDialog(null, new JScrollPane(jlist), message,
				JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
		if (result != JOptionPane.OK_OPTION) {
			cancelled = true;
			return LuaValue.NIL;
		}
		final LuaTable resultTable = new LuaTable();
		int n = 1;
		for (final String selected : jlist.getSelectedValuesList()) {
			resultTable.set(n++, LuaValue.valueOf(selected));
		}
		return resultTable;
	}

	private Varargs uiScalarPrompt(final String message, final String datatype, final LuaValue defaultValue) {
		if ("_".equals(datatype)) {
			final JTextArea area = new JTextArea(defaultValue == null || defaultValue.isnil() ? ""
					: defaultValue.tojstring(), 6, 30);
			final int result = JOptionPane.showConfirmDialog(null, new JScrollPane(area), message,
					JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
			if (result != JOptionPane.OK_OPTION) {
				cancelled = true;
				return LuaValue.NIL;
			}
			return LuaValue.valueOf(area.getText());
		}
		final String initial = defaultValue == null || defaultValue.isnil() ? "" : defaultValue.tojstring();
		final String answer = (String) JOptionPane.showInputDialog(null, message, "NoteWorthy Composer",
				JOptionPane.QUESTION_MESSAGE, null, null, initial);
		if (answer == null) {
			cancelled = true;
			return LuaValue.NIL;
		}
		if (datatype.startsWith("#")) {
			final boolean isFloat = datatype.startsWith("#.#");
			final String range = datatype.contains("[") ? datatype.substring(datatype.indexOf('[') + 1) : "";
			double min = Double.NEGATIVE_INFINITY;
			double max = Double.POSITIVE_INFINITY;
			if (!range.isEmpty()) {
				final String clean = range.substring(0, range.endsWith("]") ? range.length() - 1 : range.length());
				final String[] parts = clean.split(",");
				try {
					if (parts.length >= 1 && !parts[0].isBlank()) {
						min = Double.parseDouble(parts[0].trim());
					}
					if (parts.length >= 2 && !parts[1].isBlank()) {
						max = Double.parseDouble(parts[1].trim());
					}
				} catch (final NumberFormatException e) {
					// ignore malformed range
				}
			}
			try {
				final double value = Double.parseDouble(answer.trim());
				final double clamped = Math.max(min, Math.min(max, value));
				return isFloat ? LuaValue.valueOf(clamped) : LuaValue.valueOf((int) Math.round(clamped));
			} catch (final NumberFormatException e) {
				return LuaValue.NIL;
			}
		}
		if (datatype.startsWith("@")) {
			final String[] parts = answer.trim().split("[,\\s]+");
			if (parts.length >= 2) {
				try {
					return pair(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]));
				} catch (final NumberFormatException e) {
					return LuaValue.NIL;
				}
			}
		}
		return LuaValue.valueOf(answer);
	}

	private Varargs uiFontDialog(final Varargs args) {
		final String initialFace = args.arg1().optjstring("Times New Roman");
		final double initialSize = args.arg(2).optdouble(8.0);
		final String initialStyle = args.arg(3).optjstring("r");
		final JTextField face = new JTextField(initialFace, 24);
		final JSpinner size = new JSpinner(new SpinnerNumberModel(initialSize, 1.0, 200.0, 0.5));
		final JComboBox<String> style = new JComboBox<>(new String[] { "r", "b", "i", "bi" });
		style.setSelectedItem(initialStyle);
		final JPanel panel = new JPanel(new GridLayout(3, 2, 4, 4));
		panel.add(new JLabel("Typeface"));
		panel.add(face);
		panel.add(new JLabel("Size"));
		panel.add(size);
		panel.add(new JLabel("Style"));
		panel.add(style);
		final int result = JOptionPane.showConfirmDialog(null, panel, "Font", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE);
		if (result != JOptionPane.OK_OPTION) {
			cancelled = true;
			return LuaValue.NIL;
		}
		return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(face.getText()),
				LuaValue.valueOf(((Number) size.getValue()).doubleValue()),
				LuaValue.valueOf(String.valueOf(style.getSelectedItem())) });
	}

	private Varargs notePos(final Ref ref, final int noteNumber) {
		final SoundingElement sounding = soundingAt(ref.index);
		if (sounding == null || noteNumber < 1 || noteNumber > sounding.getPositionCount()) {
			return LuaValue.NIL;
		}
		return LuaValue.valueOf(sounding.getPosition(noteNumber - 1));
	}

	private Varargs notePitchPos(final Ref ref, final int noteNumber) {
		final SoundingElement sounding = soundingAt(ref.index);
		if (sounding == null || noteNumber < 1 || noteNumber > sounding.getPositionCount()) {
			return LuaValue.NIL;
		}
		final float pos = sounding.getPosition(noteNumber - 1);
		final Accidental acc = sounding.getAccidental(noteNumber - 1);
		final String text = (acc == null ? "" : accidentalChar(acc)) + formatNumber(pos);
		return LuaValue.valueOf(text);
	}

	private static String accidentalChar(final Accidental acc) {
		return switch (acc) {
		case NATURAL -> "n";
		case SHARP -> "#";
		case FLAT -> "b";
		case DOUBLE_SHARP -> "x";
		case DOUBLE_FLAT -> "v";
		};
	}

	private static String formatNumber(final float value) {
		if (value == (int) value) {
			return Integer.toString((int) value);
		}
		return Float.toString(value);
	}

	private Varargs durationBase(final Ref ref, final int noteNumber, final boolean longName) {
		final SoundingElement sounding = soundingAt(ref.index);
		final Duration duration = sounding != null ? sounding.getDuration()
				: modelAt(ref.index) instanceof final Rest rest ? rest.getDuration() : null;
		if (duration == null) {
			return LuaValue.NIL;
		}
		final NoteDuration nd = duration.getDuration();
		if (longName) {
			return LuaValue.valueOf(switch (nd) {
			case WHOLE -> "Whole";
			case HALF -> "Half";
			case QUARTER -> "Quarter";
			case EIGHTH -> "Eighth";
			case SIXTEENTH -> "Sixteenth";
			case THIRTY_SECOND -> "Thirtysecond";
			case SIXTY_FOURTH -> "Sixtyfourth";
			});
		}
		return LuaValue.valueOf(switch (nd) {
		case WHOLE -> "Whole";
		case HALF -> "Half";
		case QUARTER -> "4th";
		case EIGHTH -> "8th";
		case SIXTEENTH -> "16th";
		case THIRTY_SECOND -> "32nd";
		case SIXTY_FOURTH -> "64th";
		});
	}

	private int stemDir(final Ref ref, final int noteNumber) {
		final MusicalElement view = viewElementFor(modelAt(ref.index));
		if (view instanceof final PositionedMusicalElement positioned) {
			final NoteHeadItem head = noteHead(positioned, noteNumber);
			if (head != null) {
				return head.getStemDirection() == StemDirection.DOWN ? -1 : 1;
			}
		}
		final SoundingElement sounding = soundingAt(ref.index);
		if (sounding != null && sounding.getStemDirection() == StemDirection.DOWN) {
			return -1;
		}
		return 1;
	}

	private Varargs isBeamed(final Ref ref, final int noteNumber) {
		final SoundingElement sounding = soundingAt(ref.index);
		if (sounding == null) {
			return LuaValue.NIL;
		}
		if (sounding.getBeamPosition() == null) {
			return LuaValue.FALSE;
		}
		return LuaValue.valueOf(switch (sounding.getBeamPosition()) {
		case FIRST -> "First";
		case MIDDLE -> "Middle";
		case END -> "End";
		});
	}

	private Varargs isDotted(final Ref ref, final int noteNumber) {
		final SoundingElement sounding = soundingAt(ref.index);
		final Duration duration = sounding != null ? sounding.getDuration()
				: modelAt(ref.index) instanceof final Rest rest ? rest.getDuration() : null;
		if (duration == null) {
			return LuaValue.NIL;
		}
		return duration.getDotted() > 0 ? LuaValue.valueOf(duration.getDotted()) : LuaValue.FALSE;
	}

	private Varargs isTriplet(final Ref ref, final int noteNumber) {
		final SoundingElement sounding = soundingAt(ref.index);
		final Duration duration = sounding != null ? sounding.getDuration()
				: modelAt(ref.index) instanceof final Rest rest ? rest.getDuration() : null;
		if (duration == null) {
			return LuaValue.NIL;
		}
		if (duration.getTupletDivisor() <= 1) {
			return LuaValue.FALSE;
		}
		return LuaValue.valueOf(switch (duration.getTupletPosition() == null ? TupletPosition.MIDDLE
				: duration.getTupletPosition()) {
		case FIRST -> "First";
		case MIDDLE -> "Middle";
		case END -> "End";
		});
	}

	private interface BoolCheck {
		Boolean check(VisibleElement elt);
	}

	private Varargs booleanOrNil(final Ref ref, final BoolCheck check) {
		final Boolean result = check.check(modelAt(ref.index));
		return result == null ? LuaValue.NIL : LuaValue.valueOf(result);
	}

	private static Boolean hasArticulation(final VisibleElement elt, final String method) {
		if (!(elt instanceof final SoundingElement sounding)) {
			return null;
		}
		final Articulation target = switch (method) {
		case "isAccented" -> Articulation.ACCENT;
		case "isMarcato" -> Articulation.MARCATO;
		case "isStaccatissimo" -> Articulation.STACCATISSIMO;
		case "isStaccato" -> Articulation.STACCATO;
		case "isTenuto" -> Articulation.TENUTO;
		default -> null;
		};
		if ("isCresc".equals(method)) {
			return sounding.getHairPin() == HairPin.CRESCENDO;
		}
		if ("isDecresc".equals(method)) {
			return sounding.getHairPin() == HairPin.DIMINUENDO;
		}
		return target != null && sounding.isArticulation(target);
	}

	private static int articulationCount(final VisibleElement elt) {
		return elt instanceof final SoundingElement sounding ? sounding.getArticulations().size() : 0;
	}

	private SoundingElement soundingAt(final int index) {
		final VisibleElement elt = modelAt(index);
		if (elt instanceof final SoundingElement sounding) {
			return sounding;
		}
		if (elt instanceof final RestChord restChord) {
			return restChord.getChord();
		}
		return null;
	}

	private static NoteHeadItem noteHead(final PositionedMusicalElement positioned, final int noteNumber) {
		final var heads = positioned.getNoteHeads();
		if (noteNumber < 1 || noteNumber > heads.size()) {
			return heads.isEmpty() ? null : heads.get(0);
		}
		return heads.get(noteNumber - 1);
	}

	private static double staffPosition(final VisibleElement elt) {
		return elt == null ? 0 : elt.getPosition(0);
	}

	private static boolean isHidden(final VisibleElement elt) {
		if (elt == null) {
			return false;
		}
		return elt.getVisibility() == Visibility.NEVER;
	}

	private double startTick(final int index) {
		if (modelStaff == null) {
			return 0;
		}
		long tick = 0;
		final int limit = Math.min(index, modelStaff.getElementsCount());
		for (int i = 0; i < limit; i++) {
			tick += modelDuration(modelStaff.getElement(i));
		}
		return tick;
	}

	private static long modelDuration(final VisibleElement elt) {
		if (elt instanceof final SoundingElement sounding) {
			if (sounding.isGrace()) {
				return 0;
			}
			return durationTicks(sounding.getDuration());
		}
		if (elt instanceof final Rest rest) {
			return durationTicks(rest.getDuration());
		}
		if (elt instanceof final RestChord restChord) {
			return durationTicks(restChord.getChord().getDuration());
		}
		return 0;
	}

	private static long durationTicks(final Duration duration) {
		if (duration == null) {
			return 0;
		}
		long base = duration.getDuration().tick;
		if (duration.getTupletDivisor() > 1) {
			base = base * duration.getTupletTime() / duration.getTupletDivisor();
		}
		final int dots = duration.getDotted();
		if (dots == 1) {
			base = base * 3 / 2;
		} else if (dots == 2) {
			base = base * 7 / 4;
		}
		return base;
	}

	private MusicalElement findViewElement(final StaffEditor staff, final VisibleElement model) {
		if (staff == null || model == null) {
			return null;
		}
		for (int i = 0; i < staff.getElementsCount(); i++) {
			final MusicalElement element = staff.getElement(i);
			if (element.getModelElement() == model) {
				return element;
			}
		}
		return null;
	}

	private MusicalElement viewElementFor(final VisibleElement model) {
		return findViewElement(viewStaff, model);
	}

	private MusicalElement currentView() {
		if (viewElement != null) {
			return viewElement;
		}
		return viewElementFor(currentObject);
	}

	private double geometryX(final Ref ref) {
		final MusicalElement current = currentView();
		final MusicalElement targetView = viewElementFor(modelAt(ref.index));
		if (current == null || targetView == null) {
			return 0;
		}
		if (targetView == current) {
			return 0;
		}
		return (targetView.getPosition() - current.getPosition()) / noteheadWidthPx() - reservedWidthUnits;
	}

	private double geometryRight(final Ref ref) {
		final MusicalElement current = currentView();
		final MusicalElement targetView = viewElementFor(modelAt(ref.index));
		if (current == null || targetView == null) {
			return geometryX(ref);
		}
		if (targetView == current) {
			return 0;
		}
		final double right = targetView.getPosition() + targetView.getDrawMaxX(viewerMode, zoom);
		return (right - current.getPosition()) / noteheadWidthPx() - reservedWidthUnits;
	}

	private double relativeY(final Ref ref) {
		return staffPosition(modelAt(ref.index)) - staffPosition(currentObject);
	}

	private Varargs xyNoteHead(final Ref ref, final int noteNumber) {
		final VisibleElement elt = modelAt(ref.index);
		final PositionedMusicalElement positioned = elt == null ? null
				: viewElementFor(elt) instanceof final PositionedMusicalElement p ? p : null;
		double x = geometryX(ref);
		double y = relativeY(ref);
		int headCode = 'o';
		if (elt instanceof final SoundingElement sounding) {
			final int idx = Math.max(0, Math.min(noteNumber - 1, sounding.getPositionCount() - 1));
			if (sounding.getPositionCount() > 0) {
				y = sounding.getPosition(idx) - staffPosition(currentObject);
			}
			headCode = noteheadChar(sounding.getNoteheadShape());
		}
		return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(x), LuaValue.valueOf(y),
				LuaValue.valueOf(headCode) });
	}

	private Varargs xyStemAnchor(final Ref ref, final int direction) {
		final double x = geometryX(ref) + (direction < 0 ? -0.5 : 0.5);
		return pair(x, relativeY(ref));
	}

	private Varargs xyStemTip(final Ref ref, final int direction) {
		final double dir = direction == 0 ? stemDir(ref, 1) : direction;
		final double x = geometryX(ref) + (dir > 0 ? 0.5 : -0.5);
		final double y = relativeY(ref) + 4 * dir;
		return pair(x, y);
	}

	private static int noteheadChar(final NoteheadShape shape) {
		return switch (shape) {
		case BLANK -> 'z';
		case X -> 'x';
		case HARMONIC -> 'h';
		case DIAMOND -> 'd';
		case NON_PITCHED -> '/';
		case STANDARD -> 'o';
		default -> 'o';
		};
	}

	private int barCounter(final int index) {
		if (modelStaff == null) {
			return 0;
		}
		int count = 0;
		for (int i = 0; i < index && i < modelStaff.getElementsCount(); i++) {
			if (modelStaff.getElement(i) instanceof Bar) {
				count++;
			}
		}
		return count;
	}

	// -- drawing ----------------------------------------------------------

	private Varargs drawCall(final String method, final Varargs args) {
		switch (method) {
		case "setFontClass":
			setFontClass(args.arg1().optjstring("StaffItalic"));
			return LuaValue.NIL;
		case "setFont":
			setFont(args.arg1().optjstring(""), args.arg(2).optdouble(10), args.arg(3).optjstring("r"));
			return LuaValue.NIL;
		case "setFontSize":
			setFontSize(args.arg1().optdouble(fontSizeY));
			return LuaValue.NIL;
		default:
			return drawCall2(method, args);
		}
	}

	private Varargs drawCall2(final String method, final Varargs args) {
		switch (method) {
		case "setFontStyle":
			setFontStyle(args.arg1().optjstring("r"));
			return LuaValue.NIL;
		case "setTypeface":
			setTypeface(args.arg1().optjstring(typeface));
			return LuaValue.NIL;
		case "getTypeface":
			return LuaValue.valueOf(typeface);
		case "getFontSize":
			return LuaValue.valueOf(fontSizeY);
		case "getFontStyle":
			return LuaValue.valueOf(styleString(fontStyle));
		case "getMicrons":
			return getMicrons(args.arg(1).optdouble(1.0), args.arg(2).optdouble(1.0));
		case "getAspectRatio":
			return LuaValue.valueOf(noteheadWidthPx() / yUnitPx());
		case "calcTextSize":
			return calcTextSize(args.arg1().optjstring(""));
		case "isDrawing":
			return LuaValue.valueOf(drawing);
		case "isAutoInsert":
			return LuaValue.valueOf(viewElement != null && viewElement.isAutoInsert());
		case "isHidden":
			return LuaValue.valueOf(isHidden(currentObject));
		case "width":
			return LuaValue.valueOf(reservedWidthUnits);
		case "getTarget":
			return LuaValue.valueOf(target);
		case "getPageCounter":
			return LuaValue.valueOf(drawContext != null && drawContext.getPageRenderContext() != null
					? drawContext.getPageRenderContext().pageNumber() : 1);
		case "getSystemCounter":
			return LuaValue.valueOf(drawContext != null && drawContext.getPageRenderContext() != null
					? drawContext.getPageRenderContext().systemNumber() : 1);
		case "getPageRect":
			return pageRect();
		case "getPageSetup":
			return pageSetup(args.arg1().optjstring(""));
		case "getPageMargin":
			return pageMargin(args.arg1().optjstring(""));
		case "getSongInfo":
			return songInfo(args.arg1().optjstring(""));
		case "getStaffProp":
			return staffProp(args.arg1().optjstring(""));
		case "setPen":
			penStyle = args.arg1().optjstring("solid");
			penMicrons = args.arg(2).optdouble(penMicrons);
			return LuaValue.NIL;
		case "setWhiteout":
			whiteout = args.narg() == 0 || args.arg1().optboolean(false);
			return LuaValue.NIL;
		case "opaqueMode":
			if (args.narg() == 0) {
				return LuaValue.valueOf(opaque);
			}
			opaque = args.arg1().optboolean(false);
			return LuaValue.NIL;
		case "alignText":
			textV = args.arg1().optjstring("baseline");
			textH = args.arg(2).optjstring("left");
			return LuaValue.NIL;
		case "moveTo":
			drawX = args.arg1().optdouble(drawX);
			drawY = args.arg(2).optdouble(drawY);
			return LuaValue.NIL;
		case "moveBy":
			drawX += args.arg1().optdouble(0);
			drawY += args.arg(2).optdouble(0);
			return LuaValue.NIL;
		case "xyPos":
			return pair(drawX, drawY);
		case "line":
			line(args);
			return LuaValue.NIL;
		case "lineBy":
			lineBy(args);
			return LuaValue.NIL;
		case "bezier":
			bezier(args);
			return LuaValue.NIL;
		case "curve":
			curve(args);
			return LuaValue.NIL;
		case "rectangle":
			rectangle(args);
			return LuaValue.NIL;
		case "roundRect":
			roundRect(args);
			return LuaValue.NIL;
		case "ellipse":
			ellipse(args);
			return LuaValue.NIL;
		case "beginPath":
			path = new Path2D.Double();
			pathOpen = true;
			pathStartX = drawX;
			pathStartY = drawY;
			return LuaValue.NIL;
		case "closeFigure":
			if (path != null) {
				path.closePath();
			}
			return LuaValue.NIL;
		case "endPath":
			endPath(args.arg1().optjstring("strokeandfill"));
			return LuaValue.NIL;
		case "barSegment":
			return barSegment(args);
		case "hintline":
			hintline(args);
			return LuaValue.NIL;
		case "text":
			text(args.arg1().optjstring(""), args.arg(2).optdouble(0));
			return LuaValue.NIL;
		case "strokeText":
			text(args.arg1().optjstring(""), args.arg(2).optdouble(0));
			return LuaValue.NIL;
		case "intersectBeam":
			return intersectBeam(args);
		default:
			return LuaValue.NIL;
		}
	}

	private Varargs intersectBeam(final Varargs args) {
		if (!drawing || g2 == null || viewStaff == null) {
			return LuaValue.NIL;
		}
		final double dir = args.arg1().optdouble(1);
		final boolean grace = args.narg() >= 2 && args.arg(2).optboolean(false);
		final boolean lookingUp = dir >= 0;
		final MusicalElement current = currentView();
		if (current == null) {
			return LuaValue.NIL;
		}
		final Map<MusicalElementsGroup, List<PositionedMusicalElement>> groups = new java.util.IdentityHashMap<>();
		for (int i = 0; i < viewStaff.getElementsCount(); i++) {
			if (viewStaff.getElement(i) instanceof final PositionedMusicalElement positioned
					&& positioned.getBeamGroup() != null) {
				final VisibleElement model = positioned.getModelElement();
				if (model instanceof final SoundingElement sounding && sounding.isGrace() == grace) {
					groups.computeIfAbsent(positioned.getBeamGroup(), k -> new ArrayList<>()).add(positioned);
				}
			}
		}
		final double currentX = drawX;
		for (final List<PositionedMusicalElement> group : groups.values()) {
			if (group.size() < 2) {
				continue;
			}
			group.sort((a, b) -> Double.compare(a.getPosition(), b.getPosition()));
			final PositionedMusicalElement first = group.get(0);
			final PositionedMusicalElement last = group.get(group.size() - 1);
			final List<NoteHeadItem> heads = first.getNoteHeads();
			if (heads.isEmpty()) {
				continue;
			}
			final boolean stemsUp = heads.get(0).getStemDirection() != StemDirection.DOWN;
			if (stemsUp != lookingUp) {
				continue;
			}
			final double x1 = xToUnits(first.getPosition());
			final double x2 = xToUnits(last.getPosition());
			if (currentX < x1 - 1 || currentX > x2 + 1) {
				continue;
			}
			final VisibleElement firstModel = first.getModelElement();
			final VisibleElement lastModel = last.getModelElement();
			final double y1 = (firstModel == null ? 0 : staffPosition(firstModel) - staffPosition(currentObject))
					+ (stemsUp ? 4 : -4);
			final double y2 = (lastModel == null ? 0 : staffPosition(lastModel) - staffPosition(currentObject))
					+ (stemsUp ? 4 : -4);
			final double t = x2 == x1 ? 0 : Math.max(0, Math.min(1, (currentX - x1) / (x2 - x1)));
			drawX = Math.max(x1, Math.min(x2, currentX));
			drawY = y1 + (y2 - y1) * t;
			return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(stemsUp ? "Up" : "Down"),
					LuaValue.valueOf(x1), LuaValue.valueOf(y1), LuaValue.valueOf(x2), LuaValue.valueOf(y2) });
		}
		return LuaValue.NIL;
	}

	private void setFontClass(final String styleKey) {
		symbolFont = NwcSymbolMap.isSymbolFontClass(styleKey);
		if (viewContext != null) {
			currentFont = viewContext.getScoreFonts().getFont(styleKey, 1.0, zoom);
		} else if (symbolFont) {
			currentFont = ScoreFonts.getStaffSymbolFont("StaffCueSymbols".equals(styleKey), 1.0, zoom);
		} else {
			final Font font = new Font(styleKey, Font.PLAIN, (int) Math.max(2, 10 * zoom / 35.0));
			currentFont = font;
		}
		typeface = currentFont.getFamily();
		fontStyle = currentFont.getStyle();
		fontSizeY = currentFont.getSize2D() / yUnitPx();
		explicitFont = false;
	}

	private void setFont(final String family, final double size, final String style) {
		if (family != null && !family.isBlank()) {
			typeface = family;
		}
		fontStyle = parseStyle(style);
		fontSizeY = size;
		final float px = (float) Math.max(1, Math.abs(size) * yUnitPx());
		symbolFont = isNwcCompatible() && NwcSymbolMap.isNwcSymbolFontName(typeface);
		if (symbolFont) {
			currentFont = ScoreFonts.getStaffSymbolFont(false, 1.0, 1.0).deriveFont(px).deriveFont(fontStyle);
		} else {
			currentFont = new Font(typeface, fontStyle, 1).deriveFont(px);
		}
		explicitFont = true;
	}

	private void setFontSize(final double size) {
		fontSizeY = size;
		final float px = (float) Math.max(1, Math.abs(size) * yUnitPx());
		currentFont = currentFont.deriveFont(px);
	}

	private void setFontStyle(final String style) {
		fontStyle = parseStyle(style);
		currentFont = currentFont.deriveFont(fontStyle);
	}

	private void setTypeface(final String newTypeface) {
		typeface = newTypeface;
		final float px = currentFont.getSize2D();
		symbolFont = isNwcCompatible() && NwcSymbolMap.isNwcSymbolFontName(typeface);
		if (symbolFont) {
			currentFont = ScoreFonts.getStaffSymbolFont(false, 1.0, 1.0).deriveFont(px);
		} else {
			currentFont = new Font(typeface, fontStyle, 1).deriveFont(px);
		}
	}

	private boolean isNwcCompatible() {
		return instance != null && instance.isNwcCompatible();
	}

	private String symbolText(final String value) {
		if (!symbolFont || value == null || value.isEmpty() || !isNwcCompatible()) {
			return value;
		}
		return NwcSymbolMap.translate(value);
	}

	private static int parseStyle(final String style) {
		if (style == null) {
			return Font.PLAIN;
		}
		final String normalized = style.toLowerCase(Locale.ENGLISH);
		int result = Font.PLAIN;
		if (normalized.contains("b") || normalized.contains("bold")) {
			result |= Font.BOLD;
		}
		if (normalized.contains("i") || normalized.contains("italic")) {
			result |= Font.ITALIC;
		}
		return result;
	}

	private static String styleString(final int style) {
		final StringBuilder sb = new StringBuilder();
		if ((style & Font.BOLD) != 0) {
			sb.append('b');
		}
		if ((style & Font.ITALIC) != 0) {
			sb.append('i');
		}
		return sb.length() == 0 ? "r" : sb.toString();
	}

	private Varargs getMicrons(final double width, final double height) {
		final PageSetup pageSetup = viewContext == null ? null : viewContext.getPageSetup();
		final float staffSize = pageSetup == null || pageSetup.getStaffSize() <= 0 ? 26.25f
				: pageSetup.getStaffSize();
		final double spaceMicrons = staffSize / 4.0 * 352.7777778;
		final double xMicrons = noteheadWidthPx() / pps() * spaceMicrons * width;
		final double yMicrons = yUnitPx() / pps() * spaceMicrons * height;
		return pair(xMicrons, yMicrons);
	}

	private record TextMetrics(double width, double height, double ascent, double descent) {
	}

	/**
	 * Measures text using tight visual glyph bounds when drawing SMuFL symbols.
	 * Bravura's font-wide line metrics span the full notation em box and would
	 * otherwise shift top/middle/bottom aligned plugin text by several staff
	 * spaces; normal text fonts keep the regular font metrics.
	 */
	private TextMetrics measureText(final String displayText) {
		final FontMetrics fm = metrics(currentFont);
		final double width = fm.stringWidth(displayText);
		if (symbolFont) {
			final FontRenderContext frc = g2 != null ? g2.getFontRenderContext()
					: new FontRenderContext(null, true, true);
			final GlyphVector glyphs = currentFont.createGlyphVector(frc, displayText);
			final Rectangle2D bounds = glyphs.getVisualBounds();
			if (bounds != null && !bounds.isEmpty()) {
				final double ascent = Math.max(0.0, -bounds.getMinY());
				final double descent = Math.max(0.0, bounds.getMaxY());
				return new TextMetrics(width, ascent + descent, ascent, descent);
			}
			final double em = currentFont.getSize2D();
			return new TextMetrics(width, em * 0.75, em * 0.75, 0.0);
		}
		return new TextMetrics(width, fm.getHeight(), fm.getAscent(), fm.getDescent());
	}

	private Varargs calcTextSize(final String text) {
		final String displayText = symbolText(text);
		final TextMetrics tm = measureText(displayText);
		return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(tm.width() / noteheadWidthPx()),
				LuaValue.valueOf(tm.height() / yUnitPx()), LuaValue.valueOf(tm.descent() / yUnitPx()) });
	}

	private Varargs pageRect() {
		if (drawContext != null && drawContext.getPageRenderContext() != null) {
			final var ctx = drawContext.getPageRenderContext();
			return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(ctx.contentLeft()),
					LuaValue.valueOf(ctx.contentTop()), LuaValue.valueOf(ctx.contentRight()),
					LuaValue.valueOf(ctx.contentBottom()) });
		}
		return LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(0), LuaValue.valueOf(0),
				LuaValue.valueOf(1000), LuaValue.valueOf(1000) });
	}

	private Varargs pageSetup(final String field) {
		final PageSetup setup = viewContext == null ? null : viewContext.getPageSetup();
		if (setup == null) {
			return LuaValue.NIL;
		}
		return switch (field) {
		case "StartingBar" -> LuaValue.valueOf(setup.getStartingBar());
		case "TitlePage" -> LuaValue.valueOf(setup.isTitlePage());
		case "JustifyVertically" -> LuaValue.valueOf(setup.isJustifyVertically());
		case "PrintSystemSepMark" -> LuaValue.valueOf(setup.isPrintSystemSeparatorMark());
		case "ExtendLastSystem" -> LuaValue.valueOf(setup.isExtendLastSystem());
		case "DurationPadding" -> LuaValue.valueOf(setup.isDurationPadding());
		case "PageNumbers" -> LuaValue.valueOf(setup.getPageNumbers());
		case "StaffLabels" -> LuaValue.valueOf(setup.getStaffLabels().name());
		case "BarNumbers" -> LuaValue.valueOf(setup.getBarNumbers().name());
		case "AllowLayering" -> LuaValue.valueOf(setup.isAllowLayering());
		default -> LuaValue.NIL;
		};
	}

	private Varargs pageMargin(final String field) {
		final PageSetup setup = viewContext == null ? null : viewContext.getPageSetup();
		if (setup == null) {
			return LuaValue.NIL;
		}
		return switch (field) {
		case "Left" -> LuaValue.valueOf(setup.getMargins().getLeft());
		case "Top" -> LuaValue.valueOf(setup.getMargins().getTop());
		case "Right" -> LuaValue.valueOf(setup.getMargins().getRight());
		case "Bottom" -> LuaValue.valueOf(setup.getMargins().getBottom());
		case "Mirror" -> LuaValue.valueOf(setup.getMargins().isMirror());
		default -> LuaValue.NIL;
		};
	}

	private Varargs songInfo(final String field) {
		final SongInfo info = viewContext == null ? null : viewContext.getSongInfo();
		if (info == null) {
			return LuaValue.valueOf("");
		}
		final String value = switch (field) {
		case "Title" -> info.getTitle();
		case "Author" -> info.getAuthor();
		case "Lyricist" -> info.getLyricist();
		case "Copyright1" -> info.getCopyright1();
		case "Copyright2" -> info.getCopyright2();
		case "Comments" -> info.getComments();
		default -> null;
		};
		return value == null ? LuaValue.valueOf("") : LuaValue.valueOf(value);
	}

	private Varargs staffProp(final String field) {
		if (modelStaff == null) {
			return LuaValue.NIL;
		}
		final StaffProperties props = modelStaff.getProperties();
		return switch (field) {
		case "Name" -> modelStaff.getName() == null ? LuaValue.NIL : LuaValue.valueOf(modelStaff.getName());
		case "Label" -> modelStaff.getLabel() == null ? LuaValue.NIL : LuaValue.valueOf(modelStaff.getLabel());
		case "LabelAbbr" -> modelStaff.getLabelAbbr() == null ? LuaValue.NIL
				: LuaValue.valueOf(modelStaff.getLabelAbbr());
		case "Group" -> modelStaff.getGroup() == null ? LuaValue.NIL : LuaValue.valueOf(modelStaff.getGroup());
		case "BoundaryTop" -> LuaValue.valueOf(props.getBoundaryTop());
		case "BoundaryBottom" -> LuaValue.valueOf(props.getBoundaryBottom());
		case "Lines" -> LuaValue.valueOf(props.getLines());
		case "Color" -> props.getColor() == null ? LuaValue.NIL : LuaValue.valueOf(props.getColor());
		case "Muted" -> LuaValue.valueOf(props.isMuted());
		case "Volume" -> LuaValue.valueOf(props.getVolume());
		case "StereoPan" -> LuaValue.valueOf(props.getStereoPan());
		case "Device" -> LuaValue.valueOf(props.getDevice());
		case "Channel" -> LuaValue.valueOf(props.getChannel());
		default -> LuaValue.NIL;
		};
	}

	private Stroke penStroke() {
		final float thickness = (float) Math.max(0.5, penMicrons * pixelsPerMicron());
		if ("dot".equalsIgnoreCase(penStyle)) {
			return new BasicStroke(thickness, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
					new float[] { thickness, thickness * 2f }, 0f);
		}
		if ("dash".equalsIgnoreCase(penStyle)) {
			return new BasicStroke(thickness, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f,
					new float[] { thickness * 3f, thickness * 2f }, 0f);
		}
		return new BasicStroke(thickness, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f);
	}

	private void line(final Varargs args) {
		if (!drawing || g2 == null) {
			return;
		}
		final int n = args.narg();
		if (n >= 4) {
			final double[] a = toPx(args.arg(1).optdouble(0), args.arg(2).optdouble(0));
			final double[] b = toPx(args.arg(3).optdouble(0), args.arg(4).optdouble(0));
			drawLine(a[0], a[1], b[0], b[1]);
			drawX = args.arg(3).optdouble(0);
			drawY = args.arg(4).optdouble(0);
		} else if (n >= 2) {
			final double[] b = toPx(args.arg(1).optdouble(0), args.arg(2).optdouble(0));
			final double[] a = toPx(drawX, drawY);
			drawLine(a[0], a[1], b[0], b[1]);
			drawX = args.arg(1).optdouble(0);
			drawY = args.arg(2).optdouble(0);
		}
	}

	private void drawLine(final double x1, final double y1, final double x2, final double y2) {
		if (path != null) {
			if (path.getCurrentPoint() == null) {
				path.moveTo(x1, y1);
			}
			path.lineTo(x2, y2);
			return;
		}
		applyPen();
		if ("wavy".equalsIgnoreCase(penStyle) && g2 != null) {
			final double dx = x2 - x1;
			final double dy = y2 - y1;
			final double length = Math.hypot(dx, dy);
			if (length > 0.01) {
				final double thickness = Math.max(1.0, penMicrons * pixelsPerMicron());
				final double wavelength = Math.max(2.0, thickness * 6.0);
				final double amplitude = Math.max(0.75, thickness * 0.9);
				final double nx = -dy / length;
				final double ny = dx / length;
				final int steps = Math.max(2, (int) Math.ceil(length / (wavelength / 8.0)));
				final Path2D.Double wave = new Path2D.Double();
				for (int i = 0; i <= steps; i++) {
					final double t = i / (double) steps;
					final double offset = amplitude * Math.sin(2.0 * Math.PI * (t * length / wavelength));
					final double wx = x1 + dx * t + nx * offset;
					final double wy = y1 + dy * t + ny * offset;
					if (i == 0) {
						wave.moveTo(wx, wy);
					} else {
						wave.lineTo(wx, wy);
					}
				}
				g2.draw(wave);
				return;
			}
		}
		g2.drawLine((int) Math.round(x1), (int) Math.round(y1), (int) Math.round(x2), (int) Math.round(y2));
	}

	private void applyPen() {
		if (g2 == null) {
			return;
		}
		g2.setStroke(penStroke());
		if (whiteout) {
			g2.setColor(tokenBackground());
		} else if (viewElement != null) {
			g2.setColor(viewElement.getColor());
		} else {
			g2.setColor(Color.BLACK);
		}
	}

	private Color tokenBackground() {
		if (viewStaff != null && viewStaff.isFocused()) {
			return ThemeColor.EDITOR_ACTIVE_BACKGROUND.getColor();
		}
		return printMode ? Color.WHITE : ThemeColor.EDITOR_INACTIVE_BACKGROUND.getColor();
	}

	private void lineBy(final Varargs args) {
		for (int i = 1; i + 1 <= args.narg(); i += 2) {
			final double nx = drawX + args.arg(i).optdouble(0);
			final double ny = drawY + args.arg(i + 1).optdouble(0);
			if (drawing && g2 != null) {
				final double[] a = toPx(drawX, drawY);
				final double[] b = toPx(nx, ny);
				drawLine(a[0], a[1], b[0], b[1]);
			}
			drawX = nx;
			drawY = ny;
		}
	}

	private void bezier(final Varargs args) {
		if (!drawing || g2 == null) {
			return;
		}
		final int n = args.narg();
		final double[] start = toPx(drawX, drawY);
		if (n >= 6) {
			final double[] c1 = toPx(args.arg(1).optdouble(0), args.arg(2).optdouble(0));
			final double[] c2 = toPx(args.arg(3).optdouble(0), args.arg(4).optdouble(0));
			final double[] end = toPx(args.arg(5).optdouble(0), args.arg(6).optdouble(0));
			if (path != null) {
				if (path.getCurrentPoint() == null) {
					path.moveTo(start[0], start[1]);
				}
				path.curveTo(c1[0], c1[1], c2[0], c2[1], end[0], end[1]);
			} else {
				final Path2D.Double p = new Path2D.Double();
				p.moveTo(start[0], start[1]);
				p.curveTo(c1[0], c1[1], c2[0], c2[1], end[0], end[1]);
				applyPen();
				g2.draw(p);
			}
			drawX = args.arg(5).optdouble(drawX);
			drawY = args.arg(6).optdouble(drawY);
		} else if (n >= 4) {
			final double[] c = toPx(args.arg(1).optdouble(0), args.arg(2).optdouble(0));
			final double[] end = toPx(args.arg(3).optdouble(0), args.arg(4).optdouble(0));
			if (path != null) {
				if (path.getCurrentPoint() == null) {
					path.moveTo(start[0], start[1]);
				}
				path.quadTo(c[0], c[1], end[0], end[1]);
			} else {
				final Path2D.Double p = new Path2D.Double();
				p.moveTo(start[0], start[1]);
				p.quadTo(c[0], c[1], end[0], end[1]);
				applyPen();
				g2.draw(p);
			}
			drawX = args.arg(3).optdouble(drawX);
			drawY = args.arg(4).optdouble(drawY);
		}
	}

	private void curve(final Varargs args) {
		if (!drawing || g2 == null || args.narg() < 3) {
			return;
		}
		final int first;
		double direction = -1; // Upward
		if (args.arg1().isstring()) {
			direction = "Downward".equalsIgnoreCase(args.arg1().tojstring()) ? 1 : -1;
			first = 2;
		} else {
			first = 1;
		}
		final List<double[]> points = new ArrayList<>();
		points.add(toPx(drawX, drawY));
		double lastX = drawX;
		double lastY = drawY;
		for (int i = first; i <= args.narg(); i += 2) {
			final double x = args.arg(i).optdouble(0);
			final double y = i + 1 <= args.narg() ? args.arg(i + 1).optdouble(drawY) : drawY;
			points.add(toPx(x, y));
			lastX = x;
			lastY = y;
		}
		if (points.size() < 2) {
			return;
		}
		final Path2D.Double p = new Path2D.Double();
		p.moveTo(points.get(0)[0], points.get(0)[1]);
		if (points.size() == 2) {
			p.lineTo(points.get(1)[0], points.get(1)[1]);
		} else {
			for (int i = 1; i < points.size(); i++) {
				final double[] prev = points.get(i - 1);
				final double[] curr = points.get(i);
				final double[] next = i + 1 < points.size() ? points.get(i + 1) : curr;
				final double cx1 = prev[0] + (curr[0] - prev[0]) * 0.5;
				final double cy1 = prev[1] + (curr[1] - prev[1]) * 0.25 + direction * 4;
				final double cx2 = curr[0] - (next[0] - prev[0]) * 0.25;
				final double cy2 = curr[1] + (curr[1] - prev[1]) * 0.25 + direction * 4;
				p.curveTo(cx1, cy1, cx2, cy2, curr[0], curr[1]);
			}
		}
		if (path != null) {
			path.append(p, false);
		} else {
			applyPen();
			g2.draw(p);
		}
		drawX = lastX;
		drawY = lastY;
	}

	private void rectangle(final Varargs args) {
		if (!drawing || g2 == null) {
			return;
		}
		final double w = args.arg1().optdouble(0);
		final double h = args.narg() >= 2 ? args.arg(2).optdouble(0)
				: w * (noteheadWidthPx() / yUnitPx());
		final double[] p = toPx(drawX, drawY);
		final double[] q = toPx(drawX + w, drawY + h);
		final double x = Math.min(p[0], q[0]);
		final double y = Math.min(p[1], q[1]);
		final double ww = Math.abs(q[0] - p[0]);
		final double hh = Math.abs(q[1] - p[1]);
		if (path != null) {
			path.append(new Rectangle2D.Double(x, y, ww, hh), false);
		} else {
			applyPen();
			g2.draw(new Rectangle2D.Double(x, y, ww, hh));
		}
	}

	private void roundRect(final Varargs args) {
		if (!drawing || g2 == null) {
			return;
		}
		final double xo = args.arg1().optdouble(0.2);
		final double yo = args.narg() >= 2 ? args.arg(2).optdouble(0.2) : xo;
		final double[] p = toPx(drawX, drawY);
		final double[] q = toPx(drawX + xo, drawY + yo);
		final double x = Math.min(p[0], q[0]);
		final double y = Math.min(p[1], q[1]);
		final double w = Math.abs(q[0] - p[0]);
		final double h = Math.abs(q[1] - p[1]);
		final double roundW = args.narg() >= 3 ? args.arg(3).optdouble(0) : 0;
		final double roundH = args.narg() >= 4 ? args.arg(4).optdouble(0) : roundW;
		final double arcW = roundW > 0 ? roundW * noteheadWidthPx() : Math.min(w, h) / 2.0;
		final double arcH = roundH > 0 ? roundH * yUnitPx() : arcW;
		if (path != null) {
			if (path.getCurrentPoint() == null) {
				path.moveTo(x, y);
			}
			path.append(new RoundRectangle2D.Double(x, y, w, h, arcW, arcH), false);
		} else {
			applyPen();
			g2.draw(new RoundRectangle2D.Double(x, y, w, h, arcW, arcH));
		}
	}

	private void ellipse(final Varargs args) {
		if (!drawing || g2 == null) {
			return;
		}
		final double rx = args.arg1().optdouble(0.2);
		final double ry = args.narg() >= 2 ? args.arg(2).optdouble(rx)
				: rx * (noteheadWidthPx() / yUnitPx());
		final double[] c = toPx(drawX, drawY);
		final double w = rx * 2 * noteheadWidthPx();
		final double h = ry * 2 * yUnitPx();
		if (path != null) {
			path.append(new Ellipse2D.Double(c[0] - w / 2, c[1] - h / 2, w, h), false);
		} else {
			applyPen();
			g2.draw(new Ellipse2D.Double(c[0] - w / 2, c[1] - h / 2, w, h));
		}
	}

	private void endPath(final String mode) {
		if (!drawing || g2 == null || path == null) {
			pathOpen = false;
			path = null;
			return;
		}
		applyPen();
		final String m = mode == null ? "strokeandfill" : mode;
		if ("fill".equalsIgnoreCase(m)) {
			g2.fill(path);
		} else if ("stroke".equalsIgnoreCase(m)) {
			g2.draw(path);
		} else {
			g2.fill(path);
			g2.draw(path);
		}
		path = null;
		pathOpen = false;
	}

	private Varargs barSegment(final Varargs args) {
		final String barType = args.arg1().optjstring("Single");
		final double y1 = args.arg(2).optdouble(0);
		final double y2 = args.arg(3).optdouble(0);
		final boolean doubleLine = barType.contains("Double") || barType.contains("Repeat");
		final double widthUnits = doubleLine ? (barType.contains("Repeat") ? 0.8 : 0.45) : 0.1;
		if (drawing && g2 != null) {
			final double[] a = toPx(drawX, y1);
			final double[] b = toPx(drawX, y2);
			applyPen();
			g2.setStroke(new BasicStroke((float) Math.max(1, 0.1 * noteheadWidthPx())));
			g2.drawLine((int) Math.round(a[0]), (int) Math.round(a[1]), (int) Math.round(b[0]),
					(int) Math.round(b[1]));
			if (doubleLine) {
				final double dxPx = 0.3 * noteheadWidthPx();
				g2.drawLine((int) Math.round(a[0] + dxPx), (int) Math.round(a[1]),
						(int) Math.round(b[0] + dxPx), (int) Math.round(b[1]));
			}
		}
		return LuaValue.valueOf(widthUnits);
	}

	private void hintline(final Varargs args) {
		if (!drawing || g2 == null || !"edit".equals(target)) {
			return;
		}
		final int n = args.narg();
		if (n >= 4) {
			final double[] a = toPx(args.arg(1).optdouble(0), args.arg(2).optdouble(0));
			final double[] b = toPx(args.arg(3).optdouble(0), args.arg(4).optdouble(0));
			g2.drawLine((int) Math.round(a[0]), (int) Math.round(a[1]), (int) Math.round(b[0]),
					(int) Math.round(b[1]));
		} else if (n >= 2) {
			final double[] b = toPx(args.arg(1).optdouble(0), args.arg(2).optdouble(0));
			final double[] a = toPx(drawX, drawY);
			g2.drawLine((int) Math.round(a[0]), (int) Math.round(a[1]), (int) Math.round(b[0]),
					(int) Math.round(b[1]));
		}
	}

	private void text(final String value, final double rotationDegrees) {
		if (!drawing || g2 == null || value == null || value.isEmpty()) {
			return;
		}
		final String displayText = symbolText(value);
		applyPen();
		g2.setFont(currentFont);
		final TextMetrics tm = measureText(displayText);
		final double[] p = toPx(drawX, drawY);
		final double textWidth = tm.width();
		double x = p[0];
		if ("center".equalsIgnoreCase(textH)) {
			x -= textWidth / 2.0;
		} else if ("right".equalsIgnoreCase(textH)) {
			x -= textWidth;
		}
		double y = p[1];
		if ("top".equalsIgnoreCase(textV)) {
			y += tm.ascent();
		} else if ("middle".equalsIgnoreCase(textV)) {
			y += (tm.ascent() - tm.descent()) / 2.0;
		} else if ("bottom".equalsIgnoreCase(textV)) {
			y -= tm.descent();
		}
		if (opaque) {
			g2.setColor(tokenBackground());
			g2.fillRect((int) Math.floor(x), (int) Math.round(y - tm.ascent()), (int) Math.ceil(textWidth) + 2,
					(int) Math.ceil(tm.descent() + tm.ascent()));
			applyPen();
		}
		final Graphics2D tg = (Graphics2D) g2.create();
		try {
			if (rotationDegrees != 0) {
				tg.rotate(Math.toRadians(rotationDegrees), p[0], p[1]);
			}
			tg.drawString(displayText, (float) x, (float) y);
		} finally {
			tg.dispose();
		}
	}

	// -- playback ---------------------------------------------------------

	private Varargs playCall(final String method, final Varargs args) {
		if (playback == null) {
			return LuaValue.NIL;
		}
		switch (method) {
		case "note": {
			final long offset = Math.round(args.arg(1).optdouble(0));
			final long duration = Math.max(1, Math.round(args.arg(2).optdouble(0)));
			final int midiNote = args.arg(3).optint(60);
			final int velocity = args.narg() >= 4 ? args.arg(4).optint(playback.defaultVelocity())
					: playback.defaultVelocity();
			playback.sink().note(playback.startTick() + offset, duration, midiNote, velocity);
			return LuaValue.TRUE;
		}
		case "midi": {
			final long offset = Math.round(args.arg(1).optdouble(0));
			final int command = midiCommand(args.arg(2));
			final int data1 = args.arg(3).optint(0);
			final int data2 = args.arg(4).optint(0);
			playback.sink().midi(playback.startTick() + offset, command, data1, data2);
			return LuaValue.TRUE;
		}
		case "getNoteNumber": {
			final String posText = args.arg1().optjstring("0");
			final int code = midiPitch(posText);
			return LuaValue.valueOf(code);
		}
		case "getNoteVelocity":
			return LuaValue.valueOf(playback.defaultVelocity());
		case "getBarLength":
			return LuaValue.valueOf(playback.barLength());
		case "getChannel":
			return LuaValue.valueOf(0);
		case "getPort":
			return LuaValue.valueOf(0);
		case "getClef":
			return LuaValue.valueOf(playback.clef().getType().name());
		case "getTimeSig":
			return pair(4, 4);
		case "getTransposition":
			return LuaValue.valueOf(0);
		case "getPerfStyle":
			return LuaValue.NIL;
		case "calcDurLength": {
			final String dur = args.arg1().optjstring("Quarter");
			return LuaValue.valueOf(calcDuration(dur));
		}
		default:
			return LuaValue.NIL;
		}
	}

	private static int midiCommand(final LuaValue value) {
		if (value.isnumber()) {
			return value.toint();
		}
		return switch (value.optjstring("controller")) {
		case "noteOff" -> ShortMessage.NOTE_OFF;
		case "noteOn" -> ShortMessage.NOTE_ON;
		case "keyAftertouch" -> ShortMessage.POLY_PRESSURE;
		case "controller" -> ShortMessage.CONTROL_CHANGE;
		case "patch" -> ShortMessage.PROGRAM_CHANGE;
		case "channelAftertouch" -> ShortMessage.CHANNEL_PRESSURE;
		case "pitchBend" -> ShortMessage.PITCH_BEND;
		default -> ShortMessage.CONTROL_CHANGE;
		};
	}

	private int midiPitch(final String posText) {
		String text = posText == null ? "0" : posText.trim();
		Accidental acc = null;
		if (!text.isEmpty() && !Character.isDigit(text.charAt(0)) && text.charAt(0) != '-') {
			acc = switch (text.charAt(0)) {
			case '#' -> Accidental.SHARP;
			case 'b' -> Accidental.FLAT;
			case 'n' -> Accidental.NATURAL;
			case 'x' -> Accidental.DOUBLE_SHARP;
			case 'v' -> Accidental.DOUBLE_FLAT;
			default -> null;
			};
			text = text.substring(1);
		}
		float pos;
		try {
			pos = Float.parseFloat(text);
		} catch (final NumberFormatException e) {
			pos = 0;
		}
		final KeySignature key = playback.keySignature() == null ? new KeySignature() : playback.keySignature();
		final int alteration = acc != null ? acc.getAlteration() : key.get(playback.clef().getNoteName(pos)).getAlteration();
		return playback.clef().calculateMidiNote(pos, alteration);
	}

	private long calcDuration(final String dur) {
		final NoteDuration nd = switch (dur) {
		case "Whole" -> NoteDuration.WHOLE;
		case "Half" -> NoteDuration.HALF;
		case "Quarter", "4th" -> NoteDuration.QUARTER;
		case "Eighth", "8th" -> NoteDuration.EIGHTH;
		case "Sixteenth", "16th" -> NoteDuration.SIXTEENTH;
		case "Thirtysecond", "32nd" -> NoteDuration.THIRTY_SECOND;
		case "Sixtyfourth", "64th" -> NoteDuration.SIXTY_FOURTH;
		default -> NoteDuration.QUARTER;
		};
		return nd.tick;
	}

	private static String decodeScalar(final String raw) {
		try {
			final NwctxtValue value = NwctxtValue.parse(raw);
			final String scalar = value.getScalarText();
			return scalar == null ? raw : scalar;
		} catch (final RuntimeException e) {
			return raw;
		}
	}

}
