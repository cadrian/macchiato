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

import java.awt.BasicStroke;
import java.awt.Composite;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JComponent;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.MenuElement;
import javax.swing.MenuSelectionManager;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.undo.UndoManager;
import javax.swing.undo.UndoableEdit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.PlayFrom;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.dialog.FileInfoDialog;
import net.cadrian.macchiatogui.gui.dialog.BarDialog;
import net.cadrian.macchiatogui.gui.dialog.BoundaryDialog;
import net.cadrian.macchiatogui.gui.dialog.ClefDialog;
import net.cadrian.macchiatogui.gui.dialog.DynamicDialog;
import net.cadrian.macchiatogui.gui.dialog.DynamicVarianceDialog;
import net.cadrian.macchiatogui.gui.dialog.FlowDialog;
import net.cadrian.macchiatogui.gui.dialog.MpcDialog;
import net.cadrian.macchiatogui.gui.dialog.EditorZoomDialog;
import net.cadrian.macchiatogui.gui.dialog.ElementDialog;
import net.cadrian.macchiatogui.gui.dialog.InstrumentChangeDialog;
import net.cadrian.macchiatogui.gui.dialog.KeySignatureDialog;
import net.cadrian.macchiatogui.gui.dialog.MarkerDialog;
import net.cadrian.macchiatogui.gui.dialog.LyricsDialog;
import net.cadrian.macchiatogui.gui.dialog.MultiRestBarDialog;
import net.cadrian.macchiatogui.gui.dialog.PageSetupDialog;
import net.cadrian.macchiatogui.gui.dialog.PrintPreviewDialog;
import net.cadrian.macchiatogui.gui.dialog.NoteDialog;
import net.cadrian.macchiatogui.gui.dialog.RestDialog;
import net.cadrian.macchiatogui.gui.dialog.SpecialEndingDialog;
import net.cadrian.macchiatogui.gui.dialog.StaffPropertiesDialog;
import net.cadrian.macchiatogui.gui.dialog.SustainPedalDialog;
import net.cadrian.macchiatogui.gui.dialog.TempoDialog;
import net.cadrian.macchiatogui.gui.dialog.TempoVarianceDialog;
import net.cadrian.macchiatogui.gui.dialog.TextDialog;
import net.cadrian.macchiatogui.gui.dialog.TimeSignatureDialog;
import net.cadrian.macchiatogui.gui.dialog.UserObjectDialog;
import net.cadrian.macchiatogui.gui.dialog.UserToolPromptDialog;
import net.cadrian.macchiatogui.gui.dialog.InsertObjectDialog;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.SustainPedalElement;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.gui.editor.layout.ScoreLayout;
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;
import net.cadrian.macchiatogui.gui.print.PdfExportRunner;
import net.cadrian.macchiatogui.gui.print.PrintDocument;
import net.cadrian.macchiatogui.gui.print.PrintDocumentPaginator;
import net.cadrian.macchiatogui.gui.print.PrintJobRunner;
import net.cadrian.macchiatogui.gui.print.PrintPreviewModel;
import net.cadrian.macchiatogui.gui.print.PrintSettings;
import net.cadrian.macchiatogui.gui.print.PrintView;
import net.cadrian.macchiatogui.gui.main.NoteheadMenu;
import net.cadrian.macchiatogui.gui.main.ItemColorButton;
import net.cadrian.macchiatogui.gui.main.NoteAccidentalButtons;
import net.cadrian.macchiatogui.gui.main.NoteDurationButtons;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.gui.menu.FileMenu;
import net.cadrian.macchiatogui.gui.menu.MainMenuBar;
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;
import net.cadrian.macchiatogui.midi.player.PlaybackStartResolver;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzSelection;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Editor;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicVariance;
import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.Ending;
import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.PageFormatMode;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.SongInfo;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffSettings;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;
import net.cadrian.macchiatogui.nwc.parser.NwctxtDocument;
import net.cadrian.macchiatogui.nwc.parser.NwctxtModelWriter;
import net.cadrian.macchiatogui.nwc.parser.NwctxtSelection;
import net.cadrian.macchiatogui.script.plugin.PluginDescriptor;
import net.cadrian.macchiatogui.script.plugin.PluginMenuItem;
import net.cadrian.macchiatogui.script.tool.UserToolDescriptor;
import net.cadrian.macchiatogui.script.tool.UserToolPromptHandler;
import net.cadrian.macchiatogui.script.tool.UserToolResult;

public class ScoreEditor extends JComponent implements Scrollable, ScoreViewContext {

	private static final Logger LOGGER = LoggerFactory.getLogger(ScoreEditor.class);

	private static final long serialVersionUID = 4176582520170180662L;

	private final Score score;
	private Path sourcePath;

	private final List<StaffEditor> staves = new ArrayList<>();
	private volatile int focusedStaff;

	private final ApplicationContext context;

	private final AtomicBoolean viewerMode = new AtomicBoolean();
	private StaffEditor dragSelectStaff;
	private double dragSelectStartX;
	private boolean dragSelectMoved;
	private final AtomicBoolean layeringMode = new AtomicBoolean();

	private volatile boolean rebuilding;
	private volatile long layoutGeneration;
	private volatile long appliedLayoutGeneration = -1;
	private ViewportAnchorController.ViewportAnchor pendingRebuildAnchor;

	public static final double DEFAULT_ZOOM = 35.0;
	private volatile double zoom = DEFAULT_ZOOM;
	private volatile double baseZoom = DEFAULT_ZOOM;
	private volatile int zoomLevel = ZoomLevels.DEFAULT;
	private ScoreFonts scoreFonts;

	private final ScoreEditorBarsHeader barsHeader;
	private final ScoreEditorStavesHeader stavesHeader;

	private final Cursor cursor;

	private final NoteDurationButtons noteDurationButtons;
	private final NoteAccidentalButtons noteAccidentalButtons;

	private final ViewportAnchorController viewportAnchorController;
	private final PlaybackHighlightController playbackHighlightController;
	private boolean pointerRevealPending;
	private InitialCaret pendingInitialCaret;

	private final TrackedUndoManager undoManager = new TrackedUndoManager();

	private final CopyOnWriteArrayList<Runnable> dirtyListeners = new CopyOnWriteArrayList<>();
	private final CopyOnWriteArrayList<Runnable> selectionListeners = new CopyOnWriteArrayList<>();
	private boolean dirty;
	private UndoableEdit cleanUndoTop;

	private final ScoreEditorLayoutScheduler layoutScheduler;

	/**
	 * For tests: block until this editor settles its background layout chain (a
	 * solve triggers an apply that may re-schedule another solve until no edit is
	 * pending), so element positions are deterministic before a test asserts.
	 */
	public void awaitLayout() {
		layoutScheduler.awaitLayout();
	}

	public void previousStaff() {
		final StaffEditor oldStaff = staves.get(focusedStaff);
		final boolean hadSelection = oldStaff.hasSelection();
		double selStartPos = -1;
		double selEndPos = -1;
		if (hadSelection) {
			final int from = Math.min(oldStaff.getSelectionAnchor(), oldStaff.getSelectionEnd());
			final int to = Math.max(oldStaff.getSelectionAnchor(), oldStaff.getSelectionEnd());
			selStartPos = oldStaff.getElement(from).getPosition();
			selEndPos = oldStaff.getElement(to).getPosition();
		}
		oldStaff.clearSelection();
		if (focusedStaff > 0) {
			setFocusedStaff(focusedStaff - 1);
		} else {
			setFocusedStaff(staves.size() - 1);
		}
		if (hadSelection) {
			final StaffEditor newStaff = staves.get(focusedStaff);
			if (newStaff.tryPreserveSelectionByPosition(selStartPos, selEndPos)) {
				final int effectiveEnd = Math.max(newStaff.getSelectionAnchor(), newStaff.getSelectionEnd());
				final double afterPos = newStaff.getNextPosition(newStaff.getElement(effectiveEnd).getPosition());
				cursor.setPosition(newStaff, afterPos, zoom);
			}
		}
	}

	public void nextStaff() {
		final StaffEditor oldStaff = staves.get(focusedStaff);
		final boolean hadSelection = oldStaff.hasSelection();
		double selStartPos = -1;
		double selEndPos = -1;
		if (hadSelection) {
			final int from = Math.min(oldStaff.getSelectionAnchor(), oldStaff.getSelectionEnd());
			final int to = Math.max(oldStaff.getSelectionAnchor(), oldStaff.getSelectionEnd());
			selStartPos = oldStaff.getElement(from).getPosition();
			selEndPos = oldStaff.getElement(to).getPosition();
		}
		oldStaff.clearSelection();
		if (focusedStaff < staves.size() - 1) {
			setFocusedStaff(focusedStaff + 1);
		} else {
			setFocusedStaff(0);
		}
		if (hadSelection) {
			final StaffEditor newStaff = staves.get(focusedStaff);
			if (newStaff.tryPreserveSelectionByPosition(selStartPos, selEndPos)) {
				final int effectiveEnd = Math.max(newStaff.getSelectionAnchor(), newStaff.getSelectionEnd());
				final double afterPos = newStaff.getNextPosition(newStaff.getElement(effectiveEnd).getPosition());
				cursor.setPosition(newStaff, afterPos, zoom);
			}
		}
	}

	public void cursorUp() {
		staves.get(focusedStaff).clearSelection();
		cursor.up(zoom);
	}

	public void cursorDown() {
		staves.get(focusedStaff).clearSelection();
		cursor.down(zoom);
	}

	public void cursorUpOctave() {
		staves.get(focusedStaff).clearSelection();
		cursor.octaveUp(zoom);
	}

	public void cursorDownOctave() {
		staves.get(focusedStaff).clearSelection();
		cursor.octaveDown(zoom);
	}

	public void cursorLeft() {
		staves.get(focusedStaff).clearSelection();
		cursor.left(zoom);
	}

	public void cursorRight() {
		staves.get(focusedStaff).clearSelection();
		cursor.right(zoom);
	}

	public void cursorLeftBar() {
		staves.get(focusedStaff).clearSelection();
		cursor.leftBar(zoom);
	}

	public void cursorRightBar() {
		staves.get(focusedStaff).clearSelection();
		cursor.rightBar(zoom);
	}

	public void cursorHome() {
		staves.get(focusedStaff).clearSelection();
		cursor.home(zoom);
	}

	public void cursorEnd() {
		staves.get(focusedStaff).clearSelection();
		cursor.end(zoom);
	}

	public void selectRight() {
		staves.get(focusedStaff).selectRight(cursor, zoom);
	}

	public void selectLeft() {
		staves.get(focusedStaff).selectLeft(cursor, zoom);
	}

	public void selectRightBar() {
		staves.get(focusedStaff).selectRightBar(cursor, zoom);
	}

	public void selectLeftBar() {
		staves.get(focusedStaff).selectLeftBar(cursor, zoom);
	}

	public void selectToEnd() {
		staves.get(focusedStaff).selectToEnd(cursor, zoom);
	}

	public void selectToHome() {
		staves.get(focusedStaff).selectToHome(cursor, zoom);
	}

	public boolean hasSelection() {
		return focusedStaff >= 0 && focusedStaff < staves.size() && staves.get(focusedStaff).hasSelection();
	}

	public void addSelectionListener(final Runnable listener) {
		if (listener != null) {
			selectionListeners.add(listener);
		}
	}

	public List<Runnable> getSelectionListeners() {
		return Collections.unmodifiableList(selectionListeners);
	}

	void selectionChanged() {
		refreshNoteEntryButtonState();
		for (final Runnable listener : selectionListeners) {
			listener.run();
		}
	}

	public boolean isSlurOnSelection() {
		return isFlagOnSelection(true);
	}

	public boolean isTieOnSelection() {
		return isFlagOnSelection(false);
	}

	private boolean isFlagOnSelection(final boolean slur) {
		if (!hasSelection()) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final List<SoundingElement> elements = selectedSoundingElements(staff, model);
		if (elements.isEmpty()) {
			return false;
		}
		return elements.stream().allMatch(slur ? SoundingElement::isSlur : SoundingElement::isFullyTied);
	}

	public UndoableEdit toggleSlurOnSelection() {
		return toggleSoundingFlagOnSelection(true);
	}

	public UndoableEdit toggleTieOnSelection() {
		return toggleSoundingFlagOnSelection(false);
	}

	private UndoableEdit toggleSoundingFlagOnSelection(final boolean slur) {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<SoundingElement> elements = selectedSoundingElements(staff, model);
		if (elements.isEmpty()) {
			return null;
		}
		if (slur) {
			final boolean newValue = !elements.stream().allMatch(SoundingElement::isSlur);
			LOGGER.debug("slur selection: elements={} newValue={}", elements.size(), newValue);
			final EditSlurTie edit = new EditSlurTie(staff, elements, true, newValue);
			edit.execute();
			addUndo(edit);
			context.getActionRegistry().setActiveEditor(this);
			selectionChanged();
			return edit;
		}

		final boolean clear = elements.stream().anyMatch(SoundingElement::hasAnyTie);
		final List<EditTieSelection.Target> targets = computeTieTargets(elements, clear,
				nextTieTarget(model, elements.get(elements.size() - 1)));
		if (!hasTieChanges(elements, targets)) {
			return null;
		}
		LOGGER.debug("tie selection: elements={} clear={} targets={}", elements.size(), clear, targets);
		final EditTieSelection edit = new EditTieSelection(staff, elements, targets);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		selectionChanged();
		return edit;
	}

