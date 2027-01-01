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

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.PlayHighlight.PlayStart;
import net.cadrian.macchiatogui.gui.editor.element.AccidentalMark;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.ElementStyle;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.HairpinElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.LyricSyllable;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadSpec;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem.StemPosition;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.element.RestItem;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.LyricsAlignment;
import net.cadrian.macchiatogui.nwc.model.LyricsPlacement;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public class StaffEditor {

	private static final AtomicInteger ID_COUNT = new AtomicInteger();

	/**
	 * Left margin reserved before the first element (clef), in zoom units —
	 * matching NWC's convention of leaving a small gap at the very start of a staff
	 * (eventually useful for showing a cursor/ledger lines there before any content
	 * exists). Referenced by ScoreLayout when positioning elements, and here when
	 * drawing the staff lines and the start line. Starting guess, not tuned for
	 * pixel-exact NWC parity.
	 */
	public static final double LEFT_MARGIN_FACTOR = 0.3;

	/**
	 * Alpha for the reminder overlay (semi-transparent clef/key).
	 */
	static final float REMINDER_ALPHA = 0.55f;

	private static final Comparator<MusicalElement> ELEMENT_POSITION_COMPARATOR = (o1, o2) -> Double
			.compare(o1.getPosition(), o2.getPosition());

	private final int id;
	private final ApplicationContext context;
	private final ScoreViewContext viewContext;
	private final ScoreEditor scoreEditor;
	private final MusicFont musicFont;
	private final StaffGeometry geometry;
	private double x;
	private double y;
	private int width;
	private int height;
	private String name;
	private String label;
	private String labelAbbr;
	private String group;
	private StaffProperties properties;
	private Integer printBoundaryTop;
	private Integer printBoundaryBottom;
	private Lyrics lyrics;
	private Staff modelStaff;
	private int index;
	private boolean focused;

	private final List<MusicalElement> elements = new ArrayList<>();
	private final List<HairpinElement> hairpins = new ArrayList<>();
	private final Set<MusicalElement> playingElements = new HashSet<>();
	private StaffClefKeyCache clefKeyCache = null;

	private final AtomicBoolean layeringMode = new AtomicBoolean();
	private final AtomicBoolean mute = new AtomicBoolean();

	private final SelectionManager selection = new SelectionManager();

	/** Vertical override (pixels) for a single label centered on its group. */
	private Double labelYOverride;

	StaffEditor(final ApplicationContext context, final ScoreEditor scoreEditor) {
		this(context, scoreEditor, scoreEditor);
	}

	public StaffEditor(final ApplicationContext context, final ScoreViewContext viewContext) {
		this(context, viewContext, null);
	}

	private StaffEditor(final ApplicationContext context, final ScoreViewContext viewContext,
			final ScoreEditor scoreEditor) {
		id = ID_COUNT.incrementAndGet();
		this.viewContext = viewContext;
		this.scoreEditor = scoreEditor;
		this.context = context;

		musicFont = context.getMusicFont();
		geometry = new StaffGeometry(this);
	}

	public int getId() {
		return id;
	}

	public Staff getModelStaff() {
		return modelStaff;
	}

	public void setModelStaff(final Staff modelStaff) {
		this.modelStaff = modelStaff;
	}

	public int getElementsCount() {
		return elements.size();
	}

	public MusicalElement getElement(final int index) {
		return elements.get(index);
	}

	/**
	 * Model element backing a view-staff element index, or null for synthetic
	 * elements / closing bar. View indices are not model indices (start bar,
	 * closing bar, and multi-rest duplicate view elements).
	 */
	public VisibleElement modelElementAt(final int viewIndex) {
		if (viewIndex < 0 || viewIndex >= elements.size()) {
			return null;
		}
		final VisibleElement element = elements.get(viewIndex).getModelElement();
		return element != null && modelStaff != null && modelStaff.indexOf(element) >= 0 ? element : null;
	}

	/** Model insertion index corresponding to a view-staff insertion boundary. */
	int modelInsertionIndexForViewIndex(final int viewIndex) {
		if (modelStaff == null) {
			return 0;
		}
		int result = 0;
		VisibleElement previous = null;
		final int limit = Math.max(0, Math.min(viewIndex, elements.size()));
		for (int i = 0; i < limit; i++) {
			final VisibleElement element = elements.get(i).getModelElement();
			if (element == null || element == previous) {
				continue;
			}
			final int modelIndex = modelStaff.indexOf(element);
			if (modelIndex >= 0) {
				result = modelIndex + 1;
				previous = element;
			}
		}
		return result;
	}

	/**
	 * Find the view element backed by the given model element, skipping the
	 * synthetic start bar.
	 */
	MusicalElement findViewElement(final VisibleElement modelElement) {
		for (int i = 1; i < elements.size(); i++) {
			final MusicalElement element = elements.get(i);
			if (element.getModelElement() == modelElement) {
				return element;
			}
		}
		return null;
	}

	public void addElement(final MusicalElement element) {
		elements.add(element);
		element.setStaff(this);
		invalidateClefKeyCache();
		refresh();
	}

	public void removeElement(final MusicalElement element) {
		elements.remove(element);
		element.setStaff(null);
		invalidateClefKeyCache();
		refresh();
	}

	void setHairpins(final List<HairpinElement> hairpins) {
		this.hairpins.clear();
		this.hairpins.addAll(hairpins);
	}

	void rebuildHairpins() {
		setHairpins(HairpinPlanner.plan(this));
	}

	void rebuildSlurTies() {
		SlurTieLinker.relink(this);
	}

	void rebuildLyrics() {
		if (modelStaff == null) {
			return;
		}
		final Map<VisibleElement, List<LyricSyllable>> plan = LyricPlanner.plan(modelStaff);
		for (int i = 1; i < elements.size(); i++) {
			final MusicalElement element = elements.get(i);
			if (element instanceof final PositionedMusicalElement positioned) {
				positioned.setLyrics(plan.get(positioned.getModelElement()));
			}
		}
	}

	public List<HairpinElement> getHairpins() {
		return Collections.unmodifiableList(hairpins);
	}

	public void setProperties(final StaffProperties properties) {
		this.properties = properties;
		refresh();
	}

	StaffProperties getProperties() {
		return properties;
	}

	public void setLyrics(final Lyrics lyrics) {
		this.lyrics = lyrics;
	}

	public Lyrics getLyrics() {
		return lyrics;
	}

	private void refresh() {
		refresh(null);
	}

	void refresh(final Runnable run) {
		if (scoreEditor == null || scoreEditor.isRebuilding()) {
			return;
		}
		SwingUtilities.invokeLater(() -> {
			scoreEditor.computePreferredSize(run);
		});
	}

	public boolean isFocused() {
		return focused;
	}

	void setFocused(final boolean focused) {
		this.focused = focused;
		refreshToolBar();
	}

	public boolean isStaffVisible() {
		return properties == null || properties.isVisible();
	}

	public boolean isLayeredWithNext() {
		final boolean result;
		if (!viewContext.getPageSetup().isAllowLayering()) {
			result = false;
		} else if (isViewerMode() || layeringMode.get()) {
			result = properties.getWithNextStaff().isLayer();
		} else {
			result = false;
		}
		return result;
	}

	public boolean isBracketWithNext() {
		return properties.getWithNextStaff().isBracket();
	}

	public boolean isBraceWithNext() {
		return properties.getWithNextStaff().isBrace();
	}

	public boolean isConnectBarsWithNext() {
		return properties.getWithNextStaff().isConnectBars();
	}

	public boolean isLayerWithNext() {
		return properties.getWithNextStaff().isLayer();
	}

	public void setGroupIndent(final double groupIndent) {
		geometry.setGroupIndent(groupIndent);
	}

	public double getLeftMarginStart(final double zoom) {
		return geometry.getLeftMarginStart(zoom);
	}

	/**
	 * Y of the bottom staff line.
	 */
	public double getStaffBottomY() {
		return geometry.getStaffBottomY();
	}

	public double getStaffOriginY() {
		return geometry.getStaffOriginY();
	}

	public double getElementOriginY() {
		return geometry.getElementOriginY();
	}

	/**
	 * Y of the top staff line.
	 */
	public double getStaffTopY() {
		return geometry.getStaffTopY();
	}

	public int getLines() {
		return geometry.getLines();
	}

	public String getStaffGlyphName() {
		return geometry.getStaffGlyphName();
	}

	public double getStaffCenterY() {
		return geometry.getStaffCenterY();
	}

	/**
	 * Screen Y of a staff position using NWC's convention: position 0 is the line
	 * closest to the staff center (middle line for odd line counts, upper central
	 * line for even line counts).
	 */
	public double getStaffPositionY(final double position) {
		return geometry.getStaffPositionY(position);
	}

	public double getLyricsTopExtraHeight(final double zoom) {
		return geometry.getLyricsTopExtraHeight(zoom);
	}

	public double getLyricsBottomExtraHeight(final double zoom) {
		return geometry.getLyricsBottomExtraHeight(zoom);
	}

	/**
	 * This staff's barlines, in drawing order.
	 */
	public List<BarElement> getBars() {
		final List<BarElement> result = new ArrayList<>();
		for (final MusicalElement element : elements) {
			for (final MusicalEvent e : element.getElementsToDraw()) {
				if (e instanceof final BarElement bar) {
					result.add(bar);
				}
			}
		}
		return result;
	}

	public ScoreEditor getScoreEditor() {
		return scoreEditor;
	}

	public ScoreViewContext getViewContext() {
		return viewContext;
	}

	public ApplicationContext getApplicationContext() {
		return context;
	}

	public boolean isViewerMode() {
		return viewContext.isViewerMode();
	}

	void drawBackground(final Graphics g, final boolean fill) {
		if (!isStaffVisible()) {
			return;
		}
		final Graphics2D g2 = (Graphics2D) g.create();
		final int fillWidth = Math.max(width, scoreEditor.getWidth() - (int) (x + .5));

		if (focused && !isViewerMode()) {
			if (fill) {
				g2.setColor(ThemeColor.EDITOR_ACTIVE_BACKGROUND.getColor());
				EditorUtils.fillBackground(g2, (int) (x + .5), (int) (y + .5), fillWidth, height);
			}
			g2.setColor(ThemeColor.STAFF_LABEL_PANEL.getColor());
			EditorUtils.drawPixelAlignedOutline(g2, (int) (x + .5), (int) (y + .5), fillWidth + 1, height - 1);
			final double zoom = viewContext.getZoom();
			g2.fillRect((int) (x + .5), (int) (y + .5), (int) (4 * zoom / ScoreEditor.DEFAULT_ZOOM + .5), height - 1);
		} else if (fill) {
			g2.setColor(ThemeColor.EDITOR_INACTIVE_BACKGROUND.getColor());
			EditorUtils.fillBackground(g2, (int) (x + .5), (int) (y + .5), fillWidth, height);
		}

		g2.dispose();
	}

	public void invalidateClefKeyCache() {
		clefKeyCache = null;
	}

	StaffClefKeyCache.CurrentClefKey currentClefKeyAt(final double viewX) {
		if (clefKeyCache == null) {
			clefKeyCache = StaffClefKeyCache.build(elements);
		}
		return clefKeyCache.lookupClefKey(viewX - x);
	}

	/**
	 * Compute the reminder strip width for this staff at the given viewX.
	 *
	 * @param viewX viewport left (component space)
	 * @param zoom  current zoom
	 * @return total strip width (pixels) for this staff
	 */
	double reminderWidthAt(final double viewX, final double zoom) {
		final StaffClefKeyCache.CurrentClefKey current = currentClefKeyAt(viewX);
		final double inset = LEFT_MARGIN_FACTOR * zoom;
		final double gap = zoom / 10;
		final double clefW = current.clef() != null ? current.clef().getFullSizeWidth(zoom) : 0;
		final double keyW = current.key() != null ? current.key().getReminderWidth(zoom) : 0;
		return PlayHighlight.reminderStripWidth(inset, clefW, keyW, gap);
	}

	/**
	 * Vertical paint extent of this staff in component coordinates: the staff
	 * band plus any element/hairpin draw extent that reaches outside it.
	 */
	public double[] getVerticalPaintBounds() {
		final boolean viewerMode = isViewerMode();
		final double zoom = viewContext.getZoom();
		double top = y;
		double bottom = y + height;
		final double ey = geometry.getElementOriginY();
		for (final MusicalElement element : elements) {
			for (final MusicalEvent event : element.getElementsToDraw()) {
				if (event instanceof final MusicalElement me && me.isVisible(viewerMode)) {
					final double[] extent = me.getVerticalDrawExtent(viewerMode, zoom);
					top = Math.min(top, ey + extent[0]);
					bottom = Math.max(bottom, ey + extent[1]);
				}
			}
		}
		for (final HairpinElement hairpin : hairpins) {
			final double[] extent = hairpin.getVerticalDrawExtent(zoom);
			top = Math.min(top, ey + extent[0]);
			bottom = Math.max(bottom, ey + extent[1]);
		}
		return new double[] { top, bottom };
	}

	public void drawContent(final Graphics g, final ScoreDrawContext sdc) {
		if (!isStaffVisible()) {
			return;
		}
		final Graphics2D g2 = (Graphics2D) g.create();
		final Rectangle clip = g2.getClipBounds();
		final boolean viewerMode = isViewerMode();

		final Color g2Color = getColor();

		final double zoom = viewContext.getZoom();
		final float strokeWidth = (float) (zoom / 33.0);
		final Stroke stroke = new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1.0f);
		g2.setStroke(stroke);

		final double staffOriginY = geometry.getStaffOriginY();
		final double ey = geometry.getElementOriginY();
		g2.setColor(g2Color);

		geometry.drawStaff(g2, zoom, staffOriginY, clip);

		final double sx = x;
		if (!viewContext.isPrintMode() && hasSelection()) {
			final int selFrom = Math.min(selection.getAnchor(), selection.getEnd());
			final int selTo = Math.max(selection.getAnchor(), selection.getEnd());
			final Rectangle band = selectionBandRect(selFrom, selTo);
			if (band != null && (clip == null || band.x < clip.x + clip.width && band.x + band.width > clip.x)) {
				g2.setColor(viewContext.getSelectionColor());
				g2.fillRect(band.x, band.y, band.width, band.height);
				g2.setColor(g2Color);
			}
		}
		for (final MusicalElement element : elements) {
			for (final MusicalEvent e : element.getElementsToDraw()) {
				if (e instanceof final MusicalElement elt) {
					final double ex = sx + elt.getPosition();
					final double spanX0 = ex;
					final double spanX1 = ex + elt.getDrawMaxX(viewerMode, zoom) - elt.getPosition();
					final double[] groupSpan = PlayHighlight.cullingGroupSpan(elt, viewerMode, zoom);

					if (!PlayHighlight.elementNeeded(spanX0, spanX1, groupSpan[0], groupSpan[1], clip)) {
						if (PlayHighlight.canBreak(spanX0, groupSpan[0], clip)) {
							break;
						}
						continue;
					}
					if (clip != null) {
						final double[] extent = elt.getVerticalDrawExtent(viewerMode, zoom);
						final double top = ey + extent[0];
						final double bottom = ey + extent[1];
						if (bottom < clip.y || top > clip.y + clip.height) {
							continue;
						}
					}

					g2.setColor(g2Color);
					elt.draw(g2, ex, ey, viewerMode, zoom, sdc);
				} else {
					// ignored
				}
			}
		}
		for (final HairpinElement hairpin : hairpins) {
			final double x0 = sx + hairpin.getSpanX0(zoom);
			final double x1 = sx + hairpin.getSpanX1(zoom);
			if (clip != null) {
				final double[] extent = hairpin.getVerticalDrawExtent(zoom);
				if (ey + extent[1] < clip.y || ey + extent[0] > clip.y + clip.height) {
					continue;
				}
			}
			if (clip == null || x1 >= clip.x && x0 <= clip.x + clip.width) {
				g2.setColor(g2Color);
				hairpin.draw(g2, sx, ey, zoom);
			}
		}
		drawLyrics(g2, sx, zoom, clip);

		g2.dispose();
	}

	private void drawLyrics(final Graphics2D g2, final double sx, final double zoom, final Rectangle clip) {
		if (lyrics == null || lyrics.getLyricsCount() == 0) {
			return;
		}
		final Font font = viewContext.getScoreFonts().getFont(FontStyle.STAFF_LYRIC, 1.0, zoom);
		final FontMetrics metrics = g2.getFontMetrics(font);
		final double lineHeight = metrics.getAscent() + metrics.getDescent() + zoom * 0.15;
		final double gap = zoom * 0.2;
		final double hyphenGap = zoom * 0.05;
		final double offset = -EditorUtils.getPosition(lyrics.getOffset(), musicFont, zoom);
		final boolean top = lyrics.getPlacement() == LyricsPlacement.TOP;
		final boolean startAlignment = lyrics.getAlignment() == LyricsAlignment.START;
		final boolean declaredBoundaries = getBoundaryTop() != 0 || getBoundaryBottom() != 0;
		final double boundaryTop;
		final double boundaryBottom;
		if (declaredBoundaries) {
			boundaryTop = y + getLyricsTopExtraHeight(zoom);
			boundaryBottom = y + height - getLyricsBottomExtraHeight(zoom);
		} else {
			boundaryTop = getStaffTopY();
			boundaryBottom = getStaffBottomY();
		}
		record Draw(String text, double x, double baseline, boolean hyphenAfter, int line) {
		}
		final List<Draw> draws = new ArrayList<>();
		g2.setFont(font);
		g2.setColor(getColor());
		for (final MusicalElement element : elements) {
			if (!(element instanceof final PositionedMusicalElement positioned)) {
				continue;
			}
			for (final LyricSyllable syllable : positioned.getLyrics()) {
				if (syllable.skip() || syllable.text().isBlank()) {
					continue;
				}
				final double anchorX = sx + positioned.getPosition();
				final double centerX = anchorX + positioned.getNotationWidth(isViewerMode(), zoom) / 2.0;
				final double textWidth = metrics.stringWidth(syllable.text());
				final double x = startAlignment ? anchorX : centerX - textWidth / 2.0;
				final double baseline;
				if (declaredBoundaries) {
					baseline = top
							? boundaryTop - offset - syllable.line() * lineHeight
							: boundaryBottom + offset + syllable.line() * lineHeight;
				} else {
					baseline = top
							? boundaryTop - offset - metrics.getDescent() - gap - syllable.line() * lineHeight
							: boundaryBottom + offset + metrics.getAscent() + gap + syllable.line() * lineHeight;
				}
				if (clip == null || x + textWidth >= clip.x && x <= clip.x + clip.width) {
					draws.add(new Draw(syllable.text(), x, baseline, syllable.hyphenAfter(), syllable.line()));
				}
			}
		}
		for (int i = 0; i < draws.size(); i++) {
			final Draw draw = draws.get(i);
			final double textWidth = metrics.stringWidth(draw.text());
			g2.drawString(draw.text(), (float) (draw.x() + .5), (float) (draw.baseline() + .5));
			if (draw.hyphenAfter()) {
				final double currentRight = draw.x() + textWidth;
				double nextLeft = currentRight + zoom * 0.4;
				for (int j = i + 1; j < draws.size(); j++) {
					final Draw candidate = draws.get(j);
					if (candidate.line() == draw.line() && candidate.x() > draw.x()) {
						nextLeft = candidate.x();
						break;
					}
				}
				final double hyphenWidth = metrics.stringWidth("-");
				final double hyphenX = Math.max(currentRight + hyphenGap,
						currentRight + (nextLeft - currentRight - hyphenWidth) / 2.0);
				g2.drawString("-", (float) (hyphenX + .5), (float) (draw.baseline() + .5));
			}
		}
	}

	void drawReminderOverlay(final Graphics g, final double viewX, final double zoom) {
		if (!isStaffVisible()) {
			return;
		}
		final StaffClefKeyCache.CurrentClefKey current = currentClefKeyAt(viewX);
		final ClefElement clef = current.clef();
		final KeySignatureElement key = current.key();
		final boolean clefOffscreen = clef != null && PlayHighlight.glyphOffscreenLeft(x + clef.getPosition(),
				clef.getPreferredWidth(isViewerMode(), zoom), viewX);
		final boolean keyOffscreen = key != null && PlayHighlight.glyphOffscreenLeft(x + key.getPosition(),
				key.getPreferredWidth(isViewerMode(), zoom), viewX);
		if (!PlayHighlight.shouldShowReminder(clefOffscreen, keyOffscreen)) {
			return;
		}

		final Graphics2D g2 = (Graphics2D) g.create();
		try {
			final double ey = geometry.getElementOriginY();
			g2.setColor(getColor());
			g2.setComposite(AlphaComposite.SrcOver.derive(REMINDER_ALPHA));

			final double gap = zoom / 10;
			double dx = viewX + LEFT_MARGIN_FACTOR * zoom;
			if (clefOffscreen) {
				clef.drawReminder(g2, dx, ey, zoom);
				dx += clef.getFullSizeWidth(zoom) + gap;
			}
			if (keyOffscreen) {
				key.drawReminder(g2, dx, ey, zoom);
			}
		} finally {
			g2.dispose();
		}
	}

	public Color getColor() {
		final String colorName = properties != null ? properties.getColor() : null;
		final Color explicit = viewContext.resolveElementColor(colorName);
		if (explicit != null) {
			return explicit;
		}
		return viewContext.getDefaultStaffColor(focused);
	}

	public double getX() {
		return x;
	}

	public void setX(final double x) {
		this.x = x;
	}

	public double getY() {
		return y;
	}

	public void setY(final double y) {
		this.y = y;
	}

	public int getWidth() {
		return width;
	}

	public void setWidth(final int width) {
		this.width = width;
	}

	public int getHeight() {
		return height;
	}

	public void setHeight(final int height) {
		this.height = height;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public String getLabel() {
		return label;
	}

	public void setLabel(final String label) {
		this.label = label;
	}

	public String getLabelAbbr() {
		return labelAbbr;
	}

	public void setLabelAddr(final String labelAbbr) {
		this.labelAbbr = labelAbbr;
	}

	public String getGroup() {
		return group;
	}

	public void setGroup(final String group) {
		this.group = group;
	}

	public int getBoundaryTop() {
		return printBoundaryTop != null ? printBoundaryTop
				: properties != null ? properties.getBoundaryTop() : 0;
	}

	public int getBoundaryBottom() {
		return printBoundaryBottom != null ? printBoundaryBottom
				: properties != null ? properties.getBoundaryBottom() : 0;
	}

	public void setPrintBoundary(final int boundaryTop, final int boundaryBottom) {
		printBoundaryTop = boundaryTop;
		printBoundaryBottom = boundaryBottom;
	}

	public MusicFont getMusicFont() {
		return musicFont;
	}

	public double getClosestPosition(final double position) {
		final double result;
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, position);
		final int index = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		if (index >= 0) {
			result = position;
		} else {
			final int insertIndex = -index - 1;
			if (insertIndex == 0) {
				result = elements.get(insertIndex).getPosition();
			} else {
				final double p1 = elements.get(insertIndex - 1).getPosition();
				final double p2 = insertIndex < elements.size() ? elements.get(insertIndex).getPosition()
						: p1 + elements.get(insertIndex - 1).getWidth();
				if (position - p1 <= p2 - position) {
					result = p1;
				} else {
					result = p2;
				}
			}
		}
		return result;
	}

	double getCursorDisplayPosition(final double position, final double zoom) {
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, position);
		final int index = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		final int insertionIndex = index >= 0 ? index : -index - 1;
		if (insertionIndex == 0) {
			return elements.get(0).getPosition();
		}
		return cursorRightEdge(elements.get(insertionIndex - 1), zoom);
	}

	private double cursorRightEdge(final MusicalElement element, final double zoom) {
		return element instanceof final PositionedMusicalElement note ? note.getCursorRightEdge(zoom)
				: element.getPosition() + element.getPreferredWidth(false, zoom);
	}

	double getClosestCursorPosition(final double position, final double zoom) {
		double result = elements.get(0).getPosition();
		double distance = Math.abs(position - getCursorDisplayPosition(result, zoom));
		for (int index = 1; index < elements.size(); index++) {
			final double candidate = elements.get(index).getPosition();
			final double candidateDistance = Math.abs(position - cursorRightEdge(elements.get(index - 1), zoom));
			if (candidateDistance < distance) {
				result = candidate;
				distance = candidateDistance;
			}
		}
		final double last = getNextPosition(elements.get(elements.size() - 1).getPosition());
		final double lastDistance = Math.abs(position - getCursorDisplayPosition(last, zoom));
		return lastDistance < distance ? last : result;
	}

	public double getNextPosition(final double position) {
		final double result;
		final double closestPosition = getClosestPosition(position);
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, closestPosition);
		final int index = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		if (index < 0) {
			final int insertIndex = -index - 1;
			if (insertIndex == 0) {
				result = elements.get(0).getPosition();
			} else {
				assert insertIndex == elements.size();
				result = closestPosition;
			}
		} else if (index < elements.size() - 1) {
			result = elements.get(index + 1).getPosition();
		} else {
			assert index == elements.size() - 1;
			assert closestPosition == elements.get(index).getPosition();
			result = closestPosition + elements.get(index).getWidth();
		}
		return result;
	}

	public double getPreviousPosition(final double position) {
		final double result;
		final double closestPosition = getClosestPosition(position);
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, closestPosition);
		final int index = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		if (index < 0) {
			final int insertIndex = -index - 1;
			if (insertIndex == 0) {
				result = elements.get(0).getPosition();
			} else {
				assert insertIndex == elements.size();
				result = elements.get(insertIndex - 1).getPosition();
			}
		} else if (index > 0) {
			result = elements.get(index - 1).getPosition();
		} else {
			result = elements.get(0).getPosition();
		}
		return result;
	}

	/**
	 * The cursor x to jump to for Ctrl+Right: the start of the next measure (or the
	 * staff end when there is none further right).
	 */
	public double getNextBarPosition(final double position) {
		for (final BarElement bar : getBars()) {
			if (bar.getPosition() > position) {
				return getNextPosition(bar.getPosition());
			}
		}
		return getEndPosition();
	}

	/**
	 * The cursor x to jump to for Ctrl+Left. Matches NWC: it moves to the start of
	 * the current measure, except when the cursor is already at that start, in
	 * which case it moves one full measure back.
	 */
	public double getPreviousBarPosition(final double position) {
		double startBarPosition = -1;
		for (final BarElement bar : getBars()) {
			if (bar.getPosition() < position) {
				startBarPosition = bar.getPosition();
			}
		}
		if (startBarPosition < 0) {
			return getStartPosition();
		}
		final double currentBarStart = getNextPosition(startBarPosition);
		if (position <= currentBarStart) {
			// already at the start of the current measure: step one measure back
			double prevBarPosition = -1;
			for (final BarElement bar : getBars()) {
				if (bar.getPosition() < startBarPosition) {
					prevBarPosition = bar.getPosition();
				}
			}
			return prevBarPosition < 0 ? getStartPosition() : getNextPosition(prevBarPosition);
		}
		return currentBarStart;
	}

	/**
	 * The score tick at the cursor insertion slot for the given staff-local x. This
	 * is the start time of the element immediately to the right of the insertion
	 * point, or the staff end when the cursor is after the last element.
	 */
	long getInsertionStartTime(final double position) {
		if (elements.isEmpty()) {
			return 0;
		}
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, position);
		final int rawIndex = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		final int insertIndex = rawIndex >= 0 ? rawIndex : -rawIndex - 1;
		if (insertIndex >= elements.size()) {
			return getEndTick();
		}
		return Math.max(0, elements.get(insertIndex).getStartTime());
	}

	/**
	 * Measure-start ticks, including the start of the staff and each measure bar,
	 * excluding the closing bar.
	 */
	List<Long> getMeasureStartTicks() {
		final List<Long> result = new ArrayList<>();
		final Bar closingBar = modelStaff == null ? null : modelStaff.getClosingBar();
		for (final BarElement bar : getBars()) {
			if (bar.getModelElement() == closingBar) {
				continue;
			}
			final long tick = Math.max(0, bar.getStartTime());
			if (result.isEmpty() || result.get(result.size() - 1) != tick) {
				result.add(tick);
			}
		}
		if (result.isEmpty()) {
			result.add(0L);
		}
		return result;
	}

	/** The cursor x of the very start of the staff (Home). */
	public double getStartPosition() {
		return elements.isEmpty() ? 0 : elements.get(0).getPosition();
	}

	/** The cursor x of the very end of the staff (End). */
	public double getEndPosition() {
		return elements.isEmpty() ? 0 : elements.get(elements.size() - 1).getPosition();
	}

	@Override
	public String toString() {
		return "StaffEditor [id=" + id + ", name=" + name + ", x=" + x + ", y=" + y + ", width=" + width + ", height="
				+ height + ", focused=" + focused + ", elements=" + elements + "]";
	}

	boolean refreshFromToolBar() {
		final ToolBarActions toolBarActions = context.getToolBarActions();
		boolean changed = false;
		final boolean tbLayeringMode = toolBarActions.isLayeringMode();
		if (layeringMode.get() != tbLayeringMode) {
			layeringMode.set(tbLayeringMode);
			changed = true;
		}
		if (focused) {
			final boolean tbMuteStaff = toolBarActions.isMuteStaff();
			if (mute.get() != tbMuteStaff) {
				mute.set(tbMuteStaff);
				changed = true;
			}
		}
		return changed;
	}

	void refreshToolBar() {
		final ToolBarActions toolBarActions = context.getToolBarActions();
		toolBarActions.setMuteStaff(mute.get());
		layeringMode.set(toolBarActions.isLayeringMode());
	}

	public int getIndex() {
		return index;
	}

	public void setIndex(final int index) {
		this.index = index;
	}

	void playingAt(final long time) {
		// TODO optimize: no need to look at elements before time
		for (final MusicalElement element : elements) {
			if (element.playAt(time)) {
				playingElements.add(element);
			} else {
				playingElements.remove(element);
			}
		}
	}

	/**
	 * EDT-only: apply playAt for one timestamp, return dirty rect or null. Also
	 * collect starts into the provided list for auto-scroll decision.
	 */
	Rectangle applyPlayingAt(final long time, final List<PlayStart> started) {
		final double zoom = viewContext.getZoom();
		final double pad = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		Rectangle result = null;

		for (final MusicalElement element : elements) {
			if (element.isTimeless()) {
				continue;
			}
			final boolean was = playingElements.contains(element);
			final boolean now = element.playAt(time);
			if (was == now) {
				continue;
			}
			if (now) {
				playingElements.add(element);
			} else {
				playingElements.remove(element);
			}

			// Build dirty rect for this flipped element
			final double[] span = PlayHighlight.elementOrGroupSpan(element, isViewerMode(), zoom);
			final double[] vb = elementVerticalBounds(element, zoom);
			final Rectangle dirty = PlayHighlight.dirtyRectBounds(x + span[0], x + span[1], vb[0], vb[1], pad);
			result = PlayHighlight.union(result, dirty);

			// Collect starts for auto-scroll
			if (now && element.isVisible()) {
				started.add(new PlayStart(x + element.getPosition(), element.getDuration()));
			}
		}
		return result;
	}

	private double[] elementVerticalBounds(final MusicalElement element, final double zoom) {
		final double[] extent = element.getVerticalDrawExtent(isViewerMode(), zoom);
		final double ey = geometry.getElementOriginY();
		return new double[] { Math.min(y, ey + extent[0]), Math.max(y + height, ey + extent[1]) };
	}

	/**
	 * EDT-only: apply playAt for one timestamp, return dirty rect or null.
	 * Convenience overload for callers that don't need starts collection.
	 */
	Rectangle applyPlayingAt(final long time) {
		return applyPlayingAt(time, null);
	}

	/**
	 * EDT-only: return dirty rect covering all currently playing elements, then
	 * clear.
	 */
	Rectangle stopPlaying() {
		final double zoom = viewContext.getZoom();
		final double pad = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		Rectangle result = null;

		for (final MusicalElement element : playingElements) {
			final double[] span = PlayHighlight.elementOrGroupSpan(element, isViewerMode(), zoom);
			final double[] vb = elementVerticalBounds(element, zoom);
			final Rectangle dirty = PlayHighlight.dirtyRectBounds(x + span[0], x + span[1], vb[0], vb[1], pad);
			result = PlayHighlight.union(result, dirty);
			element.stopPlaying();
		}
		playingElements.clear();
		return result;
	}

	public double getLabelY() {
		if (labelYOverride != null) {
			return labelYOverride;
		}
		return getY() + getHeight() / 2.0;
	}

	public void setLabelYOverride(final Double labelYOverride) {
		this.labelYOverride = labelYOverride;
	}

	UndoableEdit enterNote(final Cursor cursor, final NoteDuration duration, final Accidental accidental,
			final double zoom) {
		return enterNote(cursor, duration, accidental, false, zoom);
	}

	UndoableEdit enterNote(final Cursor cursor, final NoteDuration duration, final Accidental accidental,
			final boolean courtesy, final double zoom) {
		clearSelection();
		final EditAddNote result = new EditAddNote(this, cursor, duration, accidental, courtesy, zoom);
		result.execute(); // calls insertNewNote() below
		return result;
	}

	UndoableEdit enterChord(final Cursor cursor, final Accidental accidental, final double zoom) {
		return enterChord(cursor, accidental, false, zoom, false, false);
	}

	UndoableEdit enterChord(final Cursor cursor, final Accidental accidental, final double zoom, final boolean slur,
			final boolean tie) {
		return enterChord(cursor, accidental, false, zoom, slur, tie);
	}

	UndoableEdit enterChord(final Cursor cursor, final Accidental accidental, final boolean courtesy,
			final double zoom, final boolean slur, final boolean tie) {
		return enterChord(cursor, accidental, courtesy, zoom, slur, tie, StemDirection.AUTO, null);
	}

	UndoableEdit enterChord(final Cursor cursor, final Accidental accidental, final boolean courtesy,
			final double zoom, final boolean slur, final boolean tie, final StemDirection entryStemDirection) {
		return enterChord(cursor, accidental, courtesy, zoom, slur, tie, entryStemDirection, null);
	}

	UndoableEdit enterChord(final Cursor cursor, final Accidental accidental, final boolean courtesy,
			final double zoom, final boolean slur, final boolean tie, final StemDirection entryStemDirection,
			final NoteDuration entryDuration) {
		clearSelection();
		final ChordContext ctx = chordContext(cursor);
		if (ctx == null || ctx.chord.hasNoteHeadAt(cursor.getPos())) {
			return null;
		}
		if (ctx.chord.getModelElement() instanceof final SoundingElement existingSounding) {
			boolean secondary = entryDuration != null && existingSounding.getDuration() != null
					&& entryDuration != existingSounding.getDuration().getDuration();
			if (!secondary && entryStemDirection != null && entryStemDirection != StemDirection.AUTO) {
				final NoteHeadItem primaryHead = ctx.chord.getNoteHeads().get(0);
				final StemPosition primarySide = primaryStemPosition(existingSounding, primaryHead);
				final StemPosition requestedSide = entryStemDirection == StemDirection.UP ? StemPosition.RIGHT
						: StemPosition.LEFT;
				secondary = requestedSide != primarySide;
			}
			if (secondary) {
				return enterSecondaryChord(cursor, accidental, courtesy, zoom, entryStemDirection, entryDuration);
			}
		}
		if (slur || tie) {
			final int modelIndex = modelStaff == null ? -1 : modelStaff.indexOf(ctx.chord.getModelElement());
			if (modelIndex < 0 || modelIndex >= modelStaff.getElementsCount()) {
				return null;
			}
			final VisibleElement modelElement = modelStaff.getElement(modelIndex);
			if (!(modelElement instanceof Note) && !(modelElement instanceof Chord)) {
				return null;
			}
			final EditAddArticulatedChordNote result = new EditAddArticulatedChordNote(scoreEditor, this, cursor, zoom,
					modelStaff, modelIndex, modelElement, cursor.getPos(), accidental, courtesy, slur, tie,
					ctx.successor);
			result.execute();
			return result;
		}
		final NoteHeadItem existing = ctx.chord.getNoteHeads().get(0);
		final NoteHeadItem noteHead = new NoteHeadItem(musicFont,
				NoteHeadSpec.builder()
					.position(cursor.getPos())
					.duration(copyDuration(ctx.chord))
					.accidental(AccidentalMark.of(accidental, courtesy))
					.noteheadShape(scoreEditor.getEntryNoteheadShape())
					.stemDirection(existing.getStemDirection())
					.build());
		final EditAddChordNote result = new EditAddChordNote(this, cursor, zoom, ctx.chord, ctx.successor, noteHead,
				courtesy);
		result.execute();
		return result;
	}

	UndoableEdit enterSecondaryChord(final Cursor cursor, final Accidental accidental, final boolean courtesy,
			final double zoom) {
		return enterSecondaryChord(cursor, accidental, courtesy, zoom, StemDirection.AUTO, null);
	}

	UndoableEdit enterSecondaryChord(final Cursor cursor, final Accidental accidental, final boolean courtesy,
			final double zoom, final StemDirection requestedDirection) {
		return enterSecondaryChord(cursor, accidental, courtesy, zoom, requestedDirection, null);
	}

	UndoableEdit enterSecondaryChord(final Cursor cursor, final Accidental accidental, final boolean courtesy,
			final double zoom, final StemDirection requestedDirection, final NoteDuration requestedDuration) {
		clearSelection();
		final ChordContext ctx = chordContext(cursor);
		if (ctx == null || ctx.chord.hasNoteHeadAt(cursor.getPos())) {
			return null;
		}
		if (!(ctx.chord.getModelElement() instanceof final SoundingElement existingSounding)) {
			return null;
		}
		final NoteHeadItem primaryHead = ctx.chord.getNoteHeads().get(0);
		final StemPosition primarySide;
		if ((requestedDirection == null || requestedDirection == StemDirection.AUTO)
				&& ctx.chord.getModelElement() instanceof final SoundingElement existingVoice) {
			primarySide = primaryIsUpper(existingVoice, cursor.getPos()) ? StemPosition.RIGHT : StemPosition.LEFT;
		} else {
			primarySide = primaryStemPosition(existingSounding, primaryHead);
		}
		final StemPosition requestedSide = requestedDirection == StemDirection.UP ? StemPosition.RIGHT
				: requestedDirection == StemDirection.DOWN ? StemPosition.LEFT : null;
		final StemPosition secondarySide = requestedSide == null || requestedSide == primarySide
				? (primarySide == StemPosition.RIGHT ? StemPosition.LEFT : StemPosition.RIGHT)
				: requestedSide;
		final StemDirection secondaryDirection;
		if (requestedSide == null || requestedSide == primarySide) {
			secondaryDirection = switch (existingSounding.getStemDirection()) {
			case UP -> StemDirection.DOWN;
			case DOWN -> StemDirection.UP;
			case AUTO -> StemDirection.AUTO;
			};
		} else {
			secondaryDirection = requestedDirection;
		}
		final Duration duration = requestedDuration != null ? durationOf(requestedDuration)
				: copySecondaryDuration(ctx.chord, existingSounding);
		final NoteHeadItem noteHead = new NoteHeadItem(musicFont,
				NoteHeadSpec.builder()
					.position(cursor.getPos())
					.duration(duration)
					.accidental(AccidentalMark.of(accidental, courtesy))
					.noteheadShape(scoreEditor.getEntryNoteheadShape())
					.stemDirection(secondaryDirection)
					.stemPosition(secondarySide)
					.build());
		final Staff modelStaff = getModelStaff();
		final int modelIndex = modelStaff == null ? -1 : modelStaff.indexOf(ctx.chord.getModelElement());
		final VisibleElement modelElement = modelIndex >= 0 && modelIndex < modelStaff.getElementsCount()
				? modelStaff.getElement(modelIndex)
				: ctx.chord.getModelElement();
		if (!(modelElement instanceof Chord) && !(modelElement instanceof Note)) {
			return null;
		}
		final EditAddSecondaryChordNote result = new EditAddSecondaryChordNote(this, cursor, zoom, ctx.chord,
				ctx.successor, noteHead, courtesy, primarySide, modelStaff, modelIndex, modelElement);
		result.execute();
		return result;
	}

	private static boolean primaryIsUpper(final SoundingElement model, final float newSecondaryPosition) {
		float primaryTop = -Float.MAX_VALUE;
		for (int i = 0; i < model.getPositionCount(); i++) {
			primaryTop = Math.max(primaryTop, model.getPosition(i));
		}
		float secondaryTop = newSecondaryPosition;
		if (model instanceof final Chord chord) {
			for (int i = 0; i < chord.getPosition2Count(); i++) {
				secondaryTop = Math.max(secondaryTop, chord.getPosition2(i));
			}
		}
		return primaryTop >= secondaryTop;
	}

	private static StemPosition primaryStemPosition(final SoundingElement model, final NoteHeadItem primaryHead) {
		if (primaryHead.getStemPosition() != null) {
			return primaryHead.getStemPosition();
		}
		return switch (model.getStemDirection()) {
		case UP -> StemPosition.RIGHT;
		case DOWN -> StemPosition.LEFT;
		case AUTO -> {
			float furthest = 0;
			for (int i = 0; i < model.getPositionCount(); i++) {
				final float position = model.getPosition(i);
				if (Math.abs(position) > Math.abs(furthest)) {
					furthest = position;
				}
			}
			yield furthest < 0 ? StemPosition.RIGHT : StemPosition.LEFT;
		}
		};
	}

	private Duration copySecondaryDuration(final PositionedMusicalElement chord, final SoundingElement model) {
		final int primaryCount = model.getPositionCount();
		final List<NoteHeadItem> heads = chord.getNoteHeads();
		final Duration source = primaryCount < heads.size() ? heads.get(primaryCount).getItemDuration()
				: heads.get(0).getItemDuration();
		return copyDuration(source);
	}

	UndoableEdit removeChordNote(final Cursor cursor, final double zoom) {
		clearSelection();
		final ChordContext ctx = chordContext(cursor);
		if (ctx == null || ctx.chord.getNoteHeads().size() <= 1) {
			return null;
		}
		final NoteHeadItem noteHead = ctx.chord.getNoteHeadAt(cursor.getPos());
		if (noteHead == null) {
			return null;
		}
		final int index = ctx.chord.getNoteHeads().indexOf(noteHead);
		final EditRemoveChordNote result = new EditRemoveChordNote(this, cursor, zoom, ctx.chord, ctx.successor,
				noteHead, index);
		result.execute();
		return result;
	}

	/**
	 * The chord to the left of the cursor together with the element immediately to
	 * its right (the cursor's successor), used to keep the cursor anchored after an
	 * edit.
	 */
	private record ChordContext(PositionedMusicalElement chord, MusicalElement successor) {
	}

	/**
	 * The note/chord element immediately to the left of the cursor, or
	 * {@code null} if there is none or it is not a chord (e.g. a rest, barline or
	 * clef).
	 */
	private ChordContext chordContext(final Cursor cursor) {
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, cursor.getPosition());
		final int rawIndex = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		final int insertIndex = rawIndex >= 0 ? rawIndex : -rawIndex - 1;
		final int index = insertIndex - 1;
		if (index < 0) {
			return null;
		}
		final MusicalElement element = elements.get(index);
		if (!(element instanceof final PositionedMusicalElement chord) || chord.isRest()
				|| chord.getNoteHeads().isEmpty()) {
			return null;
		}
		final MusicalElement successor = index + 1 < elements.size() ? elements.get(index + 1) : null;
		return new ChordContext(chord, successor);
	}

	/**
	 * A fresh copy of the chord's duration (note value + dots + tuplet), so the new
	 * notehead shares the chord's duration but not its mutable {@code Duration}
	 * reference.
	 */
	private Duration copyDuration(final PositionedMusicalElement chord) {
		return copyDuration(chord.getNoteHeads().get(0).getItemDuration());
	}

	private static Duration durationOf(final NoteDuration noteDuration) {
		final Duration duration = new Duration();
		duration.setDuration(noteDuration);
		return duration;
	}

	private static Duration copyDuration(final Duration source) {
		final Duration copy = new Duration();
		copy.setDuration(source.getDuration());
		copy.setDotted(source.getDotted());
		copy.setTupletDivisor(source.getTupletDivisor());
		copy.setTupletTime(source.getTupletTime());
		copy.setTupletPosition(source.getTupletPosition());
		return copy;
	}

	PositionedMusicalElement insertNewNote(final float pos, final double position, final NoteDuration noteDuration,
			final Accidental accidental) {
		return insertNewNote(pos, position, noteDuration, accidental, false);
	}

	PositionedMusicalElement insertNewNote(final float pos, final double position, final NoteDuration noteDuration,
			final Accidental accidental, final boolean courtesy) {
		clearSelection();
		// 1. move all next elements to new positions
		final int insertIndex = findInsertionIndex(position);

		// The new note takes the start time of the element currently at the
		// insertion slot (appending at the end otherwise), and every later element
		// is shifted to make room.
		final long tick = insertIndex < elements.size() ? elements.get(insertIndex).getStartTime() : getEndTick();
		for (int i = insertIndex; i < elements.size(); i++) {
			elements.get(i).setStartTime(elements.get(i).getStartTime() + noteDuration.tick);
		}

		// 2. insert the new note
		final PositionedMusicalElement newNote = new PositionedMusicalElement(tick, musicFont,
				new ElementStyle(null, null, true), PositionedMusicalElement.LayoutSpec.DEFAULT);
		final Duration duration = new Duration();
		duration.setDuration(noteDuration);
		final NoteHeadItem noteHeadItem = new NoteHeadItem(musicFont,
				NoteHeadSpec.builder()
					.position(pos)
					.duration(duration)
					.accidental(AccidentalMark.of(accidental, courtesy))
					.noteheadShape(scoreEditor.getEntryNoteheadShape())
					.build());
		newNote.addItem(noteHeadItem);
		elements.add(insertIndex, newNote);

		newNote.setStaff(this);
		invalidateClefKeyCache();

		return newNote;
	}

	PositionedMusicalElement insertNewRest(final Rest rest, final double position) {
		clearSelection();
		final int insertIndex = findInsertionIndex(position);
		final long tick = insertIndex < elements.size() ? elements.get(insertIndex).getStartTime() : getEndTick();
		final PositionedMusicalElement newRest = new PositionedMusicalElement(tick, musicFont,
				ElementStyle.of(rest), PositionedMusicalElement.LayoutSpec.DEFAULT);
		newRest.setModelElement(rest);
		newRest.addItem(new RestItem(musicFont, rest.getPosition(0), rest.getDuration(), null));
		final long restDuration = newRest.getDuration();
		for (int i = insertIndex; i < elements.size(); i++) {
			elements.get(i).setStartTime(elements.get(i).getStartTime() + restDuration);
		}
		elements.add(insertIndex, newRest);
		newRest.setStaff(this);
		invalidateClefKeyCache();
		return newRest;
	}

	/**
	 * The insertion slot for the given cursor x position: the index before which
	 * a new element is inserted — the cursor's slot, clamped only to stay to the
	 * right of the synthetic start bar (element 0). There is no "header" barrier:
	 * NWC inserts at the cursor wherever it is (before a clef/key/time signature
	 * included) and leaves musical correctness to the composer.
	 */
	int findInsertionIndex(final double position) {
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, position);
		int insertIndex = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		if (insertIndex >= 0) {
			while (insertIndex > 0
					&& Double.compare(elements.get(insertIndex - 1).getPosition(), position) == 0) {
				insertIndex--;
			}
		} else {
			insertIndex = -insertIndex - 1;
		}
		return Math.max(1, insertIndex);
	}

	int indexOf(final MusicalElement element) {
		return elements.indexOf(element);
	}

	int findLeftIndex(final double position) {
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, position);
		final int rawIndex = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		final int insertIndex = rawIndex >= 0 ? rawIndex : -rawIndex - 1;
		return insertIndex - 1;
	}

	PositionedMusicalElement findLeftChord(final double position) {
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, position);
		final int rawIndex = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		final int insertIndex = rawIndex >= 0 ? rawIndex : -rawIndex - 1;
		final int index = insertIndex - 1;
		if (index < 0) {
			return null;
		}
		final MusicalElement element = elements.get(index);
		if (!(element instanceof final PositionedMusicalElement chord) || chord.isRest()
				|| chord.getNoteHeads().isEmpty()) {
			return null;
		}
		return chord;
	}

	int findNoteHeadIndex(final PositionedMusicalElement chord, final float pitch) {
		final List<NoteHeadItem> heads = chord.getNoteHeads();
		for (int i = 0; i < heads.size(); i++) {
			if (heads.get(i).getPositionY() == pitch) {
				return i;
			}
		}
		return -1;
	}

	/**
	 * Remove the element immediately to the left of the cursor (the element just
	 * before the cursor's position), returning an undoable edit, or {@code null}
	 * when nothing removable lies to the left (the cursor is at the very start or
	 * only the synthetic start bar is to its left). Only the synthetic start bar
	 * (element 0) is protected from deletion.
	 */
	UndoableEdit removeLeftElement(final Cursor cursor, final double zoom) {
		clearSelection();
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, cursor.getPosition());
		final int rawIndex = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		final int insertIndex = rawIndex >= 0 ? rawIndex : -rawIndex - 1;
		final int index = insertIndex - 1;
		if (index <= 0) {
			return null;
		}
		final MusicalElement successor = insertIndex < elements.size() ? elements.get(insertIndex) : null;
		final EditRemoveElement result = new EditRemoveElement(this, cursor, zoom, elements.get(index), index,
				successor);
		result.execute();
		return result;
	}

	/**
	 * Remove the element at the given index, shifting every later element
	 * backwards by the removed element's duration (which is 0 for timeless
	 * elements such as barlines and time signatures).
	 */
	void removeElementAt(final MusicalElement element, final int index) {
		clearSelection();
		final long duration = element.getDuration();
		for (int i = index + 1; i < elements.size(); i++) {
			elements.get(i).setStartTime(elements.get(i).getStartTime() - duration);
		}
		elements.remove(index);
		element.setStaff(null);
		invalidateClefKeyCache();
	}

	/**
	 * Re-insert a previously removed element at its original index, shifting every
	 * later element forwards by the element's duration.
	 */
	void undoRemoveElementAt(final MusicalElement element, final int index) {
		clearSelection();
		final long duration = element.getDuration();
		for (int i = index; i < elements.size(); i++) {
			elements.get(i).setStartTime(elements.get(i).getStartTime() + duration);
		}
		elements.add(index, element);
		element.setStaff(this);
		invalidateClefKeyCache();
	}

	/**
	 * End tick of the staff, i.e. the start time of the last element plus its
	 * duration (the closing bar's start time for a well-formed staff).
	 */
	private long getEndTick() {
		long result = 0;
		for (final MusicalElement element : elements) {
			result = Math.max(result, element.getStartTime() + element.getDuration());
		}
		return result;
	}

	/**
	 * Remove the given note that was inserted via
	 * {@link #insertNewNote(float, double, NoteDuration, Accidental)}
	 */
	void undoInsertNewElement(final PositionedMusicalElement inserted) {
		clearSelection();
		final int index = elements.indexOf(inserted);
		if (index < 0) {
			throw new RuntimeException("Element to undo not found");
		}

		final long insertedDuration = inserted.getDuration();

		// 1. move the following elements backwards
		for (int i = elements.size(); i-- > index + 1;) {
			elements.get(i).setStartTime(elements.get(i).getStartTime() - insertedDuration);
		}

		// 2. remove the inserted element
		elements.remove(index);
		inserted.setStaff(null);
	}

	void undoInsertNewNote(final PositionedMusicalElement newNote) {
		undoInsertNewElement(newNote);
	}

	// -- Selection --

	public boolean hasSelection() {
		return selection.hasSelection();
	}

	/**
	 * Whether the given element falls within the current selection. Elements ask
	 * this via {@code MusicalElement.isSelected()} when they need their selection
	 * state — no per-element flag is stored.
	 */
	public boolean isSelected(final MusicalElement element) {
		if (!selection.hasSelection()) {
			return false;
		}
		final int index = elements.indexOf(element);
		return index >= 0 && selection.isSelected(index);
	}

	public void clearSelection() {
		if (selection.hasSelection()) {
			final Rectangle dirty = selectionDirtyRect(selection.getAppliedFrom(), selection.getAppliedTo());
			selection.clear();
			repaintDirty(dirty);
			fireSelectionChanged();
		}
	}

	/**
	 * Selects all elements touched by the horizontal drag range (staff-local X
	 * coordinates); the synthetic start bar is never selected.
	 */
	void selectByMouseRange(final double x1, final double x2) {
		if (elements.size() <= 1) {
			return;
		}
		final double left = Math.min(x1, x2);
		final double right = Math.max(x1, x2);
		final double zoom = viewContext.getZoom();
		int first = -1;
		int last = -1;
		for (int i = 1; i < elements.size(); i++) {
			final MusicalElement element = elements.get(i);
			final double start = element.getPosition();
			final double end = Math.max(start, element.getDrawMaxX(isViewerMode(), zoom));
			if (start <= right && end >= left) {
				if (first < 0) {
					first = i;
				}
				last = i;
			}
		}
		if (first < 0) {
			clearSelection();
		} else if (!hasSelection() || getSelectionFrom() != first || getSelectionTo() != last) {
			restoreSelection(first, last);
		}
	}

	public void restoreSelection(final int anchor, final int end) {
		restoreSelectionSilently(anchor, end);
		repaintDirty(null);
		fireSelectionChanged();
	}

	/** Restores the selection range without notifying listeners or repainting. */
	void restoreSelectionSilently(final int anchor, final int end) {
		final int from = Math.max(0, Math.min(Math.min(anchor, end), elements.size() - 1));
		final int to = Math.max(0, Math.min(Math.max(anchor, end), elements.size() - 1));
		selection.setRange(from, to);
		selection.markApplied(from, to);
	}

	public int getSelectionAnchor() {
		return selection.getAnchor();
	}

	public int getSelectionEnd() {
		return selection.getEnd();
	}

	/**
	 * First selectable element index in the current selection, clamped to the
	 * same range actually painted (the synthetic start bar at index 0 is never
	 * part of a selection). Returns {@code -1} when there is no selection.
	 */
	public int getSelectionFrom() {
		if (!hasSelection()) {
			return -1;
		}
		return Math.max(1, Math.min(getSelectionAnchor(), getSelectionEnd()));
	}

	/**
	 * Last selectable element index in the current selection, clamped to the
	 * same range actually painted. Returns {@code -1} when there is no
	 * selection.
	 */
	public int getSelectionTo() {
		if (!hasSelection()) {
			return -1;
		}
		return Math.min(elements.size() - 1, Math.max(getSelectionAnchor(), getSelectionEnd()));
	}

	private void repaintDirty(final Rectangle dirty) {
		if (scoreEditor != null && scoreEditor.isLayoutPending()) {
			return;
		}
		if (dirty != null && !dirty.isEmpty()) {
			scoreEditor.repaint(dirty);
		} else {
			scoreEditor.repaint();
		}
	}

	/**
	 * The rectangle (in component coordinates) covered by the selection fill for
	 * the given element index range, or {@code null} if the range is empty. Mirrors
	 * the fill drawn in {@link #drawContent} so dirty-rect repaints match the
	 * painted pixels.
	 */
	private Rectangle selectionBandRect(final int from, final int to) {
		if (from < 0 || to < from || from >= elements.size() || to >= elements.size()) {
			return null;
		}
		final double zoom = viewContext.getZoom();
		final MusicalElement first = elements.get(from);
		final MusicalElement last = elements.get(to);
		final double contentLeft = x + first.getPosition();
		double contentRight = x + last.getPosition();
		for (final MusicalEvent ev : last.getElementsToDraw()) {
			if (ev instanceof final MusicalElement me) {
				contentRight = Math.max(contentRight,
						x + me.getPosition() + me.getSelectionMaxX(isViewerMode(), zoom) - me.getPosition());
			}
		}

		// Pad the selection band by 1px on each side in pixel space so the
		// padding is symmetric even for sub-pixel element positions.
		final int contentLeftPx = (int) contentLeft;
		final int contentRightPx = (int) Math.ceil(contentRight);
		return new Rectangle(contentLeftPx - 1, (int) y, contentRightPx - contentLeftPx + 2, height);
	}

	/**
	 * Dirty rectangle for selection changes: the painted selection band plus the
	 * vertical draw extents of selected elements that reach outside the band.
	 */
	private Rectangle selectionDirtyRect(final int from, final int to) {
		final Rectangle band = selectionBandRect(from, to);
		if (band == null) {
			return null;
		}
		final double zoom = viewContext.getZoom();
		final double ey = geometry.getElementOriginY();
		double top = band.y;
		double bottom = band.y + band.height;
		for (int i = Math.max(0, from); i <= to && i < elements.size(); i++) {
			final MusicalElement element = elements.get(i);
			for (final MusicalEvent event : element.getElementsToDraw()) {
				if (event instanceof final MusicalElement me && me.isVisible(isViewerMode())) {
					final double[] extent = me.getVerticalDrawExtent(isViewerMode(), zoom);
					top = Math.min(top, ey + extent[0]);
					bottom = Math.max(bottom, ey + extent[1]);
				}
			}
		}
		final int topPx = (int) Math.floor(top);
		final int bottomPx = (int) Math.ceil(bottom);
		return new Rectangle(band.x, topPx, band.width, Math.max(1, bottomPx - topPx));
	}

	/**
	 * Find the element index whose position is closest to the given target.
	 */
	int findClosestElementIndex(final double position) {
		if (elements.isEmpty()) {
			return -1;
		}
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, position);
		final int index = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		if (index >= 0) {
			return index;
		}
		final int insertIndex = -index - 1;
		if (insertIndex == 0) {
			return 0;
		}
		if (insertIndex >= elements.size()) {
			return elements.size() - 1;
		}
		final double d1 = Math.abs(position - elements.get(insertIndex - 1).getPosition());
		final double d2 = Math.abs(position - elements.get(insertIndex).getPosition());
		return d1 <= d2 ? insertIndex - 1 : insertIndex;
	}

	/**
	 * Attempt to recreate a selection that visually matches the given
	 * {@code [startPos, endPos]} range. Returns {@code true} if a non-empty
	 * selection was created.
	 */
	public boolean tryPreserveSelectionByPosition(final double startPos, final double endPos) {
		if (elements.size() <= 1) {
			return false;
		}
		final int startIndex = findClosestElementIndex(startPos);
		final int endIndex = findClosestElementIndex(endPos);
		final int from = Math.max(1, Math.min(startIndex, endIndex));
		final int to = Math.min(elements.size() - 1, Math.max(startIndex, endIndex));
		if (from > to) {
			return false;
		}
		selection.setRange(from, to);
		selection.markApplied(from, to);
		fireSelectionChanged();
		return true;
	}

	/**
	 * The element index just to the left of the given cursor position, i.e. the
	 * element the cursor has most recently "skipped over".
	 */
	private int elementBeforeCursor(final double position) {
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, position);
		final int index = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		if (index >= 0) {
			return Math.max(0, index - 1);
		}
		return Math.max(0, -index - 2);
	}

	/**
	 * The element index at, or immediately to the right of, the given cursor
	 * position — the element that Shift+Right is about to select.
	 */
	private int elementAtCursor(final double position) {
		final MusicalElementQuery query = new MusicalElementQuery(0, 0, position);
		final int index = Collections.binarySearch(elements, query, ELEMENT_POSITION_COMPARATOR);
		final int insertIndex = index >= 0 ? index : -index - 1;
		return Math.max(1, Math.min(elements.size() - 1, insertIndex));
	}

	private void applySelection() {
		if (elements.isEmpty()) {
			return;
		}
		final int from = Math.max(1, Math.min(selection.getAnchor(), selection.getEnd()));
		final int to = Math.min(elements.size() - 1, Math.max(selection.getAnchor(), selection.getEnd()));

		final Rectangle oldBand = selectionDirtyRect(selection.getAppliedFrom(), selection.getAppliedTo());
		selection.markApplied(from, to);
		final Rectangle newBand = selectionDirtyRect(from, to);

		repaintDirty(PlayHighlight.union(oldBand, newBand));
		fireSelectionChanged();
	}

	private void fireSelectionChanged() {
		scoreEditor.selectionChanged();
	}

	private boolean cursorAfterSelection(final Cursor cursor) {
		final int to = getSelectionTo();
		return to >= 0 && elementBeforeCursor(cursor.getPosition()) == to;
	}

	private boolean cursorBeforeSelection(final Cursor cursor) {
		final int from = getSelectionFrom();
		return from >= 0 && elementAtCursor(cursor.getPosition()) == from;
	}

	private void setSelection(final int from, final int to) {
		selection.setAnchor(from);
		selection.setEnd(to);
	}

	public void selectRight(final Cursor cursor, final double zoom) {
		if (elements.isEmpty()) {
			return;
		}
		if (!hasSelection()) {
			final int first = elementAtCursor(cursor.getPosition());
			cursor.right(zoom);
			setSelection(first, first);
			applySelection();
			return;
		}
		final int from = getSelectionFrom();
		final int to = getSelectionTo();
		final boolean after = cursorAfterSelection(cursor);
		final boolean before = cursorBeforeSelection(cursor);
		cursor.right(zoom);
		if (after) {
			setSelection(from, Math.min(elements.size() - 1, to + 1));
		} else if (before) {
			final int newFrom = from + 1;
			if (newFrom > to) {
				clearSelection();
				return;
			}
			setSelection(newFrom, to);
		}
		applySelection();
	}

	public void selectLeft(final Cursor cursor, final double zoom) {
		if (elements.isEmpty()) {
			return;
		}
		if (!hasSelection()) {
			final int first = elementBeforeCursor(cursor.getPosition());
			cursor.left(zoom);
			setSelection(first, first);
			applySelection();
			return;
		}
		final int from = getSelectionFrom();
		final int to = getSelectionTo();
		final boolean after = cursorAfterSelection(cursor);
		final boolean before = cursorBeforeSelection(cursor);
		cursor.left(zoom);
		if (before) {
			setSelection(Math.max(1, from - 1), to);
		} else if (after) {
			final int newTo = to - 1;
			if (newTo < from) {
				clearSelection();
				return;
			}
			setSelection(from, newTo);
		}
		applySelection();
	}

	public void selectRightBar(final Cursor cursor, final double zoom) {
		if (elements.isEmpty()) {
			return;
		}
		if (!hasSelection()) {
			selection.setAnchor(elementAtCursor(cursor.getPosition()));
		}
		cursor.rightBar(zoom);
		selection.setEnd(elementBeforeCursor(cursor.getPosition()));
		applySelection();
	}

	public void selectLeftBar(final Cursor cursor, final double zoom) {
		if (elements.isEmpty()) {
			return;
		}
		if (!hasSelection()) {
			selection.setAnchor(elementBeforeCursor(cursor.getPosition()));
		}
		cursor.leftBar(zoom);
		selection.setEnd(elementAtCursor(cursor.getPosition()));
		applySelection();
	}

	public void selectToEnd(final Cursor cursor, final double zoom) {
		if (elements.isEmpty()) {
			return;
		}
		if (!hasSelection()) {
			selection.setAnchor(elementAtCursor(cursor.getPosition()));
		}
		cursor.end(zoom);
		selection.setEnd(elementAtCursor(cursor.getPosition()));
		applySelection();
	}

	public void selectToHome(final Cursor cursor, final double zoom) {
		if (elements.isEmpty()) {
			return;
		}
		if (!hasSelection()) {
			selection.setAnchor(elementBeforeCursor(cursor.getPosition()));
		}
		cursor.home(zoom);
		selection.setEnd(elementAtCursor(cursor.getPosition()));
		applySelection();
	}

}
