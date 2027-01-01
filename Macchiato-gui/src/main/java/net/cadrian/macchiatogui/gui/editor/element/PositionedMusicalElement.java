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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.VisibilityResolver;
import net.cadrian.macchiatogui.gui.editor.constraint.PositionedMusicalElementConstraintsSolver;
import net.cadrian.macchiatogui.gui.editor.constraint.PositionedMusicalElementConstraintsSolver.Config;
import net.cadrian.macchiatogui.gui.editor.constraint.PositionedMusicalElementConstraintsSolver.SideSinks;
import net.cadrian.macchiatogui.gui.editor.constraint.PositionedMusicalElementConstraintsSolver.Sinks;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class PositionedMusicalElement extends AbstractTimedMusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(PositionedMusicalElement.class);

	private static final int DEFAULT_STEM_LENGTH = 7;

	private static final boolean DEBUG_POSITION;
	static {
		DEBUG_POSITION = false;
	}

	private final List<PositionedMusicalItem> items = new ArrayList<>();
	private final List<PositionedMusicalItem> itemsUp = new ArrayList<>();
	private final AtomicReference<NoteDuration> durationUp = new AtomicReference<>();
	private final List<PositionedMusicalItem> itemsDown = new ArrayList<>();
	private final AtomicReference<NoteDuration> durationDown = new AtomicReference<>();
	private final AtomicReference<PositionedMusicalItem> itemRest = new AtomicReference<>();
	private final AtomicReference<NoteDuration> durationRest = new AtomicReference<>();
	private final MusicFont musicFont;
	private VisibleElement modelElement;
	private final Float stemLength;
	private final float extraNoteSpace;
	private final float extraAccidentalSpace;
	private final boolean noLegerLines;
	private MusicalElementsGroup beamGroup;
	private MusicalElementsGroup tupletGroup;
	private final List<SlurTieArc> outgoingSlurTies = new ArrayList<>();
	private final List<SlurTieArc> incomingSlurTies = new ArrayList<>();
	private double solverStemUpX;
	private double solverStemDownX;
	private double solverExtraNoteSpace;
	private final AtomicBoolean mustRefreshLayout = new AtomicBoolean();
	private double layoutZoom = Double.NaN;
	private List<Articulation> articulations = List.of();
	private boolean grace;
	private List<LyricSyllable> lyrics = List.of();
	private Marker articulationMarker;
	private Marker slurMarker;
	private Marker tripletMarker;

	public record LayoutSpec(Float stemLength, float extraNoteSpace, float extraAccidentalSpace,
			boolean noLegerLines) {

		public static final LayoutSpec DEFAULT = new LayoutSpec(null, 0f, 0f, false);

		public static LayoutSpec of(final SoundingElement element) {
			return new LayoutSpec(element.getStemLength(), element.getExtraNoteSpace(),
					element.getExtraAccidentalSpace(), element.isNoLegerLines());
		}
	}

	public PositionedMusicalElement(final long startTime, final MusicFont musicFont, final ElementStyle style,
			final LayoutSpec layout) {
		super(startTime, style);
		this.musicFont = musicFont;
		stemLength = layout.stemLength();
		extraNoteSpace = layout.extraNoteSpace();
		extraAccidentalSpace = layout.extraAccidentalSpace();
		noLegerLines = layout.noLegerLines();
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitPositionedMusicalElement(this);
	}

	@Override
	public VisibleElement getModelElement() {
		return modelElement;
	}

	public void setModelElement(final VisibleElement modelElement) {
		this.modelElement = modelElement;
	}

	@Override
	public boolean isTimeless() {
		return false;
	}

	public MusicalElementsGroup createBeamGroup() {
		beamGroup = new MusicalElementsGroup("beam");
		beamGroup.addNote(this);
		return beamGroup;
	}

	/**
	 * Update the notehead stem direction and re-derive the shared stem side in
	 * place, matching the builder's stem resolution without rebuilding the view.
	 */
	public void updateStemDirection(final StemDirection direction) {
		final List<NoteHeadItem> heads = getNoteHeads();
		if (heads.isEmpty()) {
			return;
		}
		final int primaryCount = modelElement instanceof final Chord chord
				? Math.min(chord.getPositionCount(), heads.size())
				: heads.size();
		final NoteHeadItem.StemPosition primarySide;
		if (direction == StemDirection.UP) {
			primarySide = NoteHeadItem.StemPosition.RIGHT;
		} else if (direction == StemDirection.DOWN) {
			primarySide = NoteHeadItem.StemPosition.LEFT;
		} else {
			boolean primaryUp = primaryCount == heads.size();
			if (primaryUp) {
				float furthest = 0;
				for (int i = 0; i < primaryCount; i++) {
					final float position = (float) heads.get(i).getPositionY();
					if (Math.abs(position) > Math.abs(furthest)) {
						furthest = position;
					}
				}
				primaryUp = furthest < 0;
			} else {
				float primaryTop = -Float.MAX_VALUE;
				for (int i = 0; i < primaryCount; i++) {
					primaryTop = Math.max(primaryTop, (float) heads.get(i).getPositionY());
				}
				float secondaryTop = -Float.MAX_VALUE;
				for (int i = primaryCount; i < heads.size(); i++) {
					secondaryTop = Math.max(secondaryTop, (float) heads.get(i).getPositionY());
				}
				primaryUp = primaryTop >= secondaryTop;
			}
			primarySide = primaryUp ? NoteHeadItem.StemPosition.RIGHT : NoteHeadItem.StemPosition.LEFT;
		}
		for (int i = 0; i < primaryCount; i++) {
			final NoteHeadItem head = heads.get(i);
			head.setStemDirection(direction);
			head.setStemPosition(primarySide);
		}
		if (primaryCount < heads.size()) {
			final NoteHeadItem.StemPosition secondarySide = primarySide == NoteHeadItem.StemPosition.RIGHT
					? NoteHeadItem.StemPosition.LEFT
					: NoteHeadItem.StemPosition.RIGHT;
			final StemDirection secondaryDirection = switch (direction) {
			case UP -> StemDirection.DOWN;
			case DOWN -> StemDirection.UP;
			case AUTO -> StemDirection.AUTO;
			};
			for (int i = primaryCount; i < heads.size(); i++) {
				final NoteHeadItem head = heads.get(i);
				head.setStemDirection(secondaryDirection);
				head.setStemPosition(secondarySide);
			}
		}
		refresh();
	}

	public void addToBeamGroup(final MusicalElementsGroup beamGroup) {
		this.beamGroup = beamGroup;
		beamGroup.addNote(this);
	}

	public MusicalElementsGroup createTupletGroup() {
		tupletGroup = new MusicalElementsGroup("tuplet");
		tupletGroup.addNote(this);
		return tupletGroup;
	}

	public void addToTupletGroup(final MusicalElementsGroup tupletGroup) {
		this.tupletGroup = tupletGroup;
		tupletGroup.addNote(this);
	}

	public void addToTupletGroup(final MusicalElementsGroup tupletGroup, final int tupletDivisor) {
		addToTupletGroup(tupletGroup);
		tupletGroup.setGlyphs(EditorUtils.getGlyphsNumber(tupletDivisor, "tuplet", musicFont));
	}

	public MusicalElementsGroup getBeamGroup() {
		return beamGroup;
	}

	public MusicalElementsGroup getTupletGroup() {
		return tupletGroup;
	}

	public void clearSlurTies() {
		outgoingSlurTies.clear();
		incomingSlurTies.clear();
	}

	public void addOutgoingSlurTie(final SlurTieArc arc) {
		outgoingSlurTies.add(arc);
	}

	public void addIncomingSlurTie(final SlurTieArc arc) {
		incomingSlurTies.add(arc);
	}

	public List<SlurTieArc> getIncomingSlurTies() {
		return incomingSlurTies;
	}

	public List<SlurTieArc> getOutgoingSlurTies() {
		return outgoingSlurTies;
	}

	public void setLyrics(final List<LyricSyllable> lyrics) {
		this.lyrics = lyrics == null ? List.of() : List.copyOf(lyrics);
	}

	public List<LyricSyllable> getLyrics() {
		return lyrics;
	}

	public void setArticulations(final Collection<Articulation> articulations) {
		this.articulations = ArticulationItem.drawable(articulations);
	}

	public Marker getArticulationMarker() {
		return articulationMarker;
	}

	public void setArticulationMarker(final Marker marker) {
		articulationMarker = marker;
	}

	public Marker getSlurMarker() {
		return slurMarker;
	}

	public void setSlurMarker(final Marker marker) {
		slurMarker = marker;
	}

	public Marker getTripletMarker() {
		return tripletMarker;
	}

	public void setTripletMarker(final Marker marker) {
		tripletMarker = marker;
	}

	public boolean isGrace() {
		return grace;
	}

	public void setGrace(final boolean grace) {
		this.grace = grace;
	}

	@Override
	public void setStaff(final StaffEditor staff) {
		super.setStaff(staff);
		for (final PositionedMusicalItem item : items) {
			setItemViewContext(item);
		}
	}

	private void setItemViewContext(final PositionedMusicalItem item) {
		if (item instanceof final AbstractPositionedMusicalItem positionedItem) {
			positionedItem.setViewContext(getStaff() == null ? null : getStaff().getViewContext());
		}
	}

	public void addItem(final PositionedMusicalItem item) {
		items.add(item);
		setItemViewContext(item);
		recomputeStem();
		refresh();
	}

	public void insertItem(final int index, final PositionedMusicalItem item) {
		items.add(index, item);
		setItemViewContext(item);
		recomputeStem();
		refresh();
	}

	public void removeItem(final PositionedMusicalItem item) {
		items.remove(item);
		recomputeStem();
		refresh();
	}

	/**
	 * Re-derive the chord's stem side from its noteheads, and apply it uniformly to
	 * every notehead. Called whenever a notehead is added/removed so the stem stays
	 * glued to the noteheads (a low/high added note can flip an AUTO stem).
	 */
	private void recomputeStem() {
		final List<NoteHeadItem> heads = getNoteHeads();
		if (heads.isEmpty()) {
			return;
		}
		boolean hasLeft = false;
		boolean hasRight = false;
		for (final NoteHeadItem head : heads) {
			if (head.getStemPosition() == NoteHeadItem.StemPosition.LEFT) {
				hasLeft = true;
			} else if (head.getStemPosition() == NoteHeadItem.StemPosition.RIGHT) {
				hasRight = true;
			}
		}
		if (hasLeft && hasRight) {
			return;
		}
		final NoteHeadItem first = heads.get(0);
		final StringBuilder debug = new StringBuilder("recomputeStem heads=[");
		for (final NoteHeadItem head : heads) {
			debug.append(head.getPositionY()).append(":").append(head.getStemDirection()).append("/")
					.append(head.getStemPosition()).append(" ");
		}
		debug.append("]");
		final NoteHeadItem.StemPosition position;
		if (!first.hasStem()) {
			position = null; // whole note: no stem
		} else {
			final StemDirection direction = first.getStemDirection();
			if (direction == StemDirection.UP) {
				position = NoteHeadItem.StemPosition.RIGHT;
			} else if (direction == StemDirection.DOWN) {
				position = NoteHeadItem.StemPosition.LEFT;
			} else {
				float furthest = 0;
				for (final NoteHeadItem head : heads) {
					final float p = (float) head.getPositionY();
					if (Math.abs(p) > Math.abs(furthest)) {
						furthest = p;
					}
				}
				position = furthest < 0 ? NoteHeadItem.StemPosition.RIGHT : NoteHeadItem.StemPosition.LEFT;
			}
		}
		LOGGER.info("{} furthest-based resolved={}", debug, position);
		for (final NoteHeadItem head : heads) {
			head.setStemPosition(position);
		}
	}

	/**
	 * The noteheads of this element, in their source order (not the solver's
	 * up/down split). Empty for a rest.
	 */
	public List<NoteHeadItem> getNoteHeads() {
		final List<NoteHeadItem> result = new ArrayList<>();
		for (final PositionedMusicalItem item : items) {
			if (item instanceof final NoteHeadItem noteHead) {
				result.add(noteHead);
			}
		}
		return result;
	}

	/**
	 * Whether this element is a rest (its item is a rest glyph, not a notehead).
	 */
	public boolean isRest() {
		for (final PositionedMusicalItem item : items) {
			if (item instanceof RestItem) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Whether a notehead already sits at the given staff position.
	 */
	public boolean hasNoteHeadAt(final float position) {
		for (final PositionedMusicalItem item : items) {
			if (item instanceof final NoteHeadItem noteHead && noteHead.getPositionY() == position) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The notehead at the given staff position, or {@code null} when absent.
	 */
	public NoteHeadItem getNoteHeadAt(final float position) {
		for (final PositionedMusicalItem item : items) {
			if (item instanceof final NoteHeadItem noteHead && noteHead.getPositionY() == position) {
				return noteHead;
			}
		}
		return null;
	}

	@Override
	public double[] getVerticalDrawExtent(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode) || items.isEmpty()) {
			return new double[] { 0, 0 };
		}
		double minPos = 0;
		double maxPos = 0;
		for (final PositionedMusicalItem item : items) {
			final double pos = item.getPositionY();
			minPos = Math.min(minPos, pos);
			maxPos = Math.max(maxPos, pos);
		}
		// Extra margin covers ledger lines, stems/flags, articulations, tuplets,
		// and slur/tie arcs that extend beyond the notehead positions.
		final double margin = 16;
		final double top = -EditorUtils.getPosition(maxPos + margin, musicFont, zoom);
		final double bottom = -EditorUtils.getPosition(minPos - margin, musicFont, zoom);
		return new double[] { Math.min(top, bottom), Math.max(top, bottom) };
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode)) {
			return 0;
		}

		refreshLayout(zoom);

		return getNotationWidth(viewerMode, zoom);
	}

	public boolean hasLyrics() {
		return !lyrics.isEmpty();
	}

	/**
	 * How far the drawn content (accidentals or a left-shifted down-stem second)
	 * extends left of this element's position anchor.
	 */
	public double getLeftOverhang(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode)) {
			return 0;
		}
		refreshLayout(zoom);
		double leftmost = 0;
		for (final PositionedMusicalItem item : items) {
			double left = solverExtraNoteSpace + item.getPositionX();
			if (item instanceof final NoteHeadItem noteHead && noteHead.hasAccidental()) {
				left = Math.min(left, solverExtraNoteSpace + noteHead.getAccidentalOffset());
			}
			leftmost = Math.min(leftmost, left);
		}
		return -leftmost;
	}

	public double getLyricLeftExtent(final boolean viewerMode, final double zoom) {
		if (lyrics.isEmpty() || getStaff() == null) {
			return 0;
		}
		final java.awt.FontMetrics metrics = lyricMetrics(zoom);
		double maxTextWidth = 0;
		for (final LyricSyllable syllable : lyrics) {
			if (!syllable.skip()) {
				maxTextWidth = Math.max(maxTextWidth, metrics.stringWidth(syllable.text()));
			}
		}
		if (maxTextWidth == 0) {
			return 0;
		}
		return getNotationWidth(viewerMode, zoom) / 2.0 - maxTextWidth / 2.0;
	}

	public double getLyricRightExtent(final boolean viewerMode, final double zoom) {
		if (lyrics.isEmpty() || getStaff() == null) {
			return 0;
		}
		final java.awt.FontMetrics metrics = lyricMetrics(zoom);
		final double center = getNotationWidth(viewerMode, zoom) / 2.0;
		final double hyphenWidth = metrics.stringWidth("-");
		final double hyphenPad = zoom * 0.1;
		final double wordSpace = Math.max(metrics.stringWidth(" "), zoom * 0.15);
		double result = 0;
		for (final LyricSyllable syllable : lyrics) {
			if (syllable.skip()) {
				continue;
			}
			final double textWidth = metrics.stringWidth(syllable.text());
			double right = center + textWidth / 2.0;
			if (syllable.hyphenAfter()) {
				right += hyphenWidth + hyphenPad;
			} else if (syllable.spaceAfter()) {
				right += wordSpace;
			}
			result = Math.max(result, right);
		}
		return result;
	}

	private java.awt.FontMetrics lyricMetrics(final double zoom) {
		final java.awt.Font font = getStaff().getViewContext().getScoreFonts()
				.getFont(FontStyle.STAFF_LYRIC, 1.0, zoom);
		return getStaff().getViewContext().getFontMetrics(font);
	}

	public double getNotationWidth(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode)) {
			return 0;
		}
		refreshLayout(zoom);
		double result = 0;
		for (final PositionedMusicalItem item : items) {
			result = Math.max(result, item.getWidth(zoom));
		}
		return result + solverExtraNoteSpace;
	}

	public double getCursorRightEdge(final double zoom) {
		refreshLayout(zoom);
		final boolean durationPadding = getStaff() == null || getStaff().getViewContext() == null
				|| getStaff().getViewContext().getPageSetup() == null
				|| getStaff().getViewContext().getPageSetup().isDurationPadding();
		double right = 0;
		for (final PositionedMusicalItem item : items) {
			final double itemZoom = item instanceof final NoteHeadItem note && note.isGrace()
					? zoom * NoteHeadItem.GRACE_SCALE : zoom;
			final double padding = durationPadding
					? EditorUtils.getDurationWidth(item.getDuration(), itemZoom)
					: 0.0;
			right = Math.max(right, item.getWidth(zoom) - padding);
		}
		return getPosition() + solverExtraNoteSpace + right;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (!isVisible(viewerMode)) {
			return;
		}

		refreshLayout(zoom);

		final Color color = isPlaying()
				? (getStaff() == null ? ThemeColor.PLAY_HIGHLIGHT.getColor()
						: getStaff().getViewContext().getPlayHighlightColor())
				: getColor();
		if (color != null) {
			// one of the highlight colors
			g2.setColor(color);
		}
		final boolean applyNoteheadColor = isPlaying() || isPrintVisible(viewerMode);
		for (final PositionedMusicalItem item : items) {
			if (item instanceof final NoteHeadItem noteHead) {
				noteHead.setApplyNoteheadColor(applyNoteheadColor);
			}
		}

		if (!noLegerLines) {
			drawLedgers(g2, x + solverExtraNoteSpace, y, zoom);
		}

		boolean hasStemUp = false;
		double minYup = 1000;
		double maxYup = -1000;
		PositionedMusicalItem firstItem = null;
		for (final PositionedMusicalItem itemUp : itemsUp) {
			itemUp.draw(g2, x + solverExtraNoteSpace, y, zoom);
			final double itemY = itemUp.getPositionY();
			if (firstItem == null || itemY < firstItem.getPositionY()) {
				firstItem = itemUp;
			}
			if (itemUp.hasStem()) {
				minYup = Math.min(minYup, itemY);
				maxYup = Math.max(maxYup, itemY);
				hasStemUp = true;
			}
		}

		boolean hasStemDown = false;
		double minYdown = 1000;
		double maxYdown = -1000;
		for (final PositionedMusicalItem itemDown : itemsDown) {
			itemDown.draw(g2, x + solverExtraNoteSpace, y, zoom);
			final double itemY = itemDown.getPositionY();
			if (firstItem == null || itemY < firstItem.getPositionY()) {
				firstItem = itemDown;
			}
			if (itemDown.hasStem()) {
				minYdown = Math.min(minYdown, itemY);
				maxYdown = Math.max(maxYdown, itemY);
				hasStemDown = true;
			}
		}
		if (itemRest.get() != null) {
			itemRest.get().draw(g2, x + solverExtraNoteSpace, y, zoom);
			if (firstItem == null || itemRest.get().getPositionY() < firstItem.getPositionY()) {
				firstItem = itemRest.get();
			}
		}
		if (firstItem == null) {
			throw new IllegalStateException("empty positioned musical element");
		}

		if (hasStemUp) {
			final int flagCount = switch (durationUp.get() == null ? NoteDuration.WHOLE : durationUp.get()) {
			case WHOLE, HALF, QUARTER -> 0;
			case EIGHTH -> 1;
			case SIXTEENTH -> 2;
			case THIRTY_SECOND -> 3;
			case SIXTY_FOURTH -> 4;
			default -> throw new IllegalStateException("unexpected note duration");
			};
			final double stemLength = effectiveStemLength(flagCount);
			drawStem(g2, new StemGeometry(x + solverExtraNoteSpace, y, minYup, maxYup + stemLength, zoom),
					viewerMode, sdc, new StemFlags(StemSide.UP, this.stemLength == null, flagCount));
		}
		if (hasStemDown) {
			final int flagCount = switch (durationDown.get() == null ? NoteDuration.WHOLE : durationDown.get()) {
			case WHOLE, HALF, QUARTER -> 0;
			case EIGHTH -> 1;
			case SIXTEENTH -> 2;
			case THIRTY_SECOND -> 3;
			case SIXTY_FOURTH -> 4;
			default -> throw new IllegalStateException("unexpected note duration");
			};
			final double stemLength = effectiveStemLength(flagCount);
			drawStem(g2, new StemGeometry(x + solverExtraNoteSpace, y, minYdown - stemLength, maxYdown, zoom),
					viewerMode, sdc, new StemFlags(StemSide.DOWN, this.stemLength == null, flagCount));
		}

		drawArticulations(g2, x + solverExtraNoteSpace, y, zoom, StemPresence.of(hasStemUp, hasStemDown), viewerMode);

		if (DEBUG_POSITION) {
			final Font defaultFont = Font.decode(null);
			g2.setFont(defaultFont);
			g2.setColor(Color.red);
			final int ix = (int) (x + solverExtraNoteSpace + .5);
			g2.drawString("t=" + getStartTime(), ix,
					(int) (y + .5 - EditorUtils.getPosition(firstItem.getPositionY(), musicFont, zoom)));
			g2.drawString("d=" + getDuration(), ix,
					(int) (y + .5 - EditorUtils.getPosition(firstItem.getPositionY() - 2, musicFont, zoom)));
			g2.drawString("x=" + ix, ix,
					(int) (y + .5 - EditorUtils.getPosition(firstItem.getPositionY() - 4, musicFont, zoom)));
		}

		drawSlurTies(g2, x, y, zoom, sdc, viewerMode);
		if (tupletGroup != null) {
			drawTuplet(g2, x, y, zoom, viewerMode, sdc, hasStemUp, maxYup, hasStemDown, minYdown);
		}
	}

	/**
	 * Draws ledger lines for the whole chord as filled rectangles, one per ledger
	 * Y, spanning the union of all laid-out notehead X's plus a half-notehead
	 * extension on each side. Replaces the former per-notehead glyph approach,
	 * which broke under chord voicing offsets.
	 */
	private void drawLedgers(final Graphics2D g2, final double x, final double y, final double zoom) {
		// Gather all noteheads (both sides + treat them uniformly for ledger Y).
		final List<PositionedMusicalItem> notes = new ArrayList<>();
		notes.addAll(itemsUp);
		notes.addAll(itemsDown);

		// Collect the set of ledger Y positions needed (even positions only).
		// Below the staff: positions -6,-8,... Above: 6,8,...
		final java.util.TreeSet<Integer> ledgerPositions = new java.util.TreeSet<>();
		for (final PositionedMusicalItem item : notes) {
			final int pos = (int) item.getPositionY();
			if (pos < -4) {
				for (int p = -5; p > pos; p -= 2) {
					ledgerPositions.add(p);
				}
			} else if (pos > 4) {
				for (int p = 5; p < pos; p += 2) {
					ledgerPositions.add(p);
				}
			}
		}
		if (ledgerPositions.isEmpty()) {
			return;
		}

		// Compute X span: union of notehead [position, position+W] across all notes
		// that have any ledger at all (only notes contributing to ledgerPositions
		// should widen the span — but in practice all chord notes with |pos|>4 do;
		// a note inside the staff doesn't extend the ledger, so filter).
		double xMin = Double.MAX_VALUE;
		double xMax = -Double.MAX_VALUE;
		double noteheadW = 0;
		for (final PositionedMusicalItem item : notes) {
			final int pos = (int) item.getPositionY();
			if (pos >= -4 && pos <= 4) {
				continue; // inside the staff, no ledger contribution
			}
			if (item instanceof final NoteHeadItem nhi) {
				final double left = nhi.getPositionX();
				final double w = nhi.getNoteheadWidth(zoom);
				xMin = Math.min(xMin, left);
				xMax = Math.max(xMax, left + w);
				noteheadW = w;
			}
		}
		if (noteheadW == 0) {
			return; // no noteheads above/below — nothing to draw
		}

		final double extension = noteheadW / 4;
		final double x0 = x + xMin - extension;
		final double x1 = x + xMax + extension;

		final double thickness = musicFont.getEngravingDefault("legerLineThickness", 0.16)
				* EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double halfThickness = thickness / 2;

		for (final int pos : ledgerPositions) {
			// Y for this ledger position. Below the staff: pos is -6,-8,...
			// The existing per-item formula used (pos + 3) for below, (pos + 5) for above.
			final double posLedgery;
			if (pos < 0) {
				posLedgery = y - EditorUtils.getPosition(pos + 3, musicFont, zoom);
			} else {
				posLedgery = y - EditorUtils.getPosition(pos + 5, musicFont, zoom);
			}
			final Rectangle2D ledger = new Rectangle2D.Double(x0, posLedgery - halfThickness, x1 - x0, thickness);
			g2.fill(ledger);
		}
	}

	/**
	 * Draws the element's articulations as Bravura glyphs, on the side opposite the
	 * stem (stemless whole notes use the pitch rule, see ArticulationItem.isAbove).
	 * The glyphs are anchored at the extreme notehead toward that side, centered on
	 * it, about a staff space away — near the note head, not the stem tip. Multiple
	 * articulations stack outward in Gould order, half a staff space apart. No
	 * collision avoidance yet (slurs, dots, ledger lines).
	 */
	private void drawArticulations(final Graphics2D g2, final double x, final double y, final double zoom,
			final StemPresence stems, final boolean viewerMode) {
		if (articulations.isEmpty() || !isMarkerVisible(articulationMarker, viewerMode)) {
			return;
		}

		double maxPosition = -1000;
		double minPosition = 1000;
		for (final PositionedMusicalItem item : items) {
			maxPosition = Math.max(maxPosition, item.getPositionY());
			minPosition = Math.min(minPosition, item.getPositionY());
		}
		final boolean above = ArticulationItem.isAbove(stems, (int) maxPosition);

		final double anchor;
		if (articulationMarker != null) {
			anchor = articulationMarker.getPosition();
		} else if (above) {
			anchor = maxPosition + 3;
		} else {
			anchor = minPosition - 3;
		}
		final double xCenter = x + extremeNoteheadCenterX(above, zoom);
		final Color previousColor = g2.getColor();
		applyMarkerColor(g2, articulationMarker);

		g2.setFont(musicFont.getFont(zoom));
		double position = anchor;
		for (final Articulation articulation : articulations) {
			final String glyphText = String
					.valueOf(musicFont.getGlyph(ArticulationItem.glyphName(articulation, above)).getCharacter());
			final double width = EditorUtils.getWidth(glyphText, musicFont, zoom);
			final GlyphVector glyphVector = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(),
					glyphText);
			final Shape shape = glyphVector.getOutline((float) (xCenter - width / 2),
					(float) (y - EditorUtils.getPosition((int) (position + 4), musicFont, zoom)));
			g2.fill(shape);
			position += above ? 1 : -1;
		}
		g2.setColor(previousColor);
	}

	private boolean isMarkerVisible(final Marker marker, final boolean viewerMode) {
		if (marker == null) {
			return true;
		}
		if (getStaff() == null) {
			return VisibilityResolver.isVisible(marker.getVisibility(),
					new VisibilityResolver.Context(viewerMode, 0, 1));
		}
		return VisibilityResolver.isVisible(marker.getVisibility(), new VisibilityResolver.Context(viewerMode,
				getStaff().getIndex(), getStaff().getViewContext().getStaffCount()));
	}

	private void applyMarkerColor(final Graphics2D g2, final Marker marker) {
		if (marker == null) {
			return;
		}
		final boolean printVisible = getStaff() == null
				? VisibilityResolver.isPrintVisible(marker.getVisibility(),
						new VisibilityResolver.Context(false, 0, 1))
				: VisibilityResolver.isPrintVisible(marker.getVisibility(), new VisibilityResolver.Context(false,
						getStaff().getIndex(), getStaff().getViewContext().getStaffCount()));
		if (!printVisible) {
			g2.setColor(invisibleColor());
			return;
		}
		if (marker.getColor() == null || getStaff() == null) {
			return;
		}
		final Color color = getStaff().getViewContext().resolveElementColor(marker.getColor());
		if (color != null) {
			g2.setColor(color);
		}
	}

	private double extremeNoteheadCenterX(final boolean above, final double zoom) {
		NoteHeadItem extreme = null;
		double extremePosition = above ? -1000 : 1000;
		for (final PositionedMusicalItem item : items) {
			if (item instanceof final NoteHeadItem noteHeadItem) {
				final double itemPosition = item.getPositionY();
				if (above ? itemPosition > extremePosition : itemPosition < extremePosition) {
					extremePosition = itemPosition;
					extreme = noteHeadItem;
				}
			}
		}
		if (extreme == null) {
			return 0;
		}
		return extreme.getPositionX() + extreme.getNoteheadWidth(zoom) / 2;
	}

	/** True if this grace has a stem on the given side (beam side). */
	boolean hasGraceStemOnSide(final boolean above) {
		if (!grace) {
			return false;
		}
		if (above) {
			for (final PositionedMusicalItem item : itemsUp) {
				if (item.hasStem()) {
					return true;
				}
			}
		} else {
			for (final PositionedMusicalItem item : itemsDown) {
				if (item.hasStem()) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * Clearance in staff spaces from the extreme notehead to just beyond this
	 * grace's beam.
	 */
	double graceBeamClearanceSpaces() {
		final NoteDuration duration = durationUp.get() != null ? durationUp.get() : durationDown.get();
		final int flagCount = switch (duration == null ? NoteDuration.WHOLE : duration) {
		case EIGHTH -> 1;
		case SIXTEENTH -> 2;
		case THIRTY_SECOND -> 3;
		case SIXTY_FOURTH -> 4;
		default -> 0;
		};
		// stem length in half-space units → staff spaces, plus the beam and a margin
		return effectiveStemLength(flagCount) * 0.5 + 0.16 * NoteHeadItem.GRACE_SCALE + 0.35;
	}

	private double effectiveStemLength(final int flagCount) {
		final double length = stemLength == null ? DEFAULT_STEM_LENGTH + 2 * (flagCount - 1) : stemLength;
		return grace ? length * NoteHeadItem.GRACE_SCALE : length;
	}

	private void drawStem(final Graphics2D g2, final StemGeometry geometry, final boolean viewerMode,
			final ScoreDrawContext sdc, final StemFlags flags) {
		final double x = geometry.x();
		final double y = geometry.y();
		final double y0 = geometry.y0();
		final double y1 = geometry.y1();
		final double zoom = geometry.zoom();
		final boolean up = flags.side().isUp();
		final boolean isDefaultStem = flags.isDefaultStem();
		final int flagCount = flags.flagCount();
		assert y1 > y0;

		final double stemThickness = musicFont.getEngravingDefault("stemThickness", 0.16);
		final double graceScale = grace ? NoteHeadItem.GRACE_SCALE : 1;
		final double stemWidth = stemThickness * EditorUtils.getPixelsPerStaffSpace(musicFont, zoom) * graceScale;

		final String dir;
		final double posx;
		final double xleft;
		final double xright;
		if (up) {
			xleft = x;
			xright = x + solverStemUpX;
			posx = xright - stemWidth;
			dir = "Up";
		} else {
			xleft = x;
			xright = x + solverStemDownX;
			posx = xright;
			dir = "Down";
		}

		// TODO: tuplets
		// Glyphs: tuplet0...tuplet9
		// Drawn differently if they match exactly the beam group or not (i.e. first and
		// last notes are identical, no matter what's in between)

		final NoteDuration dur = up ? durationUp.get() : durationDown.get();

		// Compensate the stem length when there is no flag
		final int delta = switch (dur == null ? NoteDuration.WHOLE : dur) {
		case WHOLE, HALF, QUARTER -> 2;
		case EIGHTH, SIXTEENTH, THIRTY_SECOND, SIXTY_FOURTH -> 0;
		default -> throw new IllegalStateException("unexpected note duration");
		};

		final double posy0 = y - EditorUtils.getPosition(y0 + 4 - (up ? 0 : delta), musicFont, zoom);
		final double posy1 = y - EditorUtils.getPosition(y1 + 4 + (up ? delta : 0), musicFont, zoom);

		if (beamGroup != null) {
			int nb = 0;
			for (int i = 0; i < beamGroup.getGroupCount(); i++) {
				if (beamGroup.getNote(i).isVisible(viewerMode)) {
					nb++;
				}
			}
			List<BeamPosition> beamPositions = sdc.get(beamGroup);
			if (beamPositions == null) {
				beamPositions = new ArrayList<>(nb);
				sdc.set(beamGroup, beamPositions);
			}
			final BeamPosition bp = new BeamPosition(posx, xleft, xright, posy0, posy1, flagCount, isDefaultStem);
			beamPositions.add(bp);
			if (beamPositions.size() < nb) {
				// Defer drawing of beam and stems until the end of the beam group
			} else {
				// OK now we have all the positions, let's draw the beams and stems

				final double beamWidth = musicFont.getEngravingDefault("beamThickness", 0.16)
						* EditorUtils.getPixelsPerStaffSpace(musicFont, zoom) * graceScale;

				// Start by straightening the beams to have something not too ugly (and close to
				// what I observed NWC does)
				final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
				final List<BeamPosition> straightenedBeamPositions = straightenBeamPositions(beamPositions, beamWidth,
						up, pps);

				// Draw all stems
				for (final BeamPosition bps : straightenedBeamPositions) {
					final Rectangle2D stem = new Rectangle2D.Double(bps.posx(), bps.posy1(), stemWidth,
							bps.posy0() - bps.posy1());
					g2.fill(stem);
				}

				drawBeams(g2, straightenedBeamPositions, stemWidth, beamWidth, up, zoom);

				final String tupletGlyphs = tupletGroup == null ? null : tupletGroup.getGlyphs();
				if (tupletGroup != null && beamGroup.sameRange(tupletGroup) && tupletGlyphs != null) {
					final BeamPosition bp0 = beamPositions.get(0);
					final BeamPosition bpn = beamPositions.get(beamPositions.size() - 1);

					final GlyphVector gv = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(),
							tupletGlyphs);
					final Rectangle2D numBounds = gv.getVisualBounds();

					final double tupletX = bp0.posx() + (bpn.posx() - bp0.posx() - numBounds.getWidth()) / 2;

					final double beamSlope = (bpn.posy1() - bp0.posy1()) / (bpn.posx() - bp0.posx());
					final double tupletY = up ? posy1 + beamSlope * (bpn.posx() - bp0.posx()) - zoom / 10
							: posy0 + beamSlope * (bpn.posx() - bp0.posx()) + zoom / 10;

					final Shape tupletShape = gv.getOutline((float) tupletX, (float) tupletY);
					g2.fill(tupletShape);
				}
			}
		} else {
			final Rectangle2D stem = new Rectangle2D.Double(posx, posy1, stemWidth, posy0 - posy1);
			g2.fill(stem);

			final Glyph flagGlyph = switch (dur == null ? NoteDuration.WHOLE : dur) {
			case WHOLE, HALF, QUARTER -> null;
			case EIGHTH -> musicFont.getGlyph("flag8th" + dir);
			case SIXTEENTH -> musicFont.getGlyph("flag16th" + dir);
			case THIRTY_SECOND -> musicFont.getGlyph("flag32nd" + dir);
			case SIXTY_FOURTH -> musicFont.getGlyph("flag64th" + dir);
			default -> throw new IllegalStateException("unexpected note duration");
			};
			if (flagGlyph != null) {
				final String flag = Character.toString(flagGlyph.getCharacter());
				final double stemY = up ? posy1 : posy0;
				final GlyphVector gv = musicFont.getFont(zoom * graceScale).createGlyphVector(g2.getFontRenderContext(),
						flag);
				final Shape flagShape = gv.getOutline((float) posx, (float) stemY);
				g2.fill(flagShape);
			}

		}
	}

	private record TupletBounds(double left, double right, double top, double bottom, Boolean stemsUp) {

		TupletBounds union(final TupletBounds other) {
			return new TupletBounds(Math.min(left, other.left), Math.max(right, other.right),
					Math.min(top, other.top), Math.max(bottom, other.bottom),
					stemsUp != null ? stemsUp : other.stemsUp);
		}
	}

	private void drawTuplet(final Graphics2D g2, final double x, final double y, final double zoom,
			final boolean viewerMode, final ScoreDrawContext sdc, final boolean hasStemUp, final double maxYup,
			final boolean hasStemDown, final double minYdown) {
		double left = x - getLeftOverhang(false, zoom);
		double right = x + solverExtraNoteSpace;
		double top = Double.MAX_VALUE;
		double bottom = -Double.MAX_VALUE;
		for (final PositionedMusicalItem item : items) {
			right = Math.max(right, x + solverExtraNoteSpace + item.getPositionX() + item.getWidth(zoom));
			final double itemY = y - EditorUtils.getPosition(item.getPositionY(), musicFont, zoom);
			top = Math.min(top, itemY - zoom);
			bottom = Math.max(bottom, itemY + zoom);
		}
		if (hasStemUp) {
			final int flagCount = flagCount(durationUp.get());
			top = Math.min(top,
					y - EditorUtils.getPosition(maxYup + effectiveStemLength(flagCount) + 4, musicFont, zoom));
			right = Math.max(right, x + solverExtraNoteSpace + Math.max(0, solverStemUpX));
			left = Math.min(left, x + solverExtraNoteSpace + Math.min(0, solverStemUpX));
		}
		if (hasStemDown) {
			final int flagCount = flagCount(durationDown.get());
			bottom = Math.max(bottom,
					y - EditorUtils.getPosition(minYdown - effectiveStemLength(flagCount) + 4, musicFont, zoom));
			right = Math.max(right, x + solverExtraNoteSpace + Math.max(0, solverStemDownX));
			left = Math.min(left, x + solverExtraNoteSpace + Math.min(0, solverStemDownX));
		}
		final Boolean stemsUp = hasStemUp ? Boolean.TRUE : hasStemDown ? Boolean.FALSE : null;
		final TupletBounds member = new TupletBounds(left, right, top, bottom, stemsUp);
		final TupletBounds existing = sdc.get(tupletGroup);
		final TupletBounds bounds = existing == null ? member : existing.union(member);
		sdc.set(tupletGroup, bounds);
		if (isLastVisibleTupletMember(viewerMode)) {
			final PositionedMusicalElement first = tupletGroup.getNote(0);
			if (!isMarkerVisible(first.getTripletMarker(), viewerMode)) {
				return;
			}
			final boolean beamMatched = beamGroup != null && beamGroup.sameRange(tupletGroup);
			final String glyphs = tupletGroup.getGlyphs();
			if (!beamMatched && glyphs != null) {
				final Color previousColor = g2.getColor();
				applyMarkerColor(g2, first.getTripletMarker());
				drawBracketTuplet(g2, bounds, zoom, glyphs);
				g2.setColor(previousColor);
			}
		}
	}

	private boolean isLastVisibleTupletMember(final boolean viewerMode) {
		boolean seen = false;
		for (int i = 0; i < tupletGroup.getGroupCount(); i++) {
			final PositionedMusicalElement member = tupletGroup.getNote(i);
			if (member == this) {
				seen = true;
			} else if (seen && member.isVisible(viewerMode)) {
				return false;
			}
		}
		return seen;
	}

	private static int flagCount(final NoteDuration duration) {
		switch (duration == null ? NoteDuration.WHOLE : duration) {
		case WHOLE, HALF, QUARTER -> {
			return 0;
		}
		case EIGHTH -> {
			return 1;
		}
		case SIXTEENTH -> {
			return 2;
		}
		case THIRTY_SECOND -> {
			return 3;
		}
		case SIXTY_FOURTH -> {
			return 4;
		}
		default -> throw new IllegalStateException("unexpected note duration");
		}
	}

	private void drawBracketTuplet(final Graphics2D g2, final TupletBounds bounds, final double zoom,
			final String tupletGlyphs) {
		final boolean up = bounds.stemsUp() == null || bounds.stemsUp();
		final double pixelsPerStaffSpace = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double bracketThickness = musicFont.getEngravingDefault("tupletBracketThickness", 0.16);
		final double bracketWidth = bracketThickness * pixelsPerStaffSpace;
		final double hookHeight = pixelsPerStaffSpace * 0.66;

		final FontRenderContext frc = g2.getFontRenderContext();
		final GlyphVector gv = musicFont.getFont(zoom).createGlyphVector(frc, tupletGlyphs);
		final Rectangle2D numBounds = gv.getVisualBounds();

		final double numWidth = numBounds.getWidth();
		final double centerX = (bounds.left() + bounds.right()) / 2.0;
		final double gapStart = centerX - numWidth / 2.0 - zoom / 10;
		final double gapEnd = centerX + numWidth / 2.0 + zoom / 10;

		final double posy = up ? bounds.top() - 2 * hookHeight : bounds.bottom() + 2 * hookHeight;
		final double bracketY = up ? posy - hookHeight : posy + hookHeight;

		g2.setStroke(new BasicStroke((float) bracketWidth));
		g2.draw(new Line2D.Double(bounds.left(), bracketY, gapStart, bracketY));
		g2.draw(new Line2D.Double(gapEnd, bracketY, bounds.right(), bracketY));
		g2.draw(new Line2D.Double(bounds.left(), bracketY, bounds.left(), posy));
		g2.draw(new Line2D.Double(bounds.right(), bracketY, bounds.right(), posy));

		final double numberX = centerX - numWidth / 2f;
		final double numberY = up ? posy - 1 : posy + numBounds.getHeight();
		final Shape numShape = gv.getOutline((float) numberX, (float) numberY);
		g2.fill(numShape);
	}

	private void drawBeams(final Graphics2D g2, final List<BeamPosition> beamPositions, final double stemWidth,
			final double beamWidth, final boolean up, final double zoom) {
		final double interBeamWidth = beamWidth * 1.5;

		final BeamPosition bp0 = beamPositions.get(0);
		final BeamPosition bpn = beamPositions.get(beamPositions.size() - 1);

		final double bx0 = bp0.posx();
		final double bx1 = bpn.posx() + stemWidth;
		final double by0;
		final double by1;
		if (up) {
			by0 = bp0.posy1();
			by1 = bpn.posy1();
		} else {
			by0 = bp0.posy0();
			by1 = bpn.posy0();
		}

		// Draw first beam
		drawBeam(g2, bx0, by0, bx1, by1, beamWidth);
		final int maxBeams = getMaxBeams(beamPositions);
		if (maxBeams > 1) {
			// draw extra beams (secondary beams for runs of >=2 notes at this level,
			// beamlet stubs for isolated notes)
			final int nb = beamPositions.size();
			for (int b = 2; b <= maxBeams; b++) {
				int runStart = -1; // index of start of the current run
				int runEnd = -1; // index of the last note seen so far that qualifies (n >= b)
				for (int i = 0; i < nb; i++) {
					final BeamPosition bpi = beamPositions.get(i);
					if (bpi.n() >= b) {
						if (runStart == -1) {
							runStart = i; // start a new run
						}
						runEnd = i;
					} else if (runStart != -1) {
						drawSecondaryBeamSegment(g2, beamPositions, runStart, runEnd, b, interBeamWidth, beamWidth, up);
						runStart = -1;
						runEnd = -1;
					}
				}
				if (runStart != -1) {
					drawSecondaryBeamSegment(g2, beamPositions, runStart, runEnd, b, interBeamWidth, beamWidth, up);
				}
			}
		}
	}

	/**
	 * Draws one secondary-beam segment (or, for a run of a single note, a short
	 * beamlet stub toward its nearest neighbour).
	 *
	 * @param runStart index (into beamPositions) of the first note of the run
	 * @param runEnd   index (into beamPositions) of the last note of the run — must
	 *                 be the last note that actually qualified for this beam level,
	 *                 never a disqualifying one
	 */
	private void drawSecondaryBeamSegment(final Graphics2D g2, final List<BeamPosition> beamPositions,
			final int runStart, final int runEnd, final int b, final double interBeamWidth, final double beamWidth,
			final boolean up) {
		final BeamPosition startBp = beamPositions.get(runStart);
		final double levelOffset = interBeamWidth * (up ? b - 1 : 1 - b);
		final double ys = (up ? startBp.posy1() : startBp.posy0()) + levelOffset;
		if (runEnd > runStart) {
			// Two or more consecutive notes need this beam level: draw a full segment
			// between the first and the last note that actually qualifies.
			final BeamPosition endBp = beamPositions.get(runEnd);
			final double ye = (up ? endBp.posy1() : endBp.posy0()) + levelOffset;
			drawBeam(g2, startBp.posx(), ys, endBp.posx(), ye, beamWidth);
		} else {
			// A single, isolated note needs this beam level: draw a short beamlet
			// stub pointing toward its nearest neighbour in the beam group (toward
			// the previous note, unless this is the very first note of the group).
			final int neighbourIndex = runStart > 0 ? runStart - 1 : runStart + 1;
			final BeamPosition neighbourBp = beamPositions.get(neighbourIndex);
			final double stubX = startBp.posx() + (neighbourBp.posx() - startBp.posx()) / 2.0;
			drawBeam(g2, startBp.posx(), ys, stubX, ys, beamWidth);
		}
	}

	private int getMaxBeams(final List<BeamPosition> beamPositions) {
		int result = 0;
		for (final BeamPosition bps : beamPositions) {
			if (bps.n() > result) {
				result = bps.n();
			}
		}
		return result;
	}

	static List<BeamPosition> straightenBeamPositions(final List<BeamPosition> beamPositions, final double beamWidth,
			final boolean up, final double pixelsPerStaffSpace) {
		final List<BeamPosition> result;

		if (beamPositions.isEmpty()) {
			result = beamPositions;
		} else {
			final BeamPosition first = beamPositions.get(0);
			final BeamPosition last = beamPositions.get(beamPositions.size() - 1);
			final double noteheadSlope = (last.posy0() - first.posy0()) / (last.posx() - first.posx());

			// First: gather all non-default stem, compare the resulting slope
			// with the noteheads slope, adjust to keep the good slope
			// Must keep the same slope except if only the extremities are non-default

			// NWC behaviour:
			// - check if the first and last one have a non-default value. If at least one
			// does, this drives the slope
			// - check if another stem has a non-default value. If so, use them for slope
			// computation. The biggest stem wins. The slope cannot go opposite to the
			// noteheads. It either goes in the same direction, or flat.

			double slope = noteheadSlope;
			if (!first.isDefaultStem() || !last.isDefaultStem()) {
				// If the first or last stem is non-default, allow contrary slope
				slope = (up ? last.posy1() - first.posy1() : last.posy0() - first.posy0()) / (last.posx() - first.posx());
			} else {
				boolean hasMiddleNonDefault = false;
				for (int i = 1; i < beamPositions.size() - 1; i++) {
					if (!beamPositions.get(i).isDefaultStem()) {
						hasMiddleNonDefault = true;
						break;
					}
				}
				if (hasMiddleNonDefault) {
					// Adjust slope based on all non-default stems in the middle
					double adjustedSlope = 0;
					int count = 0;
					for (final BeamPosition bp : beamPositions) {
						if (!bp.isDefaultStem()) {
							adjustedSlope += (up ? bp.posy1() - first.posy1() : bp.posy0() - first.posy0())
									/ (bp.posx() - first.posx());
							count++;
						}
					}
					slope = count > 0 ? adjustedSlope / count : noteheadSlope;

					// Ensure the slope is consistent with the notehead slope
					if (Math.signum(slope) != Math.signum(noteheadSlope)) {
						slope = 0; // Flatten the slope
					}
				}
			}

			// Cap the slope so extreme intervals don't produce an overly steep beam:
			// the total rise across the beam should not exceed about one staff space,
			// regardless of how big the underlying pitch interval is.
			final double dx = last.posx() - first.posx();
			if (dx != 0) {
				final double maxSlope = pixelsPerStaffSpace / dx;
				if (slope > maxSlope) {
					slope = maxSlope;
				} else if (slope < -maxSlope) {
					slope = -maxSlope;
				}
			}

			// Envelope: compute intercept that clears every note's required stem tip,
			// then assign adjusted Y values along the chosen slope.
			// For up: intercept = min(posy1 - slope*(posx-x0)) over all notes.
			// For down: intercept = max(posy0 - slope*(posx-x0)) over all notes.
			final double x0 = first.posx();
			if (up) {
				double intercept = Double.MAX_VALUE;
				for (final BeamPosition bp : beamPositions) {
					intercept = Math.min(intercept, bp.posy1() - slope * (bp.posx() - x0));
				}
				result = new ArrayList<>(beamPositions.size());
				for (final BeamPosition bp : beamPositions) {
					final double adjustedY1 = intercept + slope * (bp.posx() - x0);
					final double adjustedY0 = bp.posy0();
					result.add(new BeamPosition(bp.posx(), bp.xleft(), bp.xright(), adjustedY0, adjustedY1, bp.n(),
							bp.isDefaultStem()));
				}
			} else {
				double intercept = -Double.MAX_VALUE;
				for (final BeamPosition bp : beamPositions) {
					intercept = Math.max(intercept, bp.posy0() - slope * (bp.posx() - x0));
				}
				result = new ArrayList<>(beamPositions.size());
				for (final BeamPosition bp : beamPositions) {
					final double adjustedY0 = intercept + slope * (bp.posx() - x0) - beamWidth;
					final double adjustedY1 = bp.posy1();
					result.add(new BeamPosition(bp.posx(), bp.xleft(), bp.xright(), adjustedY0, adjustedY1, bp.n(),
							bp.isDefaultStem()));
				}
			}
		}

		return result;
	}

	private void drawBeam(final Graphics2D g2, final double x1, final double y1, final double x2, final double y2,
			final double beamWidth) {
		// Bottom points of the beam (shift down by thickness)
		final double y1b = y1 + beamWidth;
		final double y2b = y2 + beamWidth;

		final Path2D.Double beam = new Path2D.Double();
		beam.moveTo(x1, y1); // top left
		beam.lineTo(x2, y2); // top right
		beam.lineTo(x2, y2b); // bottom right
		beam.lineTo(x1, y1b); // bottom left
		beam.closePath();

		g2.fill(beam);
	}

	private void drawSlurTies(final Graphics2D g2, final double x, final double y, final double zoom,
			final ScoreDrawContext sdc, final boolean viewerMode) {
		if (incomingSlurTies.isEmpty()) {
			return;
		}
		// The staff layout origin: the arc source may be outside the paint clip
		// (culling), so its position is recomputed from the layout instead of
		// relying on it having been drawn in this pass.
		final double originX = x - getPosition();
		for (final SlurTieArc arc : incomingSlurTies) {
			if (sdc != null && !sdc.shouldDrawArc(arc)) {
				continue;
			}
			final PositionedMusicalElement source = arc.getSource();
			if (arc.getType() == SlurTieArc.Type.SLUR && !isMarkerVisible(source.getSlurMarker(), viewerMode)) {
				continue;
			}
			final Color previousColor = g2.getColor();
			if (arc.getType() == SlurTieArc.Type.SLUR) {
				applyMarkerColor(g2, source.getSlurMarker());
			}
			source.refreshLayout(zoom);
			final double sourceX = originX + source.getPosition();
			final List<SlurTieArc.Anchor> sourceAnchors = source.computeSlurTieAnchors(arc, sourceX, y, zoom);
			final List<SlurTieArc.Anchor> targetAnchors = computeSlurTieAnchors(arc, x, y, zoom);
			LOGGER.debug("slur/tie draw: sourceX={} sourceAnchors={} targetAnchors={} above={}", sourceX,
					sourceAnchors.size(), targetAnchors.size(), arc.isAbove());
			if (sourceAnchors.isEmpty() || targetAnchors.isEmpty()) {
				continue;
			}
			if (arc.getType() == SlurTieArc.Type.SLUR) {
				// slur: one arc between the extreme noteheads (pitches may differ);
				// the curve is lifted so that it clears every notehead of the chain,
				// including accidentals (a sharp stands about one staff space above
				// its notehead center)
				final ArcPlacement placement = arc.getPlacement();
				final boolean above = placement.isAbove();
				final List<double[]> constraints = computeChainConstraints(arc, originX, y, zoom, above);
				for (final PositionedMusicalElement member : arc.getChainElements()) {
					final Marker slurMarker = member.getSlurMarker();
					if (slurMarker != null && isMarkerVisible(slurMarker, viewerMode)) {
						final double markerY = y - EditorUtils.getPosition(slurMarker.getPosition() + 4, musicFont, zoom);
						constraints.add(new double[] { originX + member.getPosition(), markerY });
					}
				}
				final SlurTieArc.Anchor sourceOuter = outerAnchor(sourceAnchors, above);
				final SlurTieArc.Anchor targetOuter = outerAnchor(targetAnchors, above);
				final Marker sourceMarker = source.getSlurMarker();
				SlurTieArc.Anchor adjustedSource = sourceOuter;
				if (sourceMarker != null && isMarkerVisible(sourceMarker, viewerMode)) {
					final double markerY = y - EditorUtils.getPosition(sourceMarker.getPosition() + 4, musicFont, zoom);
					if (above ? markerY < sourceOuter.cy : markerY > sourceOuter.cy) {
						adjustedSource = new SlurTieArc.Anchor(sourceOuter.position, sourceOuter.cx, markerY,
								sourceOuter.noteheadWidth);
					}
				}
				drawArc(g2, new ArcDrawRequest(adjustedSource, targetOuter, placement, SlurTieArc.Type.SLUR, zoom,
						arc.getScale(), constraints));
				g2.setColor(previousColor);
			} else if (arc.getTieBreakClef() != null) {
				drawBrokenTies(g2, arc, sourceAnchors, targetAnchors, originX, zoom);
			} else if (arc.isAllPositions() && samePositions(sourceAnchors, targetAnchors)) {
				// all source noteheads tie to matching target noteheads: single arc
				// between the outer noteheads
				final ArcPlacement placement = arc.getPlacement();
				final boolean above = placement.isAbove();
				final SlurTieArc.Anchor sourceOuter = outerAnchor(sourceAnchors, above);
				final SlurTieArc.Anchor targetOuter = outerAnchor(targetAnchors, above);
				drawArc(g2, new ArcDrawRequest(sourceOuter, targetOuter, placement, SlurTieArc.Type.TIE, zoom, 1, null));
			} else {
				for (final SlurTieArc.Anchor sourceAnchor : sourceAnchors) {
					for (final SlurTieArc.Anchor targetAnchor : targetAnchors) {
						if (sourceAnchor.position == targetAnchor.position) {
							drawArc(g2, new ArcDrawRequest(sourceAnchor, targetAnchor, arc.getPlacement(),
									SlurTieArc.Type.TIE, zoom, 1, null));
						}
					}
				}
			}
		}
	}

	private static boolean samePositions(final List<SlurTieArc.Anchor> sourceAnchors,
			final List<SlurTieArc.Anchor> targetAnchors) {
		if (sourceAnchors.size() != targetAnchors.size()) {
			return false;
		}
		for (final SlurTieArc.Anchor source : sourceAnchors) {
			boolean found = false;
			for (final SlurTieArc.Anchor target : targetAnchors) {
				if (source.position == target.position) {
					found = true;
					break;
				}
			}
			if (!found) {
				return false;
			}
		}
		return true;
	}

	private void drawBrokenTies(final Graphics2D g2, final SlurTieArc arc, final List<SlurTieArc.Anchor> sourceAnchors,
			final List<SlurTieArc.Anchor> targetAnchors, final double originX, final double zoom) {
		final double pixelsPerStaffSpace = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double gap = 0.5 * pixelsPerStaffSpace;
		final double breakX = originX + arc.getTieBreakClef().getPosition();
		final ArcPlacement placement = arc.getPlacement();

		for (final SlurTieArc.Anchor source : sourceAnchors) {
			for (final SlurTieArc.Anchor target : targetAnchors) {
				if (source.position != target.position) {
					continue;
				}
				final SlurTieArc.Anchor left = new SlurTieArc.Anchor(source.position, breakX - gap, source.cy, 0);
				final SlurTieArc.Anchor right = new SlurTieArc.Anchor(target.position, breakX + gap, target.cy, 0);
				drawArc(g2, new ArcDrawRequest(source, left, placement, SlurTieArc.Type.TIE, zoom, 1, null));
				drawArc(g2, new ArcDrawRequest(right, target, placement, SlurTieArc.Type.TIE, zoom, 1, null));
			}
		}
	}

	/**
	 * Per-element clearance constraints for the arc: each entry is
	 * {@code (x, limitY)} — at that x, the arc must not reach below limitY (above)
	 * / above limitY (below). The allowance per notehead is measured from the
	 * notehead center: half a notehead plus a margin, extended when the notehead
	 * carries an accidental (a sharp stands about one staff space above its
	 * notehead center).
	 */
	private List<double[]> computeChainConstraints(final SlurTieArc arc, final double originX, final double y,
			final double zoom, final boolean above) {
		final List<double[]> result = new ArrayList<>();
		final List<PositionedMusicalElement> chainElements = arc.getChainElements();
		if (chainElements == null) {
			return result;
		}
		final double pixelsPerStaffSpace = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double margin = 0.25 * pixelsPerStaffSpace;
		for (final PositionedMusicalElement element : chainElements) {
			element.refreshLayout(zoom);
			final double elementX = originX + element.getPosition();
			for (final NoteHeadItem noteHead : noteHeads(element)) {
				final double cy = y - EditorUtils.getPosition((float) noteHead.getPositionY() + 4, musicFont, zoom);
				final double allowance;
				if (element.hasGraceStemOnSide(above)) {
					// the grace slur is drawn beyond the beam: it must clear the
					// whole stem+beam, not just the notehead
					allowance = element.graceBeamClearanceSpaces() * pixelsPerStaffSpace + margin;
				} else {
					allowance = (noteHead.hasAccidental() ? 1.75 : 0.75) * pixelsPerStaffSpace + margin;
				}
				result.add(new double[] { elementX, above ? cy - allowance : cy + allowance });
			}
		}
		return result;
	}

	private List<NoteHeadItem> noteHeads(final PositionedMusicalElement element) {
		final List<NoteHeadItem> noteHeads = new ArrayList<>();
		for (final PositionedMusicalItem item : element.itemsUp) {
			if (item instanceof final NoteHeadItem noteHead) {
				noteHeads.add(noteHead);
			}
		}
		for (final PositionedMusicalItem item : element.itemsDown) {
			if (item instanceof final NoteHeadItem noteHead) {
				noteHeads.add(noteHead);
			}
		}
		return noteHeads;
	}

	private SlurTieArc.Anchor outerAnchor(final List<SlurTieArc.Anchor> anchors, final boolean above) {
		SlurTieArc.Anchor result = anchors.get(0);
		for (final SlurTieArc.Anchor anchor : anchors) {
			if (above ? anchor.position > result.position : anchor.position < result.position) {
				result = anchor;
			}
		}
		return result;
	}

	private List<SlurTieArc.Anchor> computeSlurTieAnchors(final SlurTieArc arc, final double x, final double y,
			final double zoom) {
		final List<SlurTieArc.Anchor> result = new ArrayList<>();
		final List<NoteHeadItem> noteHeads = noteHeads(this);
		if (arc.getType() == SlurTieArc.Type.SLUR) {
			// single anchor at the extreme notehead toward the arc side
			final boolean above = arc.isAbove();
			if (arc.isGrace() && grace && beamGroup != null && hasGraceStemOnSide(above)) {
				// beamed grace: the slur starts at the beam (the stem's other
				// extremity), not at the notehead
				result.add(graceBeamAnchor(above, x, y, zoom));
				return result;
			}
			NoteHeadItem extreme = null;
			for (final NoteHeadItem noteHead : noteHeads) {
				if (extreme == null || (above ? noteHead.getPositionY() > extreme.getPositionY()
						: noteHead.getPositionY() < extreme.getPositionY())) {
					extreme = noteHead;
				}
			}
			if (extreme != null) {
				result.add(anchorOf(extreme, x, y, zoom));
			}
		} else {
			final List<Float> positions = arc.getTiePositions();
			for (final NoteHeadItem noteHead : noteHeads) {
				if (positions == null || positions.contains((float) noteHead.getPositionY())) {
					result.add(anchorOf(noteHead, x, y, zoom));
				}
			}
		}
		return result;
	}

	/**
	 * Anchor at the stem tip (the beam end) of this beamed grace, mirroring
	 * drawStem's tip geometry. Zero notehead width so the slur starts exactly at
	 * the stem.
	 */
	private SlurTieArc.Anchor graceBeamAnchor(final boolean above, final double x, final double y, final double zoom) {
		final double extremePosition;
		final NoteDuration duration;
		if (above) {
			double maxY = -1000;
			for (final PositionedMusicalItem item : itemsUp) {
				maxY = Math.max(maxY, item.getPositionY());
			}
			extremePosition = maxY;
			duration = durationUp.get();
		} else {
			double minY = 1000;
			for (final PositionedMusicalItem item : itemsDown) {
				minY = Math.min(minY, item.getPositionY());
			}
			extremePosition = minY;
			duration = durationDown.get();
		}
		final int flagCount = switch (duration == null ? NoteDuration.WHOLE : duration) {
		case EIGHTH -> 1;
		case SIXTEENTH -> 2;
		case THIRTY_SECOND -> 3;
		case SIXTY_FOURTH -> 4;
		default -> 0;
		};
		final int delta = flagCount == 0 ? 2 : 0;
		final double stemLength = effectiveStemLength(flagCount);
		final float tip = (float) (above ? extremePosition + stemLength + delta : extremePosition - stemLength - delta);
		final double cx = x + solverExtraNoteSpace + (above ? solverStemUpX : solverStemDownX);
		final double cy = y - EditorUtils.getPosition(tip + 4, musicFont, zoom);
		return new SlurTieArc.Anchor(tip, cx, cy, 0);
	}

	private SlurTieArc.Anchor anchorOf(final NoteHeadItem noteHead, final double x, final double y, final double zoom) {
		final float position = (float) noteHead.getPositionY();
		final double noteheadWidth = noteHead.getNoteheadWidth(zoom);
		final double cx = x + solverExtraNoteSpace + noteHead.getPositionX() + noteheadWidth / 2;
		final double cy = y - EditorUtils.getPosition(position + 4, musicFont, zoom);
		return new SlurTieArc.Anchor(position, cx, cy, noteheadWidth);
	}

	private record ArcDrawRequest(SlurTieArc.Anchor source, SlurTieArc.Anchor target, ArcPlacement placement,
			SlurTieArc.Type type, double zoom, double scale, List<double[]> constraints) {
	}

	private void drawArc(final Graphics2D g2, final ArcDrawRequest request) {
		final SlurTieArc.Anchor source = request.source();
		final SlurTieArc.Anchor target = request.target();
		final boolean above = request.placement().isAbove();
		final boolean isTie = request.type() == SlurTieArc.Type.TIE;
		final double zoom = request.zoom();
		final double scale = request.scale();
		final List<double[]> constraints = request.constraints();
		final double pixelsPerStaffSpace = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double clearance = 0.75 * scale * pixelsPerStaffSpace;
		final double curveHeight = (isTie ? 0.5 : 1.0) * scale * pixelsPerStaffSpace;

		final double inset = Math.min(source.noteheadWidth, target.noteheadWidth) / 4;
		final double x1 = source.cx + inset;
		final double x2 = target.cx - inset;
		final double y1 = above ? source.cy - clearance : source.cy + clearance;
		final double y2 = above ? target.cy - clearance : target.cy + clearance;

		// Tapered arc (as engraved fonts do): filled shape between two quadratic
		// curves sharing their endpoints, thickest at the middle, pinched at the
		// ends. A quadratic control point must be offset twice the desired apex.
		final double thickness = musicFont.getEngravingDefault("slurMidpointThickness", 0.22) * scale
				* pixelsPerStaffSpace;
		final double direction = above ? -1 : 1;
		final double midX = (x1 + x2) / 2;
		final double midY = (y1 + y2) / 2;

		// control point of the inner curve (the arc boundary closest to the
		// notes): geometric default, lifted so the arc body clears every chain
		// constraint. For a quadratic curve y(t) = (1-t)^2 y1 + 2t(1-t) ctrl
		// + t^2 y2, each constraint (x, limit) with t = (x - x1) / (x2 - x1)
		// yields an upper (below: lower) bound on ctrl.
		double ctrlInner = midY + direction * 2 * curveHeight;
		if (constraints != null && x2 > x1) {
			for (final double[] constraint : constraints) {
				final double t = (constraint[0] - x1) / (x2 - x1);
				// near the endpoints the arc is pinched to its noteheads, which
				// already carry the endpoint clearance; the constraint formula
				// degenerates there (2t(1-t) -> 0)
				if (t > 0.1 && t < 0.9) {
					final double bound = (constraint[1] - ((1 - t) * (1 - t) * y1 + t * t * y2)) / (2 * t * (1 - t));
					ctrlInner = above ? Math.min(ctrlInner, bound) : Math.max(ctrlInner, bound);
				}
			}
		}
		final double ctrlOuter = ctrlInner + direction * 2 * thickness;

		final Path2D arc = new Path2D.Double();
		arc.moveTo(x1, y1);
		arc.quadTo(midX, ctrlOuter, x2, y2);
		arc.quadTo(midX, ctrlInner, x1, y1);
		arc.closePath();
		g2.fill(arc);
	}

	/** Invalidates cached positioned-item geometry after an in-place item update. */
	public void invalidateLayout() {
		refresh();
	}

	/** Override the duration derived from items (e.g. full-measure rests). */
	public void overrideDuration(final long duration) {
		setDuration(duration);
	}

	private void refresh() {
		final DurationGetter durationGetter = new DurationGetter();
		for (final PositionedMusicalItem item : items) {
			item.accept(durationGetter);
		}
		setDuration(durationGetter.getDuration());
		mustRefreshLayout.set(true);
	}

	private void refreshLayout(final double zoom) {
		if (mustRefreshLayout.getAndSet(false) || Double.compare(layoutZoom, zoom) != 0) {
			layoutZoom = zoom;
			itemsUp.clear();
			itemsDown.clear();
			itemRest.set(null);
			final PositionedMusicalElementConstraintsSolver layout = new PositionedMusicalElementConstraintsSolver(
					new Config(items, zoom, extraNoteSpace, extraAccidentalSpace),
					new Sinks(new SideSinks(itemsUp::add, durationUp::set),
							new SideSinks(itemsDown::add, durationDown::set),
							new SideSinks(itemRest::set, durationRest::set)));
			solverStemUpX = layout.getStemUpX();
			solverStemDownX = layout.getStemDownX();
			solverExtraNoteSpace = layout.getExtraNoteSpace();
		}
	}

	private static class DurationGetter implements PositionedMusicalItemVisitor {

		private long duration = Integer.MAX_VALUE;
		private boolean stop;

		public long getDuration() {
			return duration;
		}

		@Override
		public void visitNoteHeadItem(final NoteHeadItem noteHeadItem) {
			if (!stop) {
				duration = Math.min(duration, noteHeadItem.getDuration());
			}
		}

		@Override
		public void visitRestItem(final RestItem restItem) {
			duration = restItem.getDuration();
			stop = true;
		}

	}

	private record StemGeometry(double x, double y, double y0, double y1, double zoom) {
	}

	private record StemFlags(StemSide side, boolean isDefaultStem, int flagCount) {
	}

	record BeamPosition(double posx, double xleft, double xright, double posy0, double posy1, int n,
			boolean isDefaultStem) {
	}

}