	public UndoableEdit toggleBeamOnSelection() {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<SoundingElement> elements = selectedSoundingElements(staff, model);
		final List<BeamEditPlanner.Change> changes = BeamEditPlanner.plan(model, elements);
		if (changes.isEmpty()) {
			return null;
		}
		final EditBeam edit = new EditBeam(this, staff, changes);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public boolean isStemDirectionOnSelection(final StemDirection direction) {
		if (!hasSelection() || direction == null || direction == StemDirection.AUTO) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final List<SoundingElement> elements = selectedSoundingElements(staff, model);
		if (elements.isEmpty()) {
			return false;
		}
		return elements.stream().allMatch(element -> element.getStemDirection() == direction);
	}

	public UndoableEdit toggleStemDirectionOnSelection(final StemDirection direction) {
		if (!hasSelection() || direction == null || direction == StemDirection.AUTO) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<SoundingElement> elements = selectedSoundingElements(staff, model);
		final List<RestChord> restChords = selectedRestChords(staff, model);
		if (elements.isEmpty() && restChords.isEmpty()) {
			return null;
		}
		final boolean allMatch = elements.stream().allMatch(element -> element.getStemDirection() == direction)
				&& restChords.stream().allMatch(element -> element.getChord().getStemDirection() == direction);
		final StemDirection newDirection = allMatch ? StemDirection.AUTO : direction;
		final EditStemDirection edit = new EditStemDirection(staff, elements, restChords, newDirection);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	/**
	 * Map a view-staff element index to its model element. Do not use
	 * {@code viewIndex - 1}: the view list has the synthetic start bar plus
	 * possibly multiple view elements for one model element (multi-rest bars).
	 */
	private static VisibleElement modelElementAtViewIndex(final StaffEditor staff, final Staff model,
			final int viewIndex) {
		if (staff == null || model == null || viewIndex < 0 || viewIndex >= staff.getElementsCount()) {
			return null;
		}
		final VisibleElement element = staff.getElement(viewIndex).getModelElement();
		return element != null && model.indexOf(element) >= 0 ? element : null;
	}

	private static int modelInsertionIndexAtViewIndex(final StaffEditor staff, final Staff model,
			final int viewIndex) {
		if (staff == null || model == null) {
			return 0;
		}
		final int result = staff.modelInsertionIndexForViewIndex(viewIndex);
		return Math.max(0, Math.min(result, model.getElementsCount()));
	}

	private List<Duration> selectedDurationObjects(final StaffEditor staff, final Staff model) {
		final int from = staff.getSelectionFrom();
		final int to = staff.getSelectionTo();
		final List<Duration> result = new ArrayList<>();
		if (from < 0 || to < from) {
			return result;
		}
		for (int viewIndex = from; viewIndex <= to; viewIndex++) {
			final VisibleElement element = modelElementAtViewIndex(staff, model, viewIndex);
			if (element instanceof final SoundingElement sounding) {
				if (sounding.getDuration() != null) {
					result.add(sounding.getDuration());
				}
				if (sounding instanceof final Chord chord && chord.getDuration2() != null) {
					result.add(chord.getDuration2());
				}
			} else if (element instanceof final Rest rest && rest.getDuration() != null) {
				result.add(rest.getDuration());
			}
		}
		return result;
	}

	public boolean isDurationOnSelection(final NoteDuration duration) {
		if (!hasSelection() || duration == null) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final List<Duration> durations = selectedDurationObjects(staff, model);
		return !durations.isEmpty() && durations.stream().allMatch(item -> item.getDuration() == duration);
	}

	public boolean areSelectedDurationsUniform() {
		if (!hasSelection()) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final List<Duration> durations = selectedDurationObjects(staff, model);
		if (durations.isEmpty()) {
			return false;
		}
		final NoteDuration first = durations.get(0).getDuration();
		return durations.stream().allMatch(item -> item.getDuration() == first);
	}

	public UndoableEdit changeDurationOnSelection(final NoteDuration duration) {
		if (!hasSelection() || duration == null) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<Duration> durations = selectedDurationObjects(staff, model);
		if (durations.isEmpty()) {
			return null;
		}
		final NoteDuration first = durations.get(0).getDuration();
		if (!durations.stream().allMatch(item -> item.getDuration() == first) || first == duration) {
			return null;
		}
		final EditDuration edit = new EditDuration(this, staff, durations, duration);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit stepDurationOnSelection(final int direction) {
		if (!hasSelection() || direction == 0) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<Duration> durations = selectedDurationObjects(staff, model);
		if (durations.isEmpty()) {
			return null;
		}
		final NoteDuration first = durations.get(0).getDuration();
		if (!durations.stream().allMatch(item -> item.getDuration() == first)) {
			return null;
		}
		final NoteDuration target = direction > 0 ? first.longer() : first.shorter();
		if (target == first) {
			return null;
		}
		final EditDuration edit = new EditDuration(this, staff, durations, target);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	private UndoableEdit spinSelectedUserObject(final int direction) {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		if (!staff.hasSelection()) {
			return null;
		}
		final int from = staff.getSelectionFrom();
		final int to = staff.getSelectionTo();
		if (from < 0 || from != to) {
			return null;
		}
		final MusicalElement selected = staff.getElement(from);
		if (!(selected.getModelElement() instanceof final UserObject user)) {
			return null;
		}
		final Staff model = staff.getModelStaff();
		final int modelIndex = model.indexOf(user);
		if (modelIndex < 0) {
			return null;
		}
		final UserObject previous = user.copy();
		if (!context.getPluginRuntime().spin(user, model, modelIndex, direction)) {
			return null;
		}
		final EditElement edit = new EditElement(staff, modelIndex, previous, user, false);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	private UserObject selectedSingleUserObject(final StaffEditor staff) {
		if (staff == null || !staff.hasSelection()) {
			return null;
		}
		final int from = staff.getSelectionFrom();
		final int to = staff.getSelectionTo();
		if (from < 0 || from != to || from >= staff.getElementsCount()) {
			return null;
		}
		return staff.getElement(from).getModelElement() instanceof final UserObject user ? user : null;
	}

	private void showPluginPopup(final MouseEvent e) {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		UserObject target = null;
		final double modelX = e.getX() - staff.getX();
		for (int i = staff.getElementsCount() - 1; i >= 1; i--) {
			final MusicalElement element = staff.getElement(i);
			if (element.getModelElement() instanceof final UserObject user
					&& modelX >= element.getPosition() - zoom * 0.2
					&& modelX <= element.getPosition() + Math.max(zoom * 0.5,
							element.getDrawMaxX(false, zoom) - element.getPosition())) {
				target = user;
				break;
			}
		}
		if (target == null) {
			target = selectedSingleUserObject(staff);
		}
		if (target == null) {
			return;
		}
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return;
		}
		final int modelIndex = model.indexOf(target);
		if (modelIndex < 0) {
			return;
		}
		final List<PluginMenuItem> items = context.getPluginRuntime().getMenuItems(target, model, modelIndex);
		if (items.isEmpty()) {
			return;
		}
		final JPopupMenu popup = new JPopupMenu();
		final UserObject menuTarget = target;
		for (final PluginMenuItem item : items) {
			if (item.separator() && popup.getComponentCount() > 0) {
				popup.addSeparator();
			}
			if (item.isChoice()) {
				final JMenu menu = new JMenu(item.name());
				menu.setEnabled(!item.disable());
				for (int i = 0; i < item.list().size(); i++) {
					final int choice = i + 1;
					final String label = item.list().get(i);
					final boolean selected = item.checkmark() && label.equals(item.defaultValue());
					final JMenuItem entry = new JMenuItem(selected ? "\u2713 " + label : label);
					entry.addActionListener(ev -> applyUserObjectMenuClick(
							menuTarget, modelIndex, item.index(), choice));
					menu.add(entry);
				}
				popup.add(menu);
			} else {
				final JMenuItem entry = item.checkmark()
					? new JCheckBoxMenuItem(item.name(), true)
					: new JMenuItem(item.name());
				entry.setEnabled(!item.disable());
				entry.addActionListener(ev -> applyUserObjectMenuClick(
						menuTarget, modelIndex, item.index(), 0));
				popup.add(entry);
			}
		}
		popup.show(this, e.getX(), e.getY());
	}

	private void applyUserObjectMenuClick(final UserObject target, final int modelIndex, final int menuIndex,
			final int choice) {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null || modelIndex < 0 || modelIndex >= model.getElementsCount()) {
			return;
		}
		final UserObject live = model.getElement(modelIndex) instanceof final UserObject u ? u : target;
		final UserObject previous = live.copy();
		if (!context.getPluginRuntime().menuClick(live, model, modelIndex, menuIndex, choice)) {
			return;
		}
		final UserObject updated = live.copy();
		final EditElement edit = new EditElement(staff, modelIndex, previous, updated, false);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
	}

	/**
	 * Dispatch a character key to the plugin {@code onChar} hook when a single
	 * User object is selected. Returns true when the plugin consumed the key.
	 */
	public boolean handlePluginKeyChar(final int charCode) {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final UserObject user = selectedSingleUserObject(staff);
		if (user == null) {
			return false;
		}
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final int modelIndex = model.indexOf(user);
		if (modelIndex < 0) {
			return false;
		}
		final UserObject previous = user.copy();
		if (!context.getPluginRuntime().onChar(user, model, modelIndex, charCode)) {
			return false;
		}
		final UserObject updated = user.copy();
		final EditElement edit = new EditElement(staff, modelIndex, previous, updated, false);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return true;
	}

	/**
	 * Run a discovered NWC user tool against the current selection (Clip mode) or
	 * the whole score (File mode), applying successful output as one undoable edit.
	 */
	public UserToolResult runUserTool(final UserToolDescriptor descriptor) {
		return runUserTool(descriptor, new UserToolPromptDialog());
	}

	public UserToolResult runUserTool(final UserToolDescriptor descriptor, final UserToolPromptHandler promptHandler) {
		if (descriptor == null) {
			return null;
		}
		final boolean fileMode = descriptor.isFileMode();
		final int activeStaff = Math.max(0, Math.min(focusedStaff, Math.max(0, staves.size() - 1)));
		int modelStart = 0;
		int modelEnd = -1;
		if (!fileMode && activeStaff < staves.size()) {
			final StaffEditor staffEditor = staves.get(activeStaff);
			final int modelCount = staffEditor.getModelStaff() == null ? 0
					: staffEditor.getModelStaff().getElementsCount();
			if (staffEditor.hasSelection() && modelCount > 0) {
				modelStart = Math.max(0, staffEditor.getSelectionFrom() - 1);
				modelEnd = Math.min(modelCount - 1, staffEditor.getSelectionTo() - 1);
			} else {
				modelEnd = modelCount - 1;
			}
		}
		final String inputText;
		try {
			final NwctxtDocument source = score.getSourceDocument() != null ? score.getSourceDocument().copy()
					: NwctxtModelWriter.write(score);
			if (fileMode) {
				inputText = source.toNwctxt();
			} else {
				source.setSelection(new NwctxtSelection(activeStaff, modelStart, modelEnd));
				inputText = source.extractSelection().toNwctxt();
			}
		} catch (final RuntimeException e) {
			JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this),
					"Could not build user tool input: " + e.getMessage(), "User Tool", JOptionPane.ERROR_MESSAGE);
			return new UserToolResult(UserToolResult.Status.ERROR, "", "", List.of(), e.getMessage(), "", descriptor);
		}
		final UserToolResult result = context.getUserToolRuntime().run(descriptor, inputText, fileMode, promptHandler);
		if (result.getStatus() == UserToolResult.Status.SUCCESS && !result.getOutput().isBlank()) {
			applyUserToolOutput(descriptor, result, fileMode, activeStaff, modelStart, modelEnd);
		}
		showUserToolResult(result);
		return result;
	}

	private void applyUserToolOutput(final UserToolDescriptor descriptor, final UserToolResult result,
			final boolean fileMode, final int activeStaff, final int modelStart, final int modelEnd) {
		try {
			final String oldText = NwctxtModelWriter.writeText(score);
			if (fileMode) {
				final EditUserTool edit = new EditUserTool(this, oldText, result.getOutput());
				edit.execute();
				addUndo(edit);
				context.getActionRegistry().setActiveEditor(this);
				return;
			}
			final Score clipScore = parseUserToolScore(result.getOutput());
			if (clipScore.getStaffCount() == 0) {
				return;
			}
			final Staff modelStaff = score.getStaff(activeStaff);
			final List<VisibleElement> oldElements = new ArrayList<>(modelStaff.getElements());
			final int start = Math.max(0, Math.min(modelStart, oldElements.size()));
			final int end = Math.max(start - 1, Math.min(modelEnd, oldElements.size() - 1));
			final List<VisibleElement> replacements = new ArrayList<>(clipScore.getStaff(0).getElements());
			final List<VisibleElement> newElements = new ArrayList<>();
			newElements.addAll(oldElements.subList(0, start));
			newElements.addAll(replacements);
			if (end + 1 < oldElements.size()) {
				newElements.addAll(oldElements.subList(end + 1, oldElements.size()));
			}
			modelStaff.getElements().clear();
			modelStaff.getElements().addAll(newElements);
			final Staff clipStaff = clipScore.getStaff(0);
			modelStaff.getProperties().copyFrom(clipStaff.getProperties());
			modelStaff.getInstrument().copyFrom(clipStaff.getInstrument());
			modelStaff.getLyrics().copyFrom(clipStaff.getLyrics());
			final String newText = NwctxtModelWriter.writeText(score);
			final EditUserTool edit = new EditUserTool(this, oldText, newText);
			edit.execute();
			addUndo(edit);
			context.getActionRegistry().setActiveEditor(this);
		} catch (final IOException | RuntimeException e) {
			JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this),
					"Could not apply user tool output: " + e.getMessage(), "User Tool", JOptionPane.ERROR_MESSAGE);
		}
	}

	private static Score parseUserToolScore(final String text) throws IOException {
		Path temp = null;
		try {
			temp = Files.createTempFile("macchiato-user-tool", ".nwctxt");
			Files.writeString(temp, NwctxtModelWriter.stripUnsupportedLines(text), StandardCharsets.UTF_8);
			return new NwcModelBuilder(temp.toString()).read();
		} finally {
			if (temp != null) {
				Files.deleteIfExists(temp);
			}
		}
	}

	private void showUserToolResult(final UserToolResult result) {
		if (result == null || java.awt.GraphicsEnvironment.isHeadless()) {
			return;
		}
		if (result.getStatus() == UserToolResult.Status.ERROR
				|| result.getStatus() == UserToolResult.Status.CANCELLED) {
			final String message = result.getWarnings().isEmpty() ? result.getError()
					: String.join("\n", result.getWarnings());
			if (message != null && !message.isBlank()) {
				JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this), message, "User Tool",
						JOptionPane.WARNING_MESSAGE);
			}
		} else if (result.getStatus() == UserToolResult.Status.REPORT) {
			JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this),
					result.getReport().isBlank() ? result.getOutput() : result.getReport(), "User Tool Report",
					JOptionPane.INFORMATION_MESSAGE);
		} else if (!result.getWarnings().isEmpty()) {
			JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this),
					String.join("\n", result.getWarnings()), "User Tool", JOptionPane.INFORMATION_MESSAGE);
		}
	}

	/**
	 * Invoke the plugin {@code transpose} hook for a single selected User object.
	 * This is independent from the separate Tools > Transpose Staff feature.
	 */
	public UndoableEdit transposeSelectedUserObject(final int semitones, final float notepos,
			final boolean updpatch) {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final UserObject user = selectedSingleUserObject(staff);
		if (user == null) {
			return null;
		}
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final int modelIndex = model.indexOf(user);
		if (modelIndex < 0) {
			return null;
		}
		final UserObject previous = user.copy();
		if (!context.getPluginRuntime().transpose(user, model, modelIndex, semitones, notepos, updpatch)) {
			return null;
		}
		final UserObject updated = user.copy();
		final EditElement edit = new EditElement(staff, modelIndex, previous, updated, false);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit stepSelectedDuration(final int direction) {
		if (direction == 0) {
			return null;
		}
		final UndoableEdit edit;
		if (hasSelection()) {
			final UndoableEdit spinEdit = spinSelectedUserObject(direction);
			edit = spinEdit != null ? spinEdit : stepDurationOnSelection(direction);
		} else {
			if (noteDurationButtons != null) {
				final NoteDuration current = noteDurationButtons.getSelectedDuration();
				final NoteDuration target = direction > 0 ? current.longer() : current.shorter();
				if (target != current) {
					noteDurationButtons.select(target);
				}
			}
			edit = null;
		}
		if (edit == null) {
			refreshNoteEntryButtonState();
		}
		return edit;
	}

	public boolean isAccidentalOnSelection(final Accidental accidental) {
		if (!hasSelection() || accidental == null) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final List<EditAccidentals.Target> targets = EditAccidentals.targets(selectedSoundingElements(staff, model));
		return !targets.isEmpty() && targets.stream().allMatch(target -> target.accidental() == accidental);
	}

	public boolean areSelectedAccidentalsUniform() {
		if (!hasSelection()) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final List<EditAccidentals.Target> targets = EditAccidentals.targets(selectedSoundingElements(staff, model));
		if (targets.isEmpty()) {
			return false;
		}
		final Accidental first = targets.get(0).accidental();
		return targets.stream().allMatch(target -> target.accidental() == first);
	}

	public UndoableEdit toggleAccidentalOnSelection(final Accidental accidental) {
		if (!hasSelection() || accidental == null) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<EditAccidentals.Target> targets = EditAccidentals.targets(selectedSoundingElements(staff, model));
		if (targets.isEmpty()) {
			return null;
		}
		final Accidental first = targets.get(0).accidental();
		if (!targets.stream().allMatch(target -> target.accidental() == first)) {
			return null;
		}
		final boolean remove = first == accidental;
		final EditAccidentals edit = new EditAccidentals(this, staff, targets, accidental, remove);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit selectDuration(final NoteDuration duration) {
		if (duration == null) {
			return null;
		}
		final UndoableEdit edit;
		if (hasSelection()) {
			edit = changeDurationOnSelection(duration);
		} else {
			if (noteDurationButtons != null) {
				noteDurationButtons.select(duration);
			}
			edit = null;
		}
		if (edit == null) {
			refreshNoteEntryButtonState();
		}
		return edit;
	}

	public UndoableEdit selectAccidental(final Accidental accidental) {
		if (accidental == null) {
			return null;
		}
		final UndoableEdit edit;
		if (hasSelection()) {
			edit = toggleAccidentalOnSelection(accidental);
		} else {
			if (noteAccidentalButtons != null) {
				noteAccidentalButtons.select(accidental);
			}
			edit = null;
		}
		refreshNoteEntryButtonState();
		return edit;
	}

	public String getEntryItemColor() {
		return context.getToolBarActions().getItemColor();
	}

	public NoteheadShape getEntryNoteheadShape() {
		return context.getToolBarActions().getNoteheadShape();
	}

	public NoteheadShape selectedUniformNoteheadShapeOrNull() {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<SoundingElement> elements = selectedSoundingElements(staff, model);
		if (elements.isEmpty()) {
			return null;
		}
		final NoteheadShape first = elements.get(0).getNoteheadShape();
		return elements.stream().allMatch(element -> element.getNoteheadShape() == first) ? first : null;
	}

	public boolean areSelectedNoteheadShapesUniform() {
		return selectedUniformNoteheadShapeOrNull() != null;
	}

	public UndoableEdit selectNoteheadShapeOnSelection(final NoteheadShape shape) {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<SoundingElement> elements = selectedSoundingElements(staff, model);
		if (elements.isEmpty()) {
			return null;
		}
		final EditNotehead edit = new EditNotehead(staff, elements, shape);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public void showNoteheadPalette() {
		final JPopupMenu popup = NoteheadMenu.create(context.getMusicFont(), this::selectOrArmNoteheadShape);
		final Rectangle bounds = cursor.getBoundsForZoom(zoom);
		popup.show(this, Math.max(0, bounds.x), Math.max(0, bounds.y));
		if (popup.getComponentCount() > 0) {
			MenuSelectionManager.defaultManager().setSelectedPath(
					new MenuElement[] { popup, (MenuElement) popup.getComponent(0) });
		}
	}

	private void selectOrArmNoteheadShape(final NoteheadShape shape) {
		if (hasSelection()) {
			selectNoteheadShapeOnSelection(shape);
		} else {
			context.getToolBarActions().setNoteheadShape(shape);
		}
	}

	public String selectedUniformColorOrNull() {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<VisibleElement> elements = selectedVisibleElements(staff, model);
		if (elements.isEmpty()) {
			return null;
		}
		final String first = elements.get(0).getColor();
		return elements.stream().allMatch(element -> Objects.equals(element.getColor(), first)) ? first : null;
	}

	public boolean areSelectedColorsUniform() {
		if (!hasSelection()) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final List<VisibleElement> elements = selectedVisibleElements(staff, model);
		if (elements.isEmpty()) {
			return false;
		}
		final String first = elements.get(0).getColor();
		return elements.stream().allMatch(element -> Objects.equals(element.getColor(), first));
	}

	public UndoableEdit changeColorOnSelection(final String color) {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<VisibleElement> elements = selectedVisibleElements(staff, model);
		if (elements.isEmpty()) {
			return null;
		}
		final String normalized = ItemColorButton.normalizeColor(color);
		final EditColor edit = new EditColor(staff, elements, normalized);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	private List<VisibleElement> selectedVisibleElements(final StaffEditor staff, final Staff model) {
		final int from = staff.getSelectionFrom();
		final int to = staff.getSelectionTo();
		final List<VisibleElement> result = new ArrayList<>();
		if (from < 0 || to < from) {
			return result;
		}
		for (int viewIndex = from; viewIndex <= to; viewIndex++) {
			final VisibleElement element = modelElementAtViewIndex(staff, model, viewIndex);
			if (element != null) {
				result.add(element);
			}
		}
		return result;
	}

	public UndoableEdit selectCourtesy() {
		final UndoableEdit edit;
		if (hasSelection()) {
			edit = toggleCourtesyOnSelection();
		} else {
			if (noteAccidentalButtons != null) {
				noteAccidentalButtons.toggleCourtesy();
			}
			edit = null;
		}
		refreshNoteEntryButtonState();
		return edit;
	}

	public UndoableEdit toggleCourtesyOnSelection() {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<EditAccidentals.Target> targets = EditAccidentals.targets(selectedSoundingElements(staff, model));
		if (targets.isEmpty()) {
			return null;
		}
		final EditCourtesyAccidentals edit = new EditCourtesyAccidentals(staff, targets);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	/**
	 * Synchronizes toolbar entry buttons with the active selection state, falling
	 * back to the independent insertion defaults when there is no selection.
	 */
	public void refreshNoteEntryButtonState() {
		if (noteDurationButtons != null) {
			if (hasSelection()) {
				noteDurationButtons.showSelection(selectedUniformDurationOrNull());
			} else {
				noteDurationButtons.showSelection(noteDurationButtons.getSelectedDuration());
			}
		}
		if (noteAccidentalButtons != null) {
			if (hasSelection()) {
				noteAccidentalButtons.showSelection(selectedUniformAccidentalOrNull());
				noteAccidentalButtons.showCourtesy(selectedUniformCourtesy());
			} else {
				noteAccidentalButtons.showSelection(noteAccidentalButtons.getSelectedAccidental());
				noteAccidentalButtons.showCourtesy(noteAccidentalButtons.isCourtesySelected());
			}
		}
	}

	private boolean selectedUniformCourtesy() {
		if (!hasSelection()) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final List<EditAccidentals.Target> targets = EditAccidentals.targets(selectedSoundingElements(staff, model));
		if (targets.isEmpty()) {
			return false;
		}
		final boolean first = targets.get(0).courtesy();
		return targets.stream().allMatch(target -> target.courtesy() == first) && first;
	}

	private NoteDuration selectedUniformDurationOrNull() {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<Duration> durations = selectedDurationObjects(staff, model);
		if (durations.isEmpty()) {
			return null;
		}
		final NoteDuration first = durations.get(0).getDuration();
		return durations.stream().allMatch(item -> item.getDuration() == first) ? first : null;
	}

	private Accidental selectedUniformAccidentalOrNull() {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<EditAccidentals.Target> targets = EditAccidentals.targets(selectedSoundingElements(staff, model));
		if (targets.isEmpty()) {
			return null;
		}
		final Accidental first = targets.get(0).accidental();
		return targets.stream().allMatch(target -> target.accidental() == first) ? first : null;
	}

	public boolean isDotsOnSelection(final int dots) {
		if (!hasSelection() || dots < 1 || dots > 2) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final List<Duration> durations = selectedDurationObjects(staff, model);
		return !durations.isEmpty() && durations.stream().allMatch(duration -> duration.getDotted() == dots);
	}

	public UndoableEdit toggleDotsOnSelection(final int dots) {
		if (!hasSelection() || dots < 1 || dots > 2) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<Duration> durations = selectedDurationObjects(staff, model);
		if (durations.isEmpty()) {
			return null;
		}
		final boolean allMatch = durations.stream().allMatch(duration -> duration.getDotted() == dots);
		return applyDots(staff, durations, allMatch ? 0 : dots);
	}

	public UndoableEdit cycleDotsOnSelection() {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<Duration> durations = selectedDurationObjects(staff, model);
		if (durations.isEmpty()) {
			return null;
		}
		final int first = durations.get(0).getDotted();
		final int next;
		if (durations.stream().allMatch(duration -> duration.getDotted() == first)) {
			next = (first + 1) % 3;
		} else {
			next = 1;
		}
		return applyDots(staff, durations, next);
	}

	private UndoableEdit applyDots(final StaffEditor staff, final List<Duration> durations, final int dots) {
		final EditDots edit = new EditDots(this, staff, durations, dots);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public boolean isArticulationOnSelection(final Articulation articulation) {
		if (!hasSelection() || articulation == null) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final List<SoundingElement> elements = selectedSoundingElements(staff, model);
		return !elements.isEmpty() && elements.stream().allMatch(element -> element.isArticulation(articulation));
	}

	public UndoableEdit toggleArticulationOnSelection(final Articulation articulation) {
		if (!hasSelection() || articulation == null) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<SoundingElement> elements = selectedSoundingElements(staff, model);
		if (elements.isEmpty()) {
			return null;
		}
		final boolean allMatch = elements.stream().allMatch(element -> element.isArticulation(articulation));
		final EditArticulation edit = new EditArticulation(staff, elements, articulation, !allMatch);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public boolean isHairPinOnSelection(final HairPin hairPin) {
		if (!hasSelection() || hairPin == null) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return false;
		}
		final List<SoundingElement> elements = selectedSoundingElements(staff, model);
		return !elements.isEmpty() && elements.stream().allMatch(element -> element.getHairPin() == hairPin);
	}

	public UndoableEdit toggleHairPinOnSelection(final HairPin hairPin) {
		if (!hasSelection() || hairPin == null) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<SoundingElement> elements = selectedSoundingElements(staff, model);
		if (elements.isEmpty()) {
			return null;
		}
		final boolean allMatch = elements.stream().allMatch(element -> element.getHairPin() == hairPin);
		final EditHairPin edit = new EditHairPin(staff, elements, allMatch ? null : hairPin);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit moveSelectionUp() {
		return moveSelection(1);
	}

	public UndoableEdit moveSelectionDown() {
		return moveSelection(-1);
	}

	private UndoableEdit moveSelection(final int delta) {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final int from = staff.getSelectionFrom();
		final int to = staff.getSelectionTo();
		if (from < 0 || to < from) {
			return null;
		}
		final List<VisibleElement> notes = new ArrayList<>();
		final List<VisibleElement> others = new ArrayList<>();
		final List<VisibleElement> rests = new ArrayList<>();
		final List<Bar> barlines = new ArrayList<>();
		for (int viewIndex = from; viewIndex <= to; viewIndex++) {
			final VisibleElement element = modelElementAtViewIndex(staff, model, viewIndex);
			if (element == null) {
				continue;
			}
			if (element instanceof SoundingElement) {
				notes.add(element);
			} else if (element instanceof Rest) {
				rests.add(element);
			} else if (element instanceof final Bar bar) {
				barlines.add(bar);
			} else {
				others.add(element);
			}
		}
		final UndoableEdit edit;
		if (!notes.isEmpty()) {
			final EditMoveSelection move = new EditMoveSelection(this, staff, notes, delta);
			move.execute();
			edit = move;
		} else if (!others.isEmpty()) {
			final EditMoveSelection move = new EditMoveSelection(this, staff, others, delta);
			move.execute();
			edit = move;
		} else if (!rests.isEmpty()) {
			final EditMoveSelection move = new EditMoveSelection(this, staff, rests, delta);
			move.execute();
			edit = move;
		} else if (!barlines.isEmpty()) {
			final EditBarStyle style = new EditBarStyle(staff, barlines, delta);
			style.execute();
			edit = style;
		} else {
			return null;
		}
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	private List<EditTieSelection.Target> computeTieTargets(final List<SoundingElement> elements, final boolean clear,
			final SoundingElement nextAfterSelection) {
		final List<EditTieSelection.Target> result = new ArrayList<>();
		for (int i = 0; i < elements.size(); i++) {
			final SoundingElement element = elements.get(i);
			final boolean[] primary = new boolean[element.getPositionCount()];
			final boolean[] secondary = element instanceof final Chord chord ? new boolean[chord.getPosition2Count()]
					: null;
			if (!clear) {
				final SoundingElement next = i + 1 < elements.size() ? elements.get(i + 1) : nextAfterSelection;
				if (next != null) {
					for (int p = 0; p < primary.length; p++) {
						primary[p] = hasNoteheadPosition(next, element.getPosition(p));
					}
					if (secondary != null && element instanceof final Chord chord) {
						for (int p = 0; p < secondary.length; p++) {
							secondary[p] = hasNoteheadPosition(next, chord.getPosition2(p));
						}
					}
				}
			}
			result.add(new EditTieSelection.Target(primary, secondary));
		}
		return result;
	}

	private static SoundingElement nextTieTarget(final Staff staff, final SoundingElement after) {
		final int start = staff.indexOf(after);
		for (int i = start + 1; i >= 0 && i < staff.getElementsCount(); i++) {
			final VisibleElement element = staff.getElement(i);
			if (element instanceof Rest || element instanceof MultiRestBar) {
				return null;
			}
			if (element instanceof final SoundingElement sounding && !sounding.isGrace()) {
				return sounding;
			}
		}
		return null;
	}

	private static boolean hasTieChanges(final List<SoundingElement> elements,
			final List<EditTieSelection.Target> targets) {
		for (int i = 0; i < elements.size(); i++) {
			final SoundingElement element = elements.get(i);
			final EditTieSelection.Target target = targets.get(i);
			for (int p = 0; p < target.primary().length; p++) {
				if (element.isTieEffective(p) != target.primary()[p]) {
					return true;
				}
			}
			if (target.secondary() != null && element instanceof final Chord chord) {
				for (int p = 0; p < target.secondary().length; p++) {
					if (chord.isTie2Effective(p) != target.secondary()[p]) {
						return true;
					}
				}
			}
		}
		return false;
	}

	private boolean hasNoteheadPosition(final SoundingElement element, final float position) {
		final int n = element.getPositionCount();
		for (int i = 0; i < n; i++) {
			if (element.getPosition(i) == position) {
				return true;
			}
		}
		if (element instanceof final Chord chord) {
			final int n2 = chord.getPosition2Count();
			for (int i = 0; i < n2; i++) {
				if (chord.getPosition2(i) == position) {
					return true;
				}
			}
		}
		return false;
	}

	private List<SoundingElement> selectedSoundingElements(final StaffEditor staff, final Staff model) {
		final int from = staff.getSelectionFrom();
		final int to = staff.getSelectionTo();
		final List<SoundingElement> result = new ArrayList<>();
		if (from < 0 || to < from) {
			return result;
		}
		for (int viewIndex = from; viewIndex <= to; viewIndex++) {
			if (modelElementAtViewIndex(staff, model, viewIndex) instanceof final SoundingElement sounding) {
				result.add(sounding);
			}
		}
		return result;
	}

	private List<RestChord> selectedRestChords(final StaffEditor staff, final Staff model) {
		final int from = staff.getSelectionFrom();
		final int to = staff.getSelectionTo();
		final List<RestChord> result = new ArrayList<>();
		if (from < 0 || to < from) {
			return result;
		}
		for (int viewIndex = from; viewIndex <= to; viewIndex++) {
			if (modelElementAtViewIndex(staff, model, viewIndex) instanceof final RestChord restChord) {
				result.add(restChord);
			}
		}
		return result;
	}

	private List<VisibleElement> selectedRhythmicElements(final StaffEditor staff, final Staff model) {
		final int from = staff.getSelectionFrom();
		final int to = staff.getSelectionTo();
		final List<VisibleElement> result = new ArrayList<>();
		if (from < 0 || to < from) {
			return result;
		}
		for (int viewIndex = from; viewIndex <= to; viewIndex++) {
			final VisibleElement element = modelElementAtViewIndex(staff, model, viewIndex);
			if (element instanceof SoundingElement || element instanceof Rest) {
				result.add(element);
			}
		}
		return result;
	}

	public UndoableEdit toggleTupletOnSelection() {
		if (!hasSelection()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<VisibleElement> elements = selectedRhythmicElements(staff, model);
		final TupletSpec spec = TupletEditPlanner.inferSpec(elements);
		if (spec == null) {
			return null;
		}
		return applyTupletEdit(staff, elements, spec);
	}

	public UndoableEdit toggleTripletOnSelection() {
		return toggleTupletOnSelection(TupletSpec.TRIPLET);
	}

	public UndoableEdit toggleDupletOnSelection() {
		return toggleTupletOnSelection(TupletSpec.DUPLET);
	}

	public UndoableEdit toggleTupletOnSelection(final TupletSpec spec) {
		if (!hasSelection() || spec == null) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final List<VisibleElement> elements = selectedRhythmicElements(staff, model);
		return applyTupletEdit(staff, elements, spec);
	}

	private UndoableEdit applyTupletEdit(final StaffEditor staff, final List<VisibleElement> elements,
			final TupletSpec spec) {
		final List<TupletEditPlanner.Change> changes = TupletEditPlanner.plan(elements, spec);
		if (changes.isEmpty()) {
			return null;
		}
		final EditTuplet edit = new EditTuplet(this, staff, changes);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	private void previewEnteredNote(final StaffEditor staff, final Accidental accidental) {
		final ApplicationOptions options = context.getOptions();
		if (!options.isPlayNotesOnEntry() || !options.getMidiPortUsage().allowsNotesOnEntry()) {
			return;
		}
		if (staff == null) {
			return;
		}
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return;
		}
		final int viewIndex = staff.findInsertionIndex(cursor.getPosition());
		final int modelIndex = modelInsertionIndexAtViewIndex(staff, model, viewIndex);
		final Clef clef = new Clef();
		final KeySignature keySignature = new KeySignature();
		int velocity = 64;
		for (int i = 0; i < modelIndex; i++) {
			final VisibleElement element = model.getElement(i);
			if (element instanceof final Clef currentClef) {
				clef.setType(currentClef.getType());
				clef.setOctaveShift(currentClef.getOctaveShift());
			} else if (element instanceof final KeySignature currentKey) {
				keySignature.copy(currentKey);
			} else if (element instanceof final Dynamic dynamic && dynamic.getStyle() != null) {
				velocity = dynamic.getVelocity();
			}
		}
		final int midiNote = clef.calculateMidiNoteAndUpdateKeySignature(cursor.getPos(), keySignature, accidental);
		context.getMidiNotePreview().preview(model, midiNote, velocity);
	}

	private List<Articulation> entryArticulations() {
		final List<Articulation> result = new ArrayList<>();
		final ToolBarActions toolBar = context.getToolBarActions();
		if (toolBar.isStaccato()) {
			result.add(Articulation.STACCATO);
		}
		if (toolBar.isTenuto()) {
			result.add(Articulation.TENUTO);
		}
		if (toolBar.isAccent()) {
			result.add(Articulation.ACCENT);
		}
		if (toolBar.isStaccatissimo()) {
			result.add(Articulation.STACCATISSIMO);
		}
		if (toolBar.isMarcato()) {
			result.add(Articulation.MARCATO);
		}
		if (toolBar.isGrace()) {
			result.add(Articulation.GRACE);
		}
		return result;
	}

	public UndoableEdit enterNote() {
		LOGGER.debug("ENTER NOTE");
		final StaffEditor staff = staves.get(focusedStaff);
		final NoteDuration duration = noteDurationButtons != null ? noteDurationButtons.getSelectedDuration()
				: NoteDuration.QUARTER;
		final boolean courtesy = noteAccidentalButtons != null && noteAccidentalButtons.isCourtesySelected();
		Accidental accidental = noteAccidentalButtons != null ? noteAccidentalButtons.getSelectedAccidental()
				: Accidental.NATURAL;
		if (courtesy && accidental == null) {
			accidental = Accidental.NATURAL;
		}
		final boolean slur = context.getToolBarActions().isSlur();
		final boolean tie = context.getToolBarActions().isTie();
		final StemDirection stemDirection = context.getToolBarActions().getStemDirection();
		final int dots = context.getToolBarActions().getDots();
		final List<Articulation> articulations = entryArticulations();
		final HairPin hairPin = context.getToolBarActions().getHairPin();
		final UndoableEdit edit;
		if (slur || tie || stemDirection != StemDirection.AUTO || dots != 0 || !articulations.isEmpty()
				|| hairPin != null) {
			final EditAddArticulatedNote result = new EditAddArticulatedNote(this, staff, cursor, duration, accidental,
					courtesy, slur, tie, stemDirection, dots, articulations, hairPin);
			result.execute();
			edit = result;
		} else {
			edit = staff.enterNote(cursor, duration, accidental, courtesy, zoom);
		}
		if (edit != null) {
			addUndo(edit);
			context.getActionRegistry().setActiveEditor(this);
			previewEnteredNote(staff, accidental);
		}
		return edit;
	}

	public UndoableEdit enterChord() {
		LOGGER.debug("ENTER CHORD NOTE");
		final StaffEditor staff = staves.get(focusedStaff);
		final boolean courtesy = noteAccidentalButtons != null && noteAccidentalButtons.isCourtesySelected();
		Accidental accidental = noteAccidentalButtons != null ? noteAccidentalButtons.getSelectedAccidental()
				: Accidental.NATURAL;
		if (courtesy && accidental == null) {
			accidental = Accidental.NATURAL;
		}
		final boolean slur = context.getToolBarActions().isSlur();
		final boolean tie = context.getToolBarActions().isTie();
		final StemDirection stemDirection = context.getToolBarActions().getStemDirection();
		final NoteDuration duration = noteDurationButtons != null ? noteDurationButtons.getSelectedDuration()
				: NoteDuration.QUARTER;
		final UndoableEdit edit = staff.enterChord(cursor, accidental, courtesy, zoom, slur, tie, stemDirection,
				duration);
		if (edit != null) {
			addUndo(edit);
			context.getActionRegistry().setActiveEditor(this);
			previewEnteredNote(staff, accidental);
		}
		return edit;
	}

	public UndoableEdit enterSecondaryChord() {
		LOGGER.debug("ENTER SECONDARY CHORD NOTE");
		final StaffEditor staff = staves.get(focusedStaff);
		final boolean courtesy = noteAccidentalButtons != null && noteAccidentalButtons.isCourtesySelected();
		Accidental accidental = noteAccidentalButtons != null ? noteAccidentalButtons.getSelectedAccidental()
				: Accidental.NATURAL;
		if (courtesy && accidental == null) {
			accidental = Accidental.NATURAL;
		}
		final StemDirection stemDirection = context.getToolBarActions().getStemDirection();
		final NoteDuration duration = noteDurationButtons != null ? noteDurationButtons.getSelectedDuration()
				: NoteDuration.QUARTER;
		final UndoableEdit edit = staff.enterSecondaryChord(cursor, accidental, courtesy, zoom, stemDirection,
				duration);
		if (edit != null) {
			addUndo(edit);
			context.getActionRegistry().setActiveEditor(this);
			previewEnteredNote(staff, accidental);
		}
		return edit;
	}

	public UndoableEdit removeChordNote() {
		LOGGER.debug("REMOVE CHORD NOTE");
		final StaffEditor staff = staves.get(focusedStaff);
		final UndoableEdit edit = staff.removeChordNote(cursor, zoom);
		if (edit != null) {
			addUndo(edit);
			context.getActionRegistry().setActiveEditor(this);
		}
		return edit;
	}

	public UndoableEdit removeLeftElement() {
		LOGGER.debug("REMOVE LEFT ELEMENT");
		final StaffEditor staff = staves.get(focusedStaff);
		final UndoableEdit edit = staff.removeLeftElement(cursor, zoom);
		if (edit != null) {
			addUndo(edit);
			context.getActionRegistry().setActiveEditor(this);
		}
		return edit;
	}

	public UndoableEdit insertElement(final VisibleElement element) {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			LOGGER.debug("no focused staff");
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		final int viewIndex = staff.findInsertionIndex(cursor.getPosition());
		final int modelIndex = modelInsertionIndexAtViewIndex(staff, model, viewIndex);
		final EditElement edit = new EditElement(staff, modelIndex, null, element, true,
				() -> moveCursorAfterInserted(modelIndex));
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	private void moveCursorAfterInserted(final int modelIndex) {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null || modelIndex < 0 || modelIndex >= model.getElementsCount()) {
			return;
		}
		final MusicalElement inserted = staff.findViewElement(model.getElement(modelIndex));
		if (inserted == null) {
			return;
		}
		int viewIndex = -1;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) == inserted) {
				viewIndex = i;
				break;
			}
		}
		double target = staff.getNextPosition(inserted.getPosition());
		if (target <= inserted.getPosition()) {
			for (int i = viewIndex + 1; i < staff.getElementsCount(); i++) {
				final double position = staff.getElement(i).getPosition();
				if (position > inserted.getPosition()) {
					target = position;
					break;
				}
			}
		}
		if (target <= inserted.getPosition()) {
			target = inserted.getPosition() + inserted.getPreferredWidth(false, zoom);
		}
		cursor.setPosition(staff, target, zoom);
	}

	public UndoableEdit insertNote() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final NoteDuration duration = noteDurationButtons != null ? noteDurationButtons.getSelectedDuration()
				: NoteDuration.QUARTER;
		final Accidental accidental = noteAccidentalButtons != null ? noteAccidentalButtons.getSelectedAccidental()
				: Accidental.NATURAL;
		final NoteDialog dialog = new NoteDialog(SwingUtilities.getWindowAncestor(this), null, cursor.getPos(), duration,
				accidental);
		if (!dialog.showDialog()) {
			return null;
		}
		final VisibleElement element = dialog.getElement();
		element.setColor(getEntryItemColor());
		if (element instanceof final SoundingElement soundingElement) {
			soundingElement.setNoteheadShape(getEntryNoteheadShape());
		}
		if (element instanceof final SoundingElement sounding) {
			if (noteAccidentalButtons != null && noteAccidentalButtons.isCourtesySelected()) {
				applyCourtesy(sounding);
			}
			if (context.getToolBarActions().isSlur()) {
				sounding.setSlur(true);
			}
			if (context.getToolBarActions().isTie()) {
				sounding.setAllTies(true);
			}
			final StemDirection stemDirection = context.getToolBarActions().getStemDirection();
			if (stemDirection != StemDirection.AUTO) {
				sounding.setStemDirection(stemDirection);
			}
			final int dots = context.getToolBarActions().getDots();
			if (dots != 0 && sounding.getDuration() != null) {
				sounding.getDuration().setDotted(dots);
			}
			for (final Articulation articulation : entryArticulations()) {
				sounding.addArticulation(articulation);
			}
			final HairPin hairPin = context.getToolBarActions().getHairPin();
			if (hairPin != null) {
				sounding.setHairPin(hairPin);
			}
		}
		return insertElement(element);
	}

	private static void applyCourtesy(final SoundingElement sounding) {
		for (int i = 0; i < sounding.getPositionCount(); i++) {
			if (sounding.getAccidental(i) == null) {
				sounding.replaceAccidental(i, Accidental.NATURAL);
			}
			sounding.replaceCourtesyAccidental(i, true);
		}
		if (sounding instanceof final Chord chord) {
			for (int i = 0; i < chord.getPosition2Count(); i++) {
				if (chord.getAccidental2(i) == null) {
					chord.replaceAccidental2(i, Accidental.NATURAL);
				}
				chord.replaceCourtesyAccidental2(i, true);
			}
		}
	}

	public UndoableEdit enterRest() {
		LOGGER.debug("ENTER REST");
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final NoteDuration duration = noteDurationButtons != null ? noteDurationButtons.getSelectedDuration()
				: NoteDuration.QUARTER;
		final int dots = context.getToolBarActions().getDots();
		final EditAddRest edit = new EditAddRest(staff, cursor, duration, dots, zoom);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit insertRest() {
		return enterRest();
	}

	public UndoableEdit insertRest(final Rest rest) {
		return insertElement(rest);
	}

	public UndoableEdit insertBarLine() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		final int viewIndex = staff.findInsertionIndex(cursor.getPosition());
		final int modelIndex = modelInsertionIndexAtViewIndex(staff, model, viewIndex);
		if (model != null && modelIndex >= model.getElementsCount()) {
			return null;
		}
		return insertElement(new Bar());
	}

	public UndoableEdit insertDecoratedBarLine() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final BarDialog dialog = new BarDialog(SwingUtilities.getWindowAncestor(this), null);
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public UndoableEdit insertMultiRestBar() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final MultiRestBarDialog dialog = new MultiRestBarDialog(SwingUtilities.getWindowAncestor(this), null);
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public boolean canDeleteStaff() {
		return focusedStaff >= 0 && focusedStaff < staves.size() && score.getStaffCount() > 1;
	}

	public boolean canMoveStaffUp() {
		return focusedStaff > 0 && focusedStaff < staves.size();
	}

	public boolean canMoveStaffDown() {
		return focusedStaff >= 0 && focusedStaff < staves.size() - 1;
	}

	public UndoableEdit appendStaff() {
		final int index = score.getStaffCount();
		final Staff staff = new Staff();
		final EditStaff edit = new EditStaff(this, EditStaff.Mode.ADD, staff, index, -1, focusedStaff);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit removeFocusedStaff() {
		if (!canDeleteStaff()) {
			return null;
		}
		final int index = focusedStaff;
		final Staff staff = score.getStaff(index);
		final EditStaff edit = new EditStaff(this, EditStaff.Mode.REMOVE, staff, index, -1, index);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit moveFocusedStaff(final int delta) {
		if (delta == 0 || focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final int target = focusedStaff + delta;
		if (target < 0 || target >= score.getStaffCount()) {
			return null;
		}
		final EditStaff edit = new EditStaff(this, EditStaff.Mode.MOVE, score.getStaff(focusedStaff), focusedStaff,
				target, focusedStaff);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	void focusStaffIndex(final int index) {
		if (index >= 0 && index < staves.size()) {
			setFocusedStaff(index);
		}
	}

	public UndoableEdit insertClef() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		new InsertChoicePopup<>(InsertChoices.clefRows(context), 235, 52, this::insertElement).show(this);
		return null;
	}

	public UndoableEdit insertDynamic() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final DynamicDialog dialog = new DynamicDialog(SwingUtilities.getWindowAncestor(this), null, cursor.getPos());
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public UndoableEdit insertDynamicVariance() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final DynamicVarianceDialog dialog = new DynamicVarianceDialog(SwingUtilities.getWindowAncestor(this), null,
				cursor.getPos());
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public UndoableEdit insertMpc() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final MpcDialog dialog = new MpcDialog(SwingUtilities.getWindowAncestor(this), null, cursor.getPos());
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public void gotoBar() {
		final String input = JOptionPane.showInputDialog(SwingUtilities.getWindowAncestor(this), "Bar number:",
				"Go to Bar", JOptionPane.PLAIN_MESSAGE);
		if (input == null || input.isBlank()) {
			return;
		}
		try {
			gotoBar(Integer.parseInt(input.trim()));
		} catch (final NumberFormatException ex) {
			JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this), "Invalid bar number: " + input,
					"Go to Bar", JOptionPane.WARNING_MESSAGE);
		}
	}

	public boolean gotoBar(final int barNumber) {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return false;
		}
		final List<Integer> numbers = barsHeader.getBarNumbers();
		for (int i = 0; i < numbers.size(); i++) {
			if (numbers.get(i) == barNumber) {
				final StaffEditor staff = staves.get(focusedStaff);
				final double target = staff.getNextPosition(barsHeader.getBarPosition(i));
				cursor.setPos(0, zoom);
				cursor.setPosition(staff, target, zoom);
				return true;
			}
		}
		return false;
	}

	public UndoableEdit insertFlowDirection() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final FlowDialog dialog = new FlowDialog(SwingUtilities.getWindowAncestor(this), null);
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public UndoableEdit insertMarker() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final MarkerDialog dialog = new MarkerDialog(SwingUtilities.getWindowAncestor(this), null);
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public UndoableEdit insertBoundary() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final BoundaryDialog dialog = new BoundaryDialog(SwingUtilities.getWindowAncestor(this), null);
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public UndoableEdit insertKeySignature() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		new InsertChoicePopup<>(InsertChoices.keySignatureRows(context), 145, 74, this::insertElement).show(this);
		return null;
	}

	public UndoableEdit insertUserObject() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final List<PluginDescriptor> descriptors = new ArrayList<>();
		for (final PluginDescriptor descriptor : context.getPluginCatalog().getDescriptors(score)) {
			if (descriptor.isAvailable() && context.getPluginCatalog().isEnabled(descriptor.getObjectType())) {
				descriptors.add(descriptor);
			}
		}
		if (descriptors.isEmpty()) {
			JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this),
					"No enabled custom object plugins found.\nUse Tools > Manage Objects and configure a Plugins Folder.",
					"Insert Object", JOptionPane.INFORMATION_MESSAGE);
			return null;
		}
		final InsertObjectDialog chooser = new InsertObjectDialog(SwingUtilities.getWindowAncestor(this), descriptors);
		final String type = chooser.showDialog();
		if (type == null) {
			return null;
		}
		final UserObject object = new UserObject();
		object.setObjectType(type);
		context.getPluginRuntime().create(object);
		final UserObjectDialog dialog = new UserObjectDialog(SwingUtilities.getWindowAncestor(this), context, object);
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public UndoableEdit insertText() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final TextDialog dialog = new TextDialog(SwingUtilities.getWindowAncestor(this), null, cursor.getPos());
		if (!dialog.showDialog()) {
			return null;
		}
		return insertText(dialog.getElement());
	}

	public UndoableEdit insertText(final Text text) {
		if (focusedStaff < 0 || focusedStaff >= staves.size() || text == null) {
			return null;
		}
		return insertElement(text);
	}

	public UndoableEdit editFileInfo() {
		final FileInfoDialog dialog = new FileInfoDialog(SwingUtilities.getWindowAncestor(this),
				score.getProperties().getSongInfo());
		if (!dialog.showDialog()) {
			return null;
		}
		return editFileInfo(dialog.getSongInfo());
	}

	public UndoableEdit editFileInfo(final SongInfo updated) {
		if (updated == null) {
			return null;
		}
		final EditSongInfo edit = new EditSongInfo(score, score.getProperties().getSongInfo(), updated);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit editPageSetup() {
		final PageSetupDialog dialog = new PageSetupDialog(SwingUtilities.getWindowAncestor(this), score);
		if (!dialog.showDialog()) {
			return null;
		}
		return editPageSetup(dialog.getPageSetup(), dialog.getStaffVisibility());
	}

	public UndoableEdit editPrintPageFormat(final PageFormatMode mode, final PaperFormat format) {
		final PageSetup current = getPageSetup();
		if (current.getPageFormatMode() == mode && current.getPaperFormat().equals(format)) {
			return null;
		}
		final PageSetup updated = current.copy();
		updated.setPageFormatMode(mode);
		updated.setPaperFormat(format);
		final boolean[] visible = new boolean[score.getStaffCount()];
		for (int i = 0; i < score.getStaffCount(); i++) {
			visible[i] = score.getStaff(i).getProperties().isVisible();
		}
		return editPageSetup(updated, visible);
	}

	public long getCursorTick() {
		if (staves.isEmpty()) {
			return 0;
		}
		final int focus = Math.max(0, Math.min(focusedStaff, staves.size() - 1));
		return Math.max(0, staves.get(focus).getInsertionStartTime(cursor.getPosition()));
	}

	public Path getSourcePath() {
		return sourcePath;
	}

	public void setSourcePath(final Path sourcePath) {
		this.sourcePath = sourcePath;
	}

	/**
	 * Default PDF export destination: sibling of the current source file, or in
	 * the current directory for unsaved scores, named after the source/score title.
	 */
	public Path defaultPdfExportPath() {
		if (sourcePath != null && sourcePath.getFileName() != null) {
			return sourcePath.toAbsolutePath().resolveSibling(
					PrintJobRunner.pdfFileNameFor(sourcePath.getFileName().toString()));
		}
		return context.getCurrentDirectory().toPath().resolve(PrintJobRunner.pdfFileNameFor(getName()));
	}

	public void exportPdf() {
		final Component parent = SwingUtilities.getWindowAncestor(this) == null ? this
				: SwingUtilities.getWindowAncestor(this);
		final Path target = PdfExportRunner.chooseTarget(parent, defaultPdfExportPath(),
				context.getCurrentDirectory());
		if (target == null) {
			return;
		}
		final PrintPreviewModel model = new PrintPreviewModel(score, context, getCursorTick());
		final PrintSettings settings = model.getSettings();
		final PrintView view;
		try {
			view = model.buildView();
		} catch (final RuntimeException ex) {
			LOGGER.error("Could not build print view", ex);
			JOptionPane.showMessageDialog(parent, ex.getMessage() == null ? "Could not build print view" : ex.getMessage(),
					"Export PDF", JOptionPane.ERROR_MESSAGE);
			return;
		}
		PdfExportRunner.exportViewAsync(parent, view, settings, target);
	}

	public void showPrintPreview() {
		final PrintPreviewDialog dialog = new PrintPreviewDialog(SwingUtilities.getWindowAncestor(this), this, context,
				getCursorTick());
		dialog.showDialog();
	}

	public void printScore() {
		final PrintPreviewModel model = new PrintPreviewModel(score, context, getCursorTick());
		final PrintSettings settings = model.getSettings();
		final PrintView view;
		try {
			view = model.buildView();
		} catch (final RuntimeException ex) {
			LOGGER.error("Could not build print view", ex);
			return;
		}
		final Window parent = SwingUtilities.getWindowAncestor(this);
		new SwingWorker<PrintDocument, Void>() {
			@Override
			protected PrintDocument doInBackground() {
				return PrintDocumentPaginator.paginate(view, settings, () -> isCancelled());
			}

			@Override
			protected void done() {
				if (isCancelled()) {
					return;
				}
				try {
					final PrintDocument document = get();
					if (document != null) {
						PrintJobRunner.printInteractive(parent, document, settings, getName());
					}
				} catch (final InterruptedException ex) {
					Thread.currentThread().interrupt();
				} catch (final ExecutionException ex) {
					LOGGER.error("Print preparation failed", ex.getCause());
				}
			}
		}.execute();
	}

	public UndoableEdit editPageSetup(final PageSetup updated, final boolean[] visible) {
		if (updated == null) {
			return null;
		}
		final PageSetup previous = score.getProperties().getPageSetup().copy();
		final boolean[] previousVisible = new boolean[score.getStaffCount()];
		for (int i = 0; i < score.getStaffCount(); i++) {
			previousVisible[i] = score.getStaff(i).getProperties().isVisible();
		}
		final boolean[] newVisible = visible == null ? previousVisible : visible;
		final EditPageSetup edit = new EditPageSetup(this, score, previous, updated, previousVisible, newVisible);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit insertTempo() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final TempoDialog dialog = new TempoDialog(SwingUtilities.getWindowAncestor(this), null, cursor.getPos());
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public UndoableEdit insertTempoVariance() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final TempoVarianceDialog dialog = new TempoVarianceDialog(SwingUtilities.getWindowAncestor(this), null,
				cursor.getPos());
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public UndoableEdit insertInstrumentChange() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final InstrumentChangeDialog dialog = new InstrumentChangeDialog(SwingUtilities.getWindowAncestor(this), null,
				context, cursor.getPos());
		if (!dialog.showDialog()) {
			return null;
		}
		return insertElement(dialog.getElement());
	}

	public UndoableEdit insertTimeSignature() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		new InsertChoicePopup<>(InsertChoices.timeSignatureRows(context), 110, 76, this::insertTimeSignatureChoice)
				.show(this);
		return null;
	}

	private void insertTimeSignatureChoice(final InsertChoices.TimeChoice choice) {
		if (choice.custom()) {
			final TimeSignatureDialog dialog = new TimeSignatureDialog(SwingUtilities.getWindowAncestor(this), null);
			if (dialog.showDialog()) {
				insertElement(dialog.getElement());
			}
		} else {
			insertElement(choice.element());
		}
	}

	public UndoableEdit insertSpecialEnding() {
		LOGGER.debug("INSERT SPECIAL ENDING");
		LOGGER.debug("focusedStaff={}, staves={}", focusedStaff, staves.size());
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			LOGGER.debug("no focused staff");
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final SpecialEndingDialog dialog = new SpecialEndingDialog(SwingUtilities.getWindowAncestor(this), null);
		if (!dialog.showDialog()) {
			return null;
		}
		final int viewIndex = staff.findInsertionIndex(cursor.getPosition());
		final int modelIndex = modelInsertionIndexAtViewIndex(staff, staff.getModelStaff(), viewIndex);
		final EditSpecialEnding edit = new EditSpecialEnding(staff, modelIndex, null, dialog.getEnding(), true);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit insertSustainPedal() {
		LOGGER.debug("INSERT SUSTAIN PEDAL");
		LOGGER.debug("focusedStaff={}, staves={}", focusedStaff, staves.size());
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			LOGGER.debug("no focused staff");
			return null;
		}
		final SustainPedalDialog dialog = new SustainPedalDialog(SwingUtilities.getWindowAncestor(this), cursor.getPos());
		if (!dialog.showDialog()) {
			return null;
		}
		return insertSustainPedal(dialog.getPedal());
	}

	public UndoableEdit insertSustainPedal(final SustainPedal.Status status) {
		final SustainPedal sustain = new SustainPedal();
		sustain.setStatus(status);
		sustain.setPosition(0, cursor.getPos());
		sustain.setWide(true);
		return insertSustainPedal(sustain);
	}

	public UndoableEdit insertSustainPedal(final SustainPedal sustain) {
		LOGGER.debug("INSERT SUSTAIN PEDAL status={}", sustain.getStatus());
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			LOGGER.debug("no focused staff");
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final int viewIndex = staff.findInsertionIndex(cursor.getPosition());
		final Staff model = staff.getModelStaff();
		final int modelIndex = modelInsertionIndexAtViewIndex(staff, model, viewIndex);
		final EditSustainPedal edit = new EditSustainPedal(staff, modelIndex, sustain);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit editSelectedElementProperties() {
		LOGGER.debug("EDIT SELECTED ELEMENT PROPERTIES");
		LOGGER.debug("focusedStaff={}, staves={}", focusedStaff, staves.size());
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			LOGGER.debug("no focused staff");
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		LOGGER.debug("selection={}/{} anchor={} end={}", staff.hasSelection(), staff.getElementsCount(),
				staff.getSelectionAnchor(), staff.getSelectionEnd());
		if (!staff.hasSelection()) {
			LOGGER.debug("no selection: editing staff properties");
			return editStaffProperties();
		}
		final int anchor = staff.getSelectionAnchor();
		final int end = staff.getSelectionEnd();
		final int selectedIndex;
		if (anchor == end) {
			selectedIndex = anchor;
		} else if (Math.abs(anchor - end) == 1) {
			selectedIndex = end;
		} else {
			LOGGER.debug("selection is not a single element: [{}..{}]", anchor, end);
			return null;
		}
		LOGGER.debug("selected index={}", selectedIndex);
		if (selectedIndex < 0 || selectedIndex >= staff.getElementsCount()) {
			LOGGER.debug("selected index out of range");
			return null;
		}
		LOGGER.debug("selected element={}", staff.getElement(selectedIndex).getClass().getSimpleName());
		final MusicalElement selected = staff.getElement(selectedIndex);
		final VisibleElement modelElement = selected.getModelElement();
		if (modelElement == null) {
			LOGGER.debug("selected element is not editable");
			return null;
		}
		final ElementDialog dialog = createElementDialog(modelElement);
		if (dialog == null) {
			LOGGER.debug("no dialog for selected element");
			return null;
		}
		if (!dialog.showDialog()) {
			return null;
		}
		return replaceElement(selected, dialog.getElement());
	}

	public UndoableEdit editLyrics() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final LyricsDialog dialog = new LyricsDialog(SwingUtilities.getWindowAncestor(this),
				staff.getModelStaff().getLyrics());
		if (!dialog.showDialog()) {
			return null;
		}
		return editLyrics(staff, dialog.getLyrics());
	}

	public UndoableEdit editLyrics(final Lyrics updated) {
		if (focusedStaff < 0 || focusedStaff >= staves.size() || updated == null) {
			return null;
		}
		return editLyrics(staves.get(focusedStaff), updated);
	}

	private UndoableEdit editLyrics(final StaffEditor staff, final Lyrics updated) {
		final Lyrics previous = staff.getModelStaff().getLyrics().copy();
		final EditLyrics edit = new EditLyrics(staff, previous, updated);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit editStaffProperties() {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final Staff model = staves.get(focusedStaff).getModelStaff();
		if (model == null) {
			return null;
		}
		final StaffPropertiesDialog dialog = new StaffPropertiesDialog(SwingUtilities.getWindowAncestor(this), model,
				collectStaffGroups(), collectMidiDevices(), context);
		if (!dialog.showDialog()) {
			return null;
		}
		return editStaffProperties(dialog.getSettings());
	}

	public UndoableEdit editStaffProperties(final StaffSettings updated) {
		if (focusedStaff < 0 || focusedStaff >= staves.size() || updated == null) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final Staff model = staff.getModelStaff();
		if (model == null) {
			return null;
		}
		final StaffSettings previous = new StaffSettings(model);
		final EditStaffProperties edit = new EditStaffProperties(staff, previous, updated);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	private List<String> collectStaffGroups() {
		final List<String> result = new ArrayList<>();
		for (int i = 0; i < score.getStaffCount(); i++) {
			final String group = score.getStaff(i).getGroup();
			if (group != null && !group.isBlank() && !result.contains(group)) {
				result.add(group);
			}
		}
		return result;
	}

	private List<String> collectMidiDevices() {
		final String[] used = context.getOptions().getCollection(ApplicationOptions.USED_MIDI_DEVICES);
		if (used != null && used.length > 0) {
			return List.of(used);
		}
		final List<String> result = new ArrayList<>();
		context.getMidiDriver().listOutputPorts().forEach(info -> result.add(info.name()));
		return result;
	}

	private ElementDialog createElementDialog(final VisibleElement modelElement) {
		final Window parent = SwingUtilities.getWindowAncestor(this);
		if (modelElement instanceof final Text text) {
			return new TextDialog(parent, text);
		}
		if (modelElement instanceof final UserObject userObject) {
			boolean preservesWidth = false;
			if (focusedStaff >= 0 && focusedStaff < staves.size()) {
				final MusicalElement view = staves.get(focusedStaff).findViewElement(userObject);
				if (view instanceof final UserObjectElement element) {
					preservesWidth = element.getReservedWidthUnits() > 0;
				}
			}
			return new UserObjectDialog(parent, context, userObject, preservesWidth);
		}
		if (modelElement instanceof final Ending ending) {
			return new SpecialEndingDialog(parent, ending);
		}
		if (modelElement instanceof final SustainPedal pedal) {
			return new SustainPedalDialog(parent, pedal);
		}
		if (modelElement instanceof final Chord chord) {
			return new NoteDialog(parent, chord, 0f, NoteDuration.QUARTER, Accidental.NATURAL);
		}
		if (modelElement instanceof final Note note) {
			return new NoteDialog(parent, note, 0f, NoteDuration.QUARTER, Accidental.NATURAL);
		}
		if (modelElement instanceof final Rest rest) {
			return new RestDialog(parent, rest);
		}
		if (modelElement instanceof final Dynamic dynamic) {
			return new DynamicDialog(parent, dynamic);
		}
		if (modelElement instanceof final DynamicVariance dynamicVariance) {
			return new DynamicVarianceDialog(parent, dynamicVariance);
		}
		if (modelElement instanceof final Tempo tempo) {
			return new TempoDialog(parent, tempo);
		}
		if (modelElement instanceof final TempoVariance tempoVariance) {
			return new TempoVarianceDialog(parent, tempoVariance);
		}
		if (modelElement instanceof final Mpc mpc) {
			return new MpcDialog(parent, mpc);
		}
		if (modelElement instanceof final InstrumentChange instrumentChange) {
			return new InstrumentChangeDialog(parent, instrumentChange, context);
		}
		if (modelElement instanceof final Clef clef) {
			return new ClefDialog(parent, clef);
		}
		if (modelElement instanceof final KeySignature keySignature) {
			return new KeySignatureDialog(parent, keySignature);
		}
		if (modelElement instanceof final TimeSignature timeSignature) {
			return new TimeSignatureDialog(parent, timeSignature);
		}
		if (modelElement instanceof final MultiRestBar multiRestBar) {
			return new MultiRestBarDialog(parent, multiRestBar);
		}
		if (modelElement instanceof final Bar bar) {
			return new BarDialog(parent, bar);
		}
		if (modelElement instanceof final Boundary boundary) {
			return new BoundaryDialog(parent, boundary);
		}
		if (modelElement instanceof final Marker marker) {
			return new MarkerDialog(parent, marker);
		}
		if (modelElement instanceof final Flow flow) {
			return new FlowDialog(parent, flow);
		}
		return null;
	}

	public UndoableEdit replaceElement(final MusicalElement selected, final VisibleElement updated) {
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final VisibleElement existing = selected.getModelElement();
		if (existing == null) {
			return null;
		}
		final int modelIndex = staff.getModelStaff().indexOf(existing);
		if (modelIndex < 0) {
			return null;
		}
		final EditElement edit = new EditElement(staff, modelIndex, existing, updated, false);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit editSustainPedal(final SustainPedalElement sustainElement, final SustainPedal updated) {
		LOGGER.debug("EDIT SUSTAIN PEDAL status={}", updated.getStatus());
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return null;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final SustainPedal existing = sustainElement.getModelPedal();
		final int modelIndex = staff.getModelStaff().indexOf(existing);
		if (modelIndex < 0) {
			return null;
		}
		final EditSustainPedal edit = new EditSustainPedal(staff, modelIndex, existing, updated, false);
		edit.execute();
		addUndo(edit);
		context.getActionRegistry().setActiveEditor(this);
		return edit;
	}

	public UndoableEdit editSustainPedal(final SustainPedalElement sustainElement, final SustainPedal.Status newStatus) {
		final SustainPedal existing = sustainElement.getModelPedal();
		final SustainPedal updated = new SustainPedal();
		updated.setStatus(newStatus);
		updated.setWide(existing.isWide());
		updated.setVisibility(existing.getVisibility());
		updated.setColor(existing.getColor());
		final int positionCount = existing.getPositionCount();
		for (int i = 0; i < positionCount; i++) {
			updated.setPosition(i, existing.getPosition(i));
		}
		return editSustainPedal(sustainElement, updated);
	}

	private void mouseWheelMoved(final MouseWheelEvent e) {
		if (!e.isControlDown() || e.getWheelRotation() == 0) {
			return;
		}
		if (e.getWheelRotation() < 0) {
			zoomInAt(e.getX(), e.getY());
		} else {
			zoomOutAt(e.getX(), e.getY());
		}
		e.consume();
	}

	public void editZoom() {
		if (SwingUtilities.isEventDispatchThread()) {
			openZoomDialog();
		} else {
			SwingUtilities.invokeLater(this::openZoomDialog);
		}
	}

	private void openZoomDialog() {
		final EditorZoomDialog dialog = new EditorZoomDialog(SwingUtilities.getWindowAncestor(this), zoomLevel);
		if (dialog.showDialog()) {
			setZoomLevel(dialog.getSelectedLevel());
		}
	}

	public void setZoom(final double zoom) {
		final int target = baseZoom > 0 ? ZoomLevels.nearest(zoom / baseZoom) : zoomLevel;
		if (target != zoomLevel) {
			setZoomLevel(target);
		}
	}

	public void setZoomLevel(final int level) {
		final int target = ZoomLevels.clamp(level);
		if (target == zoomLevel) {
			return;
		}
		final int previous = zoomLevel;
		final EditZoom edit = new EditZoom(this, previous, target);
		edit.execute();
		addUndo(edit);
	}

	void applyZoomLevel(final int level) {
		zoomLevel = ZoomLevels.clamp(level);
		zoom = baseZoom * ZoomLevels.factor(zoomLevel);
		score.getProperties().getPageSetup().setZoom(zoomLevel);
		computePreferredSize();
		repaint();
	}

	public void setZoomLevel(final int level, final int mouseX, final int mouseY) {
		final int target = ZoomLevels.clamp(level);
		if (target == zoomLevel) {
			return;
		}
		final double oldZoom = zoom;
		final double newZoom = baseZoom * ZoomLevels.factor(target);
		viewportAnchorController.prepareZoom(oldZoom, newZoom, mouseX, mouseY);
		setZoomLevel(target);
	}

	public int getZoomLevel() {
		return zoomLevel;
	}

	public int getZoomPercent() {
		return ZoomLevels.percent(zoomLevel);
	}

	public void zoomIn() {
		setZoomLevel(zoomLevel + 1);
	}

	public void zoomOut() {
		setZoomLevel(zoomLevel - 1);
	}

	public void resetZoom() {
		setZoomLevel(ZoomLevels.DEFAULT);
	}

	private void zoomInAt(final int mouseX, final int mouseY) {
		setZoomLevel(zoomLevel + 1, mouseX, mouseY);
	}

	private void zoomOutAt(final int mouseX, final int mouseY) {
		setZoomLevel(zoomLevel - 1, mouseX, mouseY);
	}

	public NoteDurationButtons getNoteDurationButtons() {
		return noteDurationButtons;
	}

	public NoteAccidentalButtons getNoteAccidentalButtons() {
		return noteAccidentalButtons;
	}

	public ScoreEditor(final String name, final Score score, final ApplicationContext context,
			final MainMenuBar menubar, final NoteDurationButtons noteDurationButtons,
			final NoteAccidentalButtons noteAccidentalButtons) {
		layoutScheduler = new ScoreEditorLayoutScheduler(this);
		viewportAnchorController = new ViewportAnchorController(this);
		playbackHighlightController = new PlaybackHighlightController(this);
		this.context = context;
		this.score = score != null ? score : newBlankScore();
		scoreFonts = new ScoreFonts(this.score.getProperties().getPageSetup());
		baseZoom = scoreFonts.getBaseZoom();
		final int savedZoom = this.score.getProperties().getPageSetup().getZoom();
		zoomLevel = savedZoom > 0 ? ZoomLevels.clamp(savedZoom) : ZoomLevels.DEFAULT;
		this.score.getProperties().getPageSetup().setZoom(zoomLevel);
		zoom = baseZoom * ZoomLevels.factor(zoomLevel);
		barsHeader = new ScoreEditorBarsHeader(context, this);
		stavesHeader = new ScoreEditorStavesHeader(context, this);
		cursor = new Cursor(context, this);
		this.noteDurationButtons = noteDurationButtons;
		this.noteAccidentalButtons = noteAccidentalButtons;

		rebuilding = true;
		try {
			new NoteEditorBuider(context, this).fillEditor(this.score);
		} finally {
			rebuilding = false;
		}
		pendingInitialCaret = initialCaretFromScore();
		final int initialFocus = pendingInitialCaret != null ? pendingInitialCaret.staff()
				: (staves.isEmpty() ? -1 : Math.min(Math.max(focusedStaff, 0), staves.size() - 1));
		if (initialFocus >= 0) {
			focusedStaff = initialFocus;
			focusStaff(initialFocus);
		} else {
			focusedStaff = -1;
		}

		setName(name);
		setLayout(null);
		setBackground(ThemeColor.EDITOR_INACTIVE_BACKGROUND.getColor());
		setForeground(ThemeColor.INACTIVE_STAFF.getColor());
		setOpaque(true);
		setFocusable(true);
		setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, Collections.emptySet());
		setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, Collections.emptySet());
		setPreferredSize(new Dimension(0, 0));

		context.installKeyboardActions(getInputMap(JComponent.WHEN_FOCUSED), getActionMap());

		addMouseWheelListener(this::mouseWheelMoved);
		addMouseListener(new MouseAdapter() {
			@Override
			public void mousePressed(final MouseEvent e) {
				requestFocusInWindow();
				if (e.isPopupTrigger()) {
					showPluginPopup(e);
					return;
				}
				final int modifiers = InputEvent.SHIFT_DOWN_MASK | InputEvent.CTRL_DOWN_MASK | InputEvent.ALT_DOWN_MASK
						| InputEvent.META_DOWN_MASK | InputEvent.ALT_GRAPH_DOWN_MASK;
				if (SwingUtilities.isLeftMouseButton(e) && (e.getModifiersEx() & modifiers) == 0) {
					positionCursorFromClick(e.getX(), e.getY());
					dragSelectStaff = null;
					dragSelectMoved = false;
					if (focusedStaff >= 0 && focusedStaff < staves.size()) {
						final StaffEditor staff = staves.get(focusedStaff);
						if (containsStaffY(staff, e.getY())) {
							dragSelectStaff = staff;
							dragSelectStartX = e.getX() - staff.getX();
						}
					}
				}
			}

			@Override
			public void mouseDragged(final MouseEvent e) {
				if (dragSelectStaff != null) {
					dragSelectStaff.selectByMouseRange(dragSelectStartX, e.getX() - dragSelectStaff.getX());
					dragSelectMoved = true;
				}
			}

			@Override
			public void mouseReleased(final MouseEvent e) {
				dragSelectStaff = null;
				dragSelectMoved = false;
				if (e.isPopupTrigger()) {
					showPluginPopup(e);
				}
			}
		});
		addMouseMotionListener(new MouseAdapter() {
			@Override
			public void mouseDragged(final MouseEvent e) {
				if (dragSelectStaff != null) {
					dragSelectStaff.selectByMouseRange(dragSelectStartX, e.getX() - dragSelectStaff.getX());
					dragSelectMoved = true;
				}
			}
		});

		addFocusListener(new FocusAdapter() {
			@Override
			public void focusGained(final FocusEvent e) {
				LOGGER.debug("Focused editor: {}", name);
				context.getActionRegistry().setActiveEditor(ScoreEditor.this);
			}
		});
		addComponentListener(new ComponentAdapter() {
			@Override
			public void componentResized(final ComponentEvent e) {
				tryRevealPointer();
			}

			@Override
			public void componentShown(final ComponentEvent e) {
				tryRevealPointer();
			}
		});

		undoManager.setLimit(255);
		cleanUndoTop = undoManager.undoTop();

		// Initialize the cursor before layout starts: layout mutates element positions
		// on the worker thread, and snapping the cursor to them here would race it.
		cursor.setPos(0, zoom);
		if (focusedStaff >= 0 && focusedStaff < staves.size()) {
			cursor.restorePosition(staves.get(focusedStaff), 0, zoom);
		}
		cursor.start();
		pointerRevealPending = true;

		computePreferredSize();
	}

	private static Score newBlankScore() {
		final Score result = new Score("Macchiato-gui");
		result.addStaff(new Staff());
		return result;
	}

	public Score getScore() {
		return score;
	}

	public ScoreFonts getScoreFonts() {
		return scoreFonts;
	}

	public double getBaseZoom() {
		return baseZoom;
	}

	Cursor getScoreCursor() {
		return cursor;
	}

	public PageSetup getPageSetup() {
		return score.getProperties().getPageSetup();
	}

	@Override
	public SongInfo getSongInfo() {
		return score.getProperties().getSongInfo();
	}

	/**
	 * Force an initial off-EDT layout pass so the first interactive edit does not
	 * race the background solver. Call from a worker thread, not the EDT.
	 */
	public void warmUpLayout() {
		layoutScheduler.warmUpLayout();
	}

	public List<StaffEditor> getStaves() {
		return staves;
	}

	int getFocusedStaffIndex() {
		return focusedStaff;
	}

	ScoreEditorBarsHeader getBarsHeaderComponent() {
		return barsHeader;
	}

	/**
	 * Resolve the configured playback start mode against the focused staff cursor.
	 */
	public long getPlaybackStartTick(final PlayFrom playFrom) {
		if (staves.isEmpty()) {
			return 0;
		}
		final int focus = Math.max(0, Math.min(focusedStaff, staves.size() - 1));
		final StaffEditor staff = staves.get(focus);
		final long insertionTick = staff.getInsertionStartTime(cursor.getPosition());
		return PlaybackStartResolver.resolve(playFrom, insertionTick, staff.getMeasureStartTicks());
	}

	public MgzUiState snapshotUiState() {
		final List<MgzSelection> selections = new ArrayList<>();
		for (int i = 0; i < staves.size(); i++) {
			final StaffEditor staff = staves.get(i);
			if (staff.hasSelection()) {
				selections.add(new MgzSelection(i, Math.min(staff.getSelectionAnchor(), staff.getSelectionEnd()),
						Math.max(staff.getSelectionAnchor(), staff.getSelectionEnd())));
			}
		}
		final int focus = focusedStaff >= 0 ? focusedStaff : 0;
		return new MgzUiState(context.getToolBarActions().isViewerMode(),
				new MgzCaret(focus, cursor.getPosition(), cursor.getPos(), null), selections);
	}

	public void restoreUiState(final MgzUiState state) {
		if (state == null || staves.isEmpty()) {
			return;
		}
		pendingInitialCaret = null;
		context.getToolBarActions().setViewerMode(state.viewerMode());
		viewerMode.set(state.viewerMode());
		final int staff = Math.max(0, Math.min(state.caret().staff(), staves.size() - 1));
		setFocusedStaff(staff);
		cursor.setPos(state.caret().pitch(), zoom);
		// Keep the saved position exact across the initial background layout; it is
		// resolved against the final element positions when the cursor is revealed.
		cursor.restorePosition(staves.get(staff), state.caret().position(), zoom);
		refreshFromToolBar();

		for (final StaffEditor staffEditor : staves) {
			staffEditor.clearSelection();
		}
		for (final MgzSelection selection : state.selection()) {
			final int index = Math.max(0, Math.min(selection.staff(), staves.size() - 1));
			staves.get(index).restoreSelection(selection.anchor(), selection.end());
		}
		requestPointerReveal();
	}

	public void applyPageSetupChange() {
		context.getMusicFont().setTypeface(getPageSetup().getNotationTypeface());
		scoreFonts = new ScoreFonts(score.getProperties().getPageSetup());
		baseZoom = scoreFonts.getBaseZoom();
		zoom = baseZoom * ZoomLevels.factor(zoomLevel);
		score.getProperties().getPageSetup().setZoom(zoomLevel);
		rebuild();
	}

	/**
	 * Apply this score's notation typeface to the shared music font when this
	 * editor becomes active. Rebuilds layout only when the font actually changes.
	 */
	public void syncNotationTypeface() {
		if (context.getMusicFont().setTypeface(getPageSetup().getNotationTypeface())) {
			rebuild();
		}
	}

	public JComponent getBarsHeader() {
		return barsHeader;
	}

	public Component getStavesHeader() {
		return stavesHeader;
	}

	private record InitialCaret(int staff, int elementIndex, int pitch) {
	}

	private InitialCaret initialCaretFromScore() {
		if (staves.isEmpty()) {
			return null;
		}
		final Editor editor = score.getProperties().getEditor();
		if (editor.getActiveStaff() <= 0) {
			return null;
		}
		final int staff = Math.max(0, Math.min(editor.getActiveStaff() - 1, staves.size() - 1));
		return new InitialCaret(staff, editor.getCaretIndex(), editor.getCaretPos());
	}

	private void applyPendingInitialCaret() {
		if (pendingInitialCaret == null) {
			return;
		}
		final InitialCaret caret = pendingInitialCaret;
		pendingInitialCaret = null;
		if (caret.staff() < 0 || caret.staff() >= staves.size()) {
			return;
		}
		final StaffEditor staff = staves.get(caret.staff());
		if (focusedStaff != caret.staff()) {
			setFocusedStaff(caret.staff());
		}
		if (staff.getElementsCount() == 0) {
			return;
		}
		final int index = Math.max(0, Math.min(caret.elementIndex(), staff.getElementsCount() - 1));
		cursor.setPos(caret.pitch(), zoom);
		cursor.setPosition(staff, staff.getElement(index).getPosition(), zoom);
	}

	private void requestPointerReveal() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::requestPointerReveal);
			return;
		}
		pointerRevealPending = true;
		tryRevealPointer();
	}

	private void tryRevealPointer() {
		if (!pointerRevealPending || !SwingUtilities.isEventDispatchThread()) {
			return;
		}
		if (viewportAnchorController.revealPointer()) {
			pointerRevealPending = false;
		}
	}

	private void setFocusedStaff(final int index) {
		final StaffEditor previous = focusedStaff >= 0 && focusedStaff < staves.size()
				? staves.get(focusedStaff)
				: null;
		focusStaff(index);
		final StaffEditor staff = staves.get(index);
		cursor.setPos(0, zoom);
		cursor.setPosition(staff, staff.getClosestPosition(cursor.getPosition()), zoom);
		repaintFocus(previous, staff);
	}

	/**
	 * Repaint only the bands affected by a focus change (the previously focused
	 * staff and the newly focused one) instead of the whole viewport, then
	 * repaint the staves header (its focused label changed).
	 */
	private void repaintFocus(final StaffEditor previous, final StaffEditor current) {
		if (isLayoutPending()) {
			return;
		}
		Rectangle dirty = previous == null ? null : staffBand(previous);
		dirty = PlayHighlight.union(dirty, current == null ? null : staffBand(current));
		if (dirty != null && !dirty.isEmpty()) {
			repaint(dirty.x, dirty.y, dirty.width, dirty.height);
		} else {
			repaint();
		}
		stavesHeader.repaint();
		barsHeader.repaint();
	}

	private Rectangle staffBand(final StaffEditor staff) {
		final int rx = (int) staff.getX();
		final int ry = (int) staff.getY();
		return new Rectangle(rx, ry, Math.max(0, getWidth() - rx), staff.getHeight());
	}

	private void focusStaff(final int index) {
		if (focusedStaff >= 0 && focusedStaff < staves.size()) {
			staves.get(focusedStaff).setFocused(false);
		}
		focusedStaff = index;
		staves.get(index).setFocused(true);
		if (context != null) {
			context.getActionRegistry().setActiveEditor(this);
		}
	}

	Rectangle positionIndicatorBounds(final StaffEditor staff, final int pos, final double zoom) {
		final double pps = EditorUtils.getPixelsPerStaffSpace(staff.getMusicFont(), zoom);
		final int halfW = (int) Math.ceil(pps * 0.65);
		final int cx = (int) Math.max(halfW,
				Math.round(visibleMarginStart(staff) + StaffEditor.LEFT_MARGIN_FACTOR * zoom * 0.5));
		final int cy = (int) Math.round(staff.getStaffPositionY(pos));
		final int halfH = (int) Math.ceil(pps * 1.5);
		return new Rectangle(cx - halfW, cy - halfH, halfW * 2, halfH * 2);
	}

	private double visibleMarginStart(final StaffEditor staff) {
		final Rectangle visible = getVisibleRect();
		return visible == null ? staff.getX() : Math.max(staff.getX(), visible.x);
	}

	private void drawPositionIndicator(final Graphics2D g2) {
		if (viewerMode.get()) {
			return;
		}
		final StaffEditor staff = cursor.getStaff();
		if (staff == null) {
			return;
		}
		final int pos = cursor.getPos();
		final double zoom = this.zoom;
		final MusicFont musicFont = staff.getMusicFont();
		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double cx = Math.max(pps * 0.65,
				visibleMarginStart(staff) + StaffEditor.LEFT_MARGIN_FACTOR * zoom * 0.5);
		final double cy = staff.getStaffPositionY(pos);
		final Color previous = g2.getColor();
		final Composite previousComposite = g2.getComposite();
		g2.setComposite(AlphaComposite.SrcOver.derive(0.55f));
		g2.setColor(ThemeColor.CURSOR_GUIDE.getColor());
		final float thickness = (float) Math.max(1.0, pps * 0.12);
		g2.setStroke(new BasicStroke(thickness, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
		final double ledgerHalf = pps * 0.85;
		if (pos < -4) {
			for (int p = -6; p >= pos; p -= 2) {
				final double ly = staff.getStaffPositionY(p);
				g2.draw(new Line2D.Double(cx - ledgerHalf, ly, cx + ledgerHalf, ly));
			}
		} else if (pos > 4) {
			for (int p = 6; p <= pos; p += 2) {
				final double ly = staff.getStaffPositionY(p);
				g2.draw(new Line2D.Double(cx - ledgerHalf, ly, cx + ledgerHalf, ly));
			}
		}
		final String glyph = Character.toString(musicFont.getGlyph("noteheadHalfFilled").getCharacter());
		final Font font = musicFont.getFont(zoom);
		g2.setFont(font);
		final FontMetrics metrics = g2.getFontMetrics(font);
		final double glyphWidth = metrics.stringWidth(glyph);
		final double glyphY = cy + (metrics.getAscent() - metrics.getDescent()) / 2.0;
		g2.drawString(glyph, (float) (cx - glyphWidth / 2.0), (float) glyphY);
		g2.setComposite(previousComposite);
		g2.setColor(previous);
	}

	private void drawCrosshair(final Graphics2D g2) {
		if (viewerMode.get() || !context.getOptions().isShowCrosshair()) {
			return;
		}
		final StaffEditor staff = cursor.getStaff();
		if (staff == null) {
			return;
		}
		final Rectangle bounds = cursor.getBoundsForZoom(zoom);
		final int x = bounds.x + bounds.width / 2;
		final int y = bounds.y + bounds.height / 2;
		final Color previous = g2.getColor();
		final Stroke previousStroke = g2.getStroke();
		final Color base = ThemeColor.CURSOR_GUIDE.getColor();
		g2.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 150));
		g2.setStroke(new BasicStroke(1.6f));
		g2.drawLine(x, 0, x, getHeight());
		g2.drawLine(0, y, getWidth(), y);
		g2.setStroke(previousStroke);
		g2.setColor(previous);
	}

	private void positionCursorFromClick(final int x, final int y) {
		for (int staffIndex = 0; staffIndex < staves.size(); staffIndex++) {
			staves.get(staffIndex).clearSelection();
		}
		int index = -1;
		if (focusedStaff >= 0 && focusedStaff < staves.size() && containsStaffY(staves.get(focusedStaff), y)) {
			index = focusedStaff;
		} else {
			for (int staffIndex = 0; staffIndex < staves.size(); staffIndex++) {
				if (containsStaffY(staves.get(staffIndex), y)) {
					index = staffIndex;
					break;
				}
			}
		}
		if (index < 0) {
			return;
		}
		final StaffEditor staff = staves.get(index);
		if (staff.getElementsCount() == 0) {
			return;
		}
		if (index != focusedStaff) {
			focusStaff(index);
			repaint();
		}
		final double step = EditorUtils.getPosition(1, staff.getMusicFont(), zoom);
		final int pos = (int) Math.round((staff.getStaffPositionY(0) - y) / step);
		cursor.setFromClick(staff, x - staff.getX(), pos, zoom);
	}

	private static boolean containsStaffY(final StaffEditor staff, final int y) {
		return y >= staff.getY() && y < staff.getY() + staff.getHeight();
	}

	@Override
	public void repaint() {
		super.repaint();
		stavesHeader.repaint();
		barsHeader.repaint();
	}

	public void setFocusedStaff(final StaffEditor staffEditor) {
		final int index = staves.indexOf(staffEditor);
		if (index >= 0) {
			setFocusedStaff(index);
		}
	}

	@Override
	public void addNotify() {
		super.addNotify();
		requestFocusInWindow();
		repaint();
		requestPointerReveal();
	}

	public StaffEditor addStaff() {
		final StaffEditor result = new StaffEditor(context, this);

		final int nextFocus = staves.size();
		result.setIndex(nextFocus);
		staves.add(result);

		if (!rebuilding) {
			layoutGeneration++;
			SwingUtilities.invokeLater(() -> {
				setFocusedStaff(nextFocus);
				computePreferredSize();
			});
		}
		return result;
	}

	void rebuild() {
		rebuild(null);
	}

	void rebuild(final Runnable afterLayout) {
		if (score == null) {
			return;
		}

		if (!staves.isEmpty() && staves.get(0).getHeight() > 0) {
			pendingRebuildAnchor = viewportAnchorController.snapshot();
		}
		final int keepFocus = focusedStaff >= 0 && focusedStaff < staves.size() ? focusedStaff : 0;
		final double keepPosition = cursor.getPosition();
		final int keepPitch = cursor.getPos();
		final List<double[]> keepSelections = new ArrayList<>();
		for (final StaffEditor staff : staves) {
			if (staff.hasSelection()) {
				final int from = Math.min(staff.getSelectionAnchor(), staff.getSelectionEnd());
				final int to = Math.max(staff.getSelectionAnchor(), staff.getSelectionEnd());
				keepSelections.add(new double[] { staff.getElement(from).getPosition(), staff.getElement(to).getPosition() });
			} else {
				keepSelections.add(null);
			}
		}

		staves.clear();
		layoutGeneration++;
		rebuilding = true;
		try {
			new NoteEditorBuider(context, this).fillEditor(score);

			final int focus = staves.isEmpty() ? -1 : Math.min(keepFocus, staves.size() - 1);
			if (focus >= 0) {
				focusedStaff = focus;
				staves.get(focus).setFocused(true);
				if (context != null) {
					context.getActionRegistry().setActiveEditor(this);
				}
			} else {
				focusedStaff = -1;
			}

			for (int i = 0; i < staves.size(); i++) {
				if (i < keepSelections.size()) {
					final double[] range = keepSelections.get(i);
					if (range != null) {
						staves.get(i).tryPreserveSelectionByPosition(range[0], range[1]);
					}
				}
			}

			if (focus >= 0) {
				cursor.setPos(keepPitch, zoom);
				cursor.restorePosition(staves.get(focus), keepPosition, zoom);
			}
		} finally {
			rebuilding = false;
		}
		computePreferredSize(afterLayout);
	}

	/**
	 * Rebuilds only the view tree of one staff, preserving other staff views,
	 * focused staff/cursor, and selection. Used by edits that cannot affect other
	 * staff view trees (for example duration changes on one staff).
	 */
	void rebuildStaff(final int staffIndex) {
		if (score == null || staffIndex < 0 || staffIndex >= staves.size()) {
			return;
		}
		final StaffEditor oldStaff = staves.get(staffIndex);
		if (oldStaff.getModelStaff() == null) {
			rebuild();
			return;
		}
		final int keepFocus = focusedStaff;
		final double keepPosition = cursor.getPosition();
		final int keepPitch = cursor.getPos();
		final boolean hadSelection = oldStaff.hasSelection();
		final int selectionAnchor = oldStaff.getSelectionAnchor();
		final int selectionEnd = oldStaff.getSelectionEnd();
		if (oldStaff.getHeight() > 0) {
			pendingRebuildAnchor = viewportAnchorController.snapshot();
		}

		layoutGeneration++;
		final StaffEditor newStaff = new StaffEditor(context, this);
		newStaff.setIndex(staffIndex);
		staves.set(staffIndex, newStaff);
		rebuilding = true;
		try {
			new NoteEditorBuider(context, this).fillStaff(staffIndex, newStaff);
		} finally {
			rebuilding = false;
		}
		if (hadSelection) {
			newStaff.restoreSelectionSilently(selectionAnchor, selectionEnd);
		}
		if (keepFocus == staffIndex) {
			focusedStaff = -1;
			focusStaff(staffIndex);
			cursor.setPos(keepPitch, zoom);
			cursor.restorePosition(newStaff, keepPosition, zoom);
		}
		computePreferredSize();
	}

	/**
	 * Compute the maximum reminder strip width across all staves at the given
	 * viewX.
	 */
	int maxReminderWidth(final double viewX) {
		int maxW = 0;
		for (final StaffEditor staff : staves) {
			final double w = staff.reminderWidthAt(viewX, zoom);
			if (w > maxW) {
				maxW = (int) Math.ceil(w);
			}
		}
		return maxW;
	}

	@Override
	protected void paintComponent(final Graphics g) {
		final Graphics2D g2 = (Graphics2D) g.create();
		final Rectangle clip = g2.getClipBounds();

		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

		g2.setColor(getBackground());
		if (clip != null) {
			EditorUtils.fillBackground(g2, clip.x, clip.y, clip.width, clip.height);
		} else {
			EditorUtils.fillBackground(g2, 0, 0, getWidth(), getHeight());
		}


		boolean layered = false;
		for (final StaffEditor staff : staves) {
			final double sY = staff.getY();
			final int sH = staff.getHeight();
			if (clip == null || sY < clip.y + clip.height && sY + sH > clip.y) {
				try {
					staff.drawBackground(g2, !layered);
				} catch (final RuntimeException e) {
					LOGGER.error("error drawing score", e);
				}
			}
			layered = staff.isLayeredWithNext();
		}

		final StaffGrouping grouping = StaffGrouping.compute(staves);
		drawStaffGroupings(g2, grouping, clip);

		final ScoreDrawContext sdc = new ScoreDrawContext();
		for (final StaffEditor staff : staves) {
			final double[] bounds = staff.getVerticalPaintBounds();
			if (clip == null || bounds[1] >= clip.y && bounds[0] <= clip.y + clip.height) {
				try {
					staff.drawContent(g2, sdc);
				} catch (final RuntimeException e) {
					LOGGER.error("error drawing score", e);
				}
			}
		}

		// TODO if clip...
		drawCrosshair(g2);
		cursor.draw(g2, zoom);

		g2.dispose();
	}

	/**
	 * Paints the sticky clef/key reminder overlay on top of the score. Called by
	 * the enclosing viewport after the content is painted, so the overlay stays
	 * viewport-fixed and is never part of the blitted backing store.
	 */
	void paintReminderOverlay(final Graphics2D g2) {
		final Rectangle visible = getVisibleRect();
		if (visible == null) {
			return;
		}
		final Rectangle clip = g2.getClipBounds();

		boolean layered = false;
		for (final StaffEditor staff : staves) {
			final double sY = staff.getY();
			final int sH = staff.getHeight();
			if (!layered && (clip == null || sY < clip.y + clip.height && sY + sH > clip.y)) {
				try {
					staff.drawReminderOverlay(g2, visible.x, zoom);
				} catch (final RuntimeException e) {
					LOGGER.error("error drawing score", e);
				}
			}
			layered = staff.isLayeredWithNext();
		}
		drawPositionIndicator(g2);
		drawCrosshair(g2);
	}

	// -- Staff groupings (brace, bracket, connected bars) --

	private static final double BRACE_OUTER_GAP = 0.15; // staff spaces between the staff start and the innermost brace
	private static final double BRACE_MAX_WIDTH_SCALE = 2.0; // normal width for a 2-staff system; vertical-only stretch
																// beyond
	private static final double BRACKET_INNER_GAP = 0.15; // staff spaces between a column edge and the bracket stem
	private static final double BRACKET_TERMINAL_HEIGHT = 1.18; // staff spaces, bracketTop/bracketBottom bbox height
	private static final double GROUP_SYMBOL_LINE_WIDTH = 0.16; // staff spaces

	private void drawStaffGroupings(final Graphics2D g2, final StaffGrouping grouping, final Rectangle clip) {
		if (staves.isEmpty() || grouping.isEmpty()) {
			return;
		}
		final MusicFont musicFont = staves.get(0).getMusicFont();
		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double contentStart = staves.get(0).getLeftMarginStart(zoom);
		final double columnWidth = ScoreLayout.GROUP_COLUMN_WIDTH * pps;

		g2.setFont(musicFont.getFont(zoom));
		g2.setColor(getForeground());

		final StaffGroupGraphics graphics = new StaffGroupGraphics(g2, musicFont, zoom, contentStart, columnWidth, pps,
				clip);
		for (final StaffGrouping.Group group : grouping.getBraceGroups()) {
			drawBrace(graphics, group);
		}
		for (final StaffGrouping.Group group : grouping.getBracketGroups()) {
			drawBracket(graphics, group);
		}
		drawConnectBars(g2, grouping, pps, clip);
	}

	private double groupTopY(final StaffGrouping.Group group) {
		double topY = Double.MAX_VALUE;
		for (int k = group.firstStaff(); k <= group.lastStaff(); k++) {
			topY = Math.min(topY, staves.get(k).getStaffTopY());
		}
		return topY;
	}

	private double groupBottomY(final StaffGrouping.Group group) {
		double bottomY = Double.NEGATIVE_INFINITY;
		for (int k = group.firstStaff(); k <= group.lastStaff(); k++) {
			bottomY = Math.max(bottomY, staves.get(k).getStaffBottomY());
		}
		return bottomY;
	}

	private record StaffGroupGraphics(Graphics2D g2, MusicFont musicFont, double zoom, double contentStart,
			double columnWidth, double pps, Rectangle clip) {
	}

	private void drawBrace(final StaffGroupGraphics graphics, final StaffGrouping.Group group) {
		final Graphics2D g2 = graphics.g2();
		final MusicFont musicFont = graphics.musicFont();
		final double zoom = graphics.zoom();
		final double contentStart = graphics.contentStart();
		final double columnWidth = graphics.columnWidth();
		final double pps = graphics.pps();
		final Rectangle clip = graphics.clip();
		final double topY = groupTopY(group);
		final double bottomY = groupBottomY(group);
		if (clip != null && (bottomY < clip.y || topY > clip.y + clip.height)) {
			return;
		}
		final Glyph braceGlyph = musicFont.getGlyph("brace");
		final String brace = Character.toString(braceGlyph.getCharacter());
		// The brace glyph is 1em = one staff = 4 staff spaces tall. It is
		// stretched vertically to the group height, but its width only grows
		// up to a 2-staff system: proportional there ("normal" grand-staff
		// look), vertical-only stretch beyond.
		final double naturalHeight = 4 * pps;
		final double scaleY = (bottomY - topY) / naturalHeight;
		final double scaleX = Math.min(scaleY, BRACE_MAX_WIDTH_SCALE);
		final double advance = EditorUtils.getWidth(brace, musicFont, zoom) * scaleX;
		final double columnInnerEdge = contentStart - (group.column() - 1) * columnWidth;
		final double braceX = columnInnerEdge - BRACE_OUTER_GAP * pps - advance;

		final Graphics2D bg = (Graphics2D) g2.create();
		final AffineTransform at = new AffineTransform();
		at.translate(braceX, bottomY);
		at.scale(scaleX, scaleY);
		bg.transform(at);
		bg.drawString(brace, 0, 0);
		bg.dispose();
	}

	private void drawBracket(final StaffGroupGraphics graphics, final StaffGrouping.Group group) {
		final Graphics2D g2 = graphics.g2();
		final MusicFont musicFont = graphics.musicFont();
		final double contentStart = graphics.contentStart();
		final double columnWidth = graphics.columnWidth();
		final double pps = graphics.pps();
		final Rectangle clip = graphics.clip();
		final double topY = groupTopY(group);
		final double bottomY = groupBottomY(group);
		if (clip != null && (bottomY < clip.y || topY > clip.y + clip.height)) {
			return;
		}
		final double columnOuterEdge = contentStart - group.column() * columnWidth;
		final double stemX = columnOuterEdge + BRACKET_INNER_GAP * pps;

		g2.drawString(Character.toString(musicFont.getGlyph("bracketTop").getCharacter()), (int) (stemX + .5),
				(int) (topY + BRACKET_TERMINAL_HEIGHT * pps + .5));
		g2.drawString(Character.toString(musicFont.getGlyph("bracketBottom").getCharacter()), (int) (stemX + .5),
				(int) (bottomY - BRACKET_TERMINAL_HEIGHT * pps + .5));

		final Stroke stroke = g2.getStroke();
		g2.setStroke(new BasicStroke((float) (GROUP_SYMBOL_LINE_WIDTH * pps)));
		g2.draw(new Line2D.Double(stemX, topY, stemX, bottomY));
		g2.setStroke(stroke);
	}

	private static final double CONNECTOR_OVERLAP = 2.0; // px, fused into the staff-side barline to hide seams

	private void drawConnectBars(final Graphics2D g2, final StaffGrouping grouping, final double pps,
			final Rectangle clip) {
		for (final StaffGrouping.Group group : grouping.getConnectBarsGroups()) {
			for (int k = group.firstStaff(); k < group.lastStaff(); k++) {
				final StaffEditor upper = staves.get(k);
				final StaffEditor lower = staves.get(k + 1);
				if (upper.isLayeredWithNext()) {
					// same vertical band as the next staff: nothing to connect
					continue;
				}
				if (upper.getLines() == 0 || lower.getLines() == 0) {
					continue;
				}
				final double y0 = upper.getStaffBottomY();
				final double y1 = lower.getStaffTopY();
				if (clip != null && (y1 < clip.y || y0 > clip.y + clip.height)) {
					continue;
				}
				final Color color = g2.getColor();
				for (final BarElement bar : upper.getBars()) {
					if (bar.getColor() != null) {
						g2.setColor(bar.getColor());
					} else {
						g2.setColor(color);
					}
					// Draw the barline glyph ITSELF over the gap, so the
					// continuation is antialiased exactly like the barlines
					// it joins — one seamless bar.
					final int posx = (int) (upper.getX() + bar.getPosition() + .5);
					if (bar.isBrokenBarline(zoom)) {
						// dashed/dotted bars: repeat the glyph at its natural
						// size, anchored on the upper staff's barline, so the
						// dash pitch continues through the gap
						final double naturalTileHeight = 4 * pps;
						final double tileScaleY = BarElement.staffHeightScale(upper.getLines());
						final double tileHeight = naturalTileHeight * tileScaleY;
						final double anchorBaseline = (int) (upper.getStaffBottomY() + .5);
						final double advance = EditorUtils.getWidth(bar.getGlyphString(), musicFont(zoom), zoom);
						if (!PlayHighlight.elementNeeded(posx, posx + advance, Double.NaN, Double.NaN, clip)) {
							continue;
						}
						final Graphics2D bg = (Graphics2D) g2.create();
						bg.clip(new Rectangle2D.Double(posx, y0 - CONNECTOR_OVERLAP, advance,
								y1 - y0 + 2 * CONNECTOR_OVERLAP));
						bg.setFont(musicFont(zoom).getFont(zoom));
						for (double baseline = anchorBaseline; baseline < y1 + tileHeight; baseline += tileHeight) {
							if (tileScaleY == 1.0) {
								bg.drawString(bar.getGlyphString(), posx, (int) (baseline + .5));
							} else {
								final Graphics2D tile = (Graphics2D) bg.create();
								tile.translate(posx, baseline - tileHeight / 2.0);
								tile.scale(1.0, tileScaleY);
								tile.drawString(bar.getGlyphString(), 0, (int) (2 * pps + .5));
								tile.dispose();
							}
						}
						bg.dispose();
					} else {
						// solid bars: one glyph stretched vertically over the
						// two staves, clipped to the gap and to the stroke
						// columns
						final double spanTop = upper.getStaffTopY();
						final double spanBottom = lower.getStaffBottomY();
						final double scaleY = (spanBottom - spanTop) / (4 * pps);
						for (final double[] stroke : bar.getVerticalStrokes(zoom)) {
							if (!PlayHighlight.elementNeeded(posx + stroke[0], posx + stroke[1], Double.NaN,
									Double.NaN, clip)) {
								continue;
							}
							final Graphics2D bg = (Graphics2D) g2.create();
							bg.clip(new Rectangle2D.Double(posx + stroke[0], y0 - CONNECTOR_OVERLAP,
									stroke[1] - stroke[0], y1 - y0 + 2 * CONNECTOR_OVERLAP));
							final AffineTransform at = new AffineTransform();
							at.translate(posx, spanBottom);
							at.scale(1, scaleY);
							bg.transform(at);
							bg.setFont(musicFont(zoom).getFont(zoom));
							bg.drawString(bar.getGlyphString(), 0, 0);
							bg.dispose();
						}
					}
				}
				g2.setColor(color);
			}
		}
	}

	private MusicFont musicFont(final double zoom) {
		return staves.get(0).getMusicFont();
	}
	// Lets the editor stretch to fill the viewport width when the score is
	// narrower than the window (matching NWC, which doesn't bound the staff's
	// row to its actual content on the right), while still scrolling normally
	// once the score is wider than the viewport.

	@Override
	public Dimension getPreferredScrollableViewportSize() {
		return getPreferredSize();
	}

	@Override
	public boolean getScrollableTracksViewportWidth() {
		final Container parent = getParent();
		return parent == null || parent.getWidth() > getPreferredSize().width;
	}

	@Override
	public boolean getScrollableTracksViewportHeight() {
		return false;
	}

	@Override
	public int getScrollableUnitIncrement(final Rectangle visibleRect, final int orientation, final int direction) {
		return (int) zoom;
	}

	@Override
	public int getScrollableBlockIncrement(final Rectangle visibleRect, final int orientation, final int direction) {
		return orientation == SwingConstants.HORIZONTAL ? visibleRect.width : visibleRect.height;
	}

	record LayoutState(ViewportAnchorController.ViewportAnchor anchor, boolean viewerMode, double zoom,
			List<StaffEditor> staves, long generation) {
	}

	LayoutState snapshotLayoutState() {
		final ViewportAnchorController.ViewportAnchor anchor = pendingRebuildAnchor != null
				? pendingRebuildAnchor
				: viewportAnchorController.snapshot();
		return new LayoutState(anchor, viewerMode.get(), zoom, List.copyOf(staves), layoutGeneration);
	}

	ScoreLayout createLayout(final List<StaffEditor> stableStaves, final boolean vm, final double z) {
		return new ScoreLayout(this, barsHeader, stavesHeader, stableStaves, vm, z);
	}

	boolean applyLayoutResult(final ScoreLayout layout, final List<TimeSlice> timeSlices,
			final ViewportAnchorController.ViewportAnchor anchor, final boolean vm, final double z,
			final long generation) {
		if (vm != viewerMode.get() || z != zoom || generation != layoutGeneration) {
			return false;
		}
		pendingRebuildAnchor = null;
		appliedLayoutGeneration = generation;
		layout.apply(timeSlices);
		layout.setSizes(0, 0);
		applyPendingInitialCaret();
		barsHeader.revalidate();
		barsHeader.repaint();
		revalidate();
		final Rectangle visible = getVisibleRect();
		if (visible != null && visible.width > 0 && visible.height > 0 && getParent() != null) {
			final Dimension pref = getPreferredSize();
			viewportAnchorController.restore(anchor, pref.width, pref.height);
		}
		tryRevealPointer();
		repaint();
		return true;
	}

	boolean isRebuilding() {
		return rebuilding;
	}

	public boolean isLayoutPending() {
		return layoutGeneration != appliedLayoutGeneration;
	}

	long getLayoutRequestCount() {
		return layoutScheduler.getLayoutRequestCount();
	}

	void resetLayoutRequestCount() {
		layoutScheduler.resetLayoutRequestCount();
	}

	void computePreferredSize() {
		layoutScheduler.computePreferredSize();
	}

	void computePreferredSize(final Runnable run) {
		layoutScheduler.computePreferredSize(run);
	}

	@Override
	public double getZoom() {
		return zoom;
	}

	@Override
	public ApplicationOptions getOptions() {
		return context.getOptions();
	}

	@Override
	public MusicFont getMusicFont() {
		return context.getMusicFont();
	}

	@Override
	public boolean isViewerMode() {
		return viewerMode.get();
	}

	@Override
	public boolean isPrintMode() {
		return false;
	}

	@Override
	public int getStaffCount() {
		return score.getStaffCount();
	}

	@Override
	public Color resolveElementColor(final String colorName) {
		if (colorName == null || colorName.isBlank() || "Default".equals(colorName)) {
			return null;
		}
		return ThemeColor.highlight(colorName).getColor();
	}

	@Override
	public Color getDefaultStaffColor(final boolean focused) {
		return focused && !viewerMode.get() ? ThemeColor.ACTIVE_STAFF.getColor()
				: ThemeColor.INACTIVE_STAFF.getColor();
	}

	@Override
	public Color getHiddenNotationColor(final boolean focused) {
		return focused ? ThemeColor.ACTIVE_HIDDEN_NOTATION.getColor()
				: ThemeColor.INACTIVE_HIDDEN_NOTATION.getColor();
	}

	@Override
	public Color getSelectionColor() {
		return ThemeColor.SELECTION.getColor();
	}

	@Override
	public Color getPlayHighlightColor() {
		return ThemeColor.PLAY_HIGHLIGHT.getColor();
	}

	public void lockCompute() {
		layoutScheduler.lockCompute();
	}

	public void unlockCompute() {
		layoutScheduler.unlockCompute();
	}

	public void refreshToolBar() {
		final ToolBarActions toolBarActions = context.getToolBarActions();
		toolBarActions.setViewerMode(viewerMode.get());
		toolBarActions.setLayeringMode(layeringMode.get());
		for (final StaffEditor staff : staves) {
			staff.refreshToolBar();
		}
	}

	public boolean refreshFromToolBar() {
		final ToolBarActions toolBarActions = context.getToolBarActions();
		boolean changed = false;
		final boolean tbViewerMode = toolBarActions.isViewerMode();
		if (viewerMode.get() != tbViewerMode) {
			viewerMode.set(tbViewerMode);
			changed = true;
		}
		final boolean tbLayeringMode = toolBarActions.isLayeringMode();
		if (layeringMode.get() != tbLayeringMode) {
			layeringMode.set(tbLayeringMode);
			changed = true;
		}
		for (final StaffEditor staff : staves) {
			final boolean c = staff.refreshFromToolBar();
			changed |= c;
		}
		final boolean cc = cursor.refreshFromToolBar();
		changed |= cc;
		if (changed) {
			SwingUtilities.invokeLater(this::computePreferredSize);
		}
		return changed;
	}

	public void playingAt(final long time) {
		playbackHighlightController.playingAt(time);
	}

	public void stopPlaying() {
		playbackHighlightController.stopPlaying();
	}

	public boolean canUndo() {
		return undoManager.canUndo();
	}

	public void undo() {
		if (undoManager.canUndo()) {
			undoManager.undo();
			refreshDirty();
			context.getActionRegistry().setActiveEditor(this);
		}
	}

	public boolean canRedo() {
		return undoManager.canRedo();
	}

	public void redo() {
		if (undoManager.canRedo()) {
			undoManager.redo();
			refreshDirty();
			context.getActionRegistry().setActiveEditor(this);
		}
	}

	public boolean isDirty() {
		return dirty;
	}

	public void markDirty() {
		setDirty(true);
	}

	public void markClean() {
		cleanUndoTop = undoManager.undoTop();
		setDirty(false);
	}

	private void addUndo(final UndoableEdit edit) {
		undoManager.addEdit(edit);
		refreshDirty();
	}

	private void refreshDirty() {
		setDirty(undoManager.undoTop() != cleanUndoTop);
	}

	private void setDirty(final boolean dirty) {
		if (this.dirty != dirty) {
			this.dirty = dirty;
			for (final Runnable listener : dirtyListeners) {
				listener.run();
			}
		}
	}

	public void addDirtyChangeListener(final Runnable listener) {
		if (listener != null) {
			dirtyListeners.add(listener);
		}
	}

	public List<Runnable> getDirtyChangeListeners() {
		return Collections.unmodifiableList(dirtyListeners);
	}

	private static final class TrackedUndoManager extends UndoManager {

		private static final long serialVersionUID = 1L;

		UndoableEdit undoTop() {
			return editToBeUndone();
		}

	}

}
