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
package net.cadrian.macchiatogui.gui.main;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.Box;
import javax.swing.Icon;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.FileHistory;
import net.cadrian.macchiatogui.context.MidiPortUsage;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;
import net.cadrian.macchiatogui.gui.action.NewFileAction;
import net.cadrian.macchiatogui.gui.action.NoteAttributeAction;
import net.cadrian.macchiatogui.gui.action.NoteDotAction;
import net.cadrian.macchiatogui.gui.action.OpenFileAction;
import net.cadrian.macchiatogui.gui.action.PlayPauseScoreAction;
import net.cadrian.macchiatogui.gui.action.QuitAction;
import net.cadrian.macchiatogui.gui.action.SaveAllFilesAction;
import net.cadrian.macchiatogui.gui.action.SaveFileAction;
import net.cadrian.macchiatogui.gui.action.SaveFileAsAction;
import net.cadrian.macchiatogui.gui.action.ShowAboutAction;
import net.cadrian.macchiatogui.gui.action.ShowFileHistoryAction;
import net.cadrian.macchiatogui.gui.action.ShowFileInfoAction;
import net.cadrian.macchiatogui.gui.action.HairPinAction;
import net.cadrian.macchiatogui.gui.action.ShowOptionsAction;
import net.cadrian.macchiatogui.gui.action.StemDirectionAction;
import net.cadrian.macchiatogui.gui.action.SlurTieAction;
import net.cadrian.macchiatogui.gui.action.StopScoreAction;
import net.cadrian.macchiatogui.gui.action.ToggleLayeringModeAction;
import net.cadrian.macchiatogui.gui.action.ToggleMuteStaffAction;
import net.cadrian.macchiatogui.gui.action.ToggleViewerModeAction;
import net.cadrian.macchiatogui.gui.dialog.FileHistoryDialog;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.editor.ScoreReminderViewport;
import net.cadrian.macchiatogui.gui.menu.MainMenuBar;
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;
import net.cadrian.macchiatogui.gui.options.OptionsDialog;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.mgz.MgzScoreReader;
import net.cadrian.macchiatogui.nwc.mgz.MgzScoreWriter;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class MainFrame extends JFrame {

	private static final long serialVersionUID = 8333866962573842094L;

	private static final Logger LOGGER = LoggerFactory.getLogger(MainFrame.class);

	private static final AtomicInteger NEW_FILE_COUNTER = new AtomicInteger();

	private final ApplicationContext context;
	private final FileHistory fileHistory;
	private final JToolBar tools;
	private final JTabbedPane tabs;
	private final MainMenuBar menubar;
	private final AtomicReference<ScoreEditor> currentEditor = new AtomicReference<>();
	private final List<ScoreEditor> editors = new ArrayList<>();
	private final Map<ScoreEditor, Path> editorPaths = new HashMap<>();
	private final Set<ScoreEditor> nwctxtImports = new HashSet<>();

	private final ToggleIconButton muteStaff;
	private final ToggleIconButton viewerMode;
	private final ToggleIconButton layeringMode;
	private final ToggleIconButton dotted;
	private final ToggleIconButton doubleDotted;
	private final ToggleIconButton slur;
	private final ToggleIconButton tie;
	private final ToggleIconButton staccato;
	private final ToggleIconButton tenuto;
	private final ToggleIconButton accent;
	private final ToggleIconButton grace;
	private final ToggleIconButton stemUp;
	private final ToggleIconButton stemDown;
	private final ToggleIconButton hairpinCrescendo;
	private final ToggleIconButton hairpinDiminuendo;
	private final PlayPauseButton playPauseButton;
	private final JButton stopButton;

	private boolean slurArmed;
	private boolean tieArmed;
	private StemDirection insertStemDirection = StemDirection.AUTO;
	private int insertDots;
	private boolean insertStaccato;
	private boolean insertTenuto;
	private boolean insertAccent;
	private boolean insertGrace;
	private HairPin insertHairPin;
	private SlurTieAction slurAction;
	private SlurTieAction tieAction;
	private StemDirectionAction stemUpAction;
	private StemDirectionAction stemDownAction;
	private NoteDotAction dotAction;
	private NoteDotAction doubleDotAction;
	private NoteAttributeAction staccatoAction;
	private NoteAttributeAction tenutoAction;
	private NoteAttributeAction accentAction;
	private NoteAttributeAction graceAction;
	private HairPinAction hairpinCrescendoAction;
	private HairPinAction hairpinDiminuendoAction;

	private final NoteAccidentalButtons noteAccidentalButtons;
	private final NoteDurationButtons noteDurationButtons;

	private void openFileDialog() {
		LOGGER.debug("open file");
		final JFileChooser fc = new JFileChooser();
		fc.setCurrentDirectory(context.getCurrentDirectory());
		fc.setFileSelectionMode(JFileChooser.FILES_ONLY);
		final FileNameExtensionFilter mgz = new FileNameExtensionFilter("Macchiato-gui files", "mgz");
		final FileNameExtensionFilter nwctxt = new FileNameExtensionFilter("NoteWorthy Composer files (import)",
				"nwctxt");
		fc.addChoosableFileFilter(mgz);
		fc.addChoosableFileFilter(nwctxt);
		fc.setFileFilter(mgz);
		fc.setAcceptAllFileFilterUsed(true);
		final int ret = fc.showOpenDialog(MainFrame.this);
		if (ret == JFileChooser.APPROVE_OPTION) {
			openFile(fc.getSelectedFile());
		} else {
			LOGGER.debug("cancelled");
		}
	}

	private void openFile(final File file) {
		final File parent = file.getParentFile();
		if (parent != null && parent.isDirectory()) {
			context.setCurrentDirectory(parent);
		}
		final String fileName = file.getName();
		LOGGER.debug("opening file: {}", fileName);

		try {
			if (fileName.toLowerCase().endsWith(".mgz")) {
				final MgzScoreReader.Result result = new MgzScoreReader().read(file.toPath());
				final ScoreEditor scoreEditor = createEditor(fileName, result.score(), file.toPath(), false);
				scoreEditor.restoreUiState(result.uiState());
				LOGGER.debug("file opened: {}", scoreEditor.getName());
			} else {
				final NwcModelBuilder converter = new NwcModelBuilder(file.getAbsolutePath());
				final Score score = converter.read();
				final ScoreEditor scoreEditor = createEditor(fileName, score, file.toPath(), true);
				LOGGER.debug("file imported: {}", scoreEditor.getName());
			}
			rememberFile(file.toPath());
		} catch (final IOException | RuntimeException e) {
			LOGGER.debug("could not open file", e);
			SwingUtilities.invokeLater(() -> {
				JOptionPane.showMessageDialog(
						null, "<html>Error opening file <b>" + file.getPath() + "</b>:<br/><br/><i>"
								+ e.getMessage() + "</i></html>",
						"Application Error", JOptionPane.ERROR_MESSAGE);
			});
		}
	}

	private void showFileHistory() {
		final FileHistoryDialog dialog = new FileHistoryDialog(this, fileHistory, this::saveFileHistory);
		dialog.showDialog().ifPresent(this::openHistoryFile);
	}

	private void openHistoryFile(final Path path) {
		final File file = path.toFile();
		if (!file.isFile()) {
			JOptionPane.showMessageDialog(MainFrame.this,
					"<html>File not found: <b>" + path + "</b></html>", "Application Error",
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		openFile(file);
	}

	private void rememberFile(final Path path) {
		if (fileHistory.add(path)) {
			saveFileHistory();
		}
	}

	private void saveFileHistory() {
		fileHistory.save(context.getOptions());
	}

	private void initActions() {
		final ActionRegistry reg = context.getActionRegistry();
		reg.register(new NewFileAction(() -> {
			final ScoreEditor scoreEditor = createEditor("Unsaved " + NEW_FILE_COUNTER.incrementAndGet(), null);
			LOGGER.debug("new file created: {}", scoreEditor.getName());
		}));
		reg.register(new OpenFileAction(this::openFileDialog));
		reg.register(new SaveFileAction(this::saveEditor));
		reg.register(new SaveFileAsAction(this::saveEditorAs));
		reg.register(new SaveAllFilesAction(this::saveAllEditors));
		reg.register(new ShowFileInfoAction(editor -> LOGGER.debug("show file info: {}", editor.getName())));
		reg.register(new ShowFileHistoryAction(this::showFileHistory));
		reg.register(new QuitAction(this::closeApplication));
		reg.register(new ShowOptionsAction(() -> new OptionsDialog(MainFrame.this, context).setVisible(true)));
		reg.register(new ShowAboutAction(() -> LOGGER.debug("show about")));

		reg.register(new ToggleViewerModeAction(
				() -> viewerMode.isSelected(),
				selected -> {
					viewerMode.setSelected(selected);
					final ScoreEditor editor = currentEditor.get();
					if (editor != null) {
						editor.refreshFromToolBar();
					}
				}));

		reg.register(new ToggleLayeringModeAction(
				() -> layeringMode.isSelected(),
				selected -> {
					layeringMode.setSelected(selected);
					final ScoreEditor editor = currentEditor.get();
					if (editor != null) {
						editor.refreshFromToolBar();
					}
				}));

		reg.register(new ToggleMuteStaffAction(
				() -> muteStaff.isSelected(),
				selected -> {
					muteStaff.setSelected(selected);
					final ScoreEditor editor = currentEditor.get();
					if (editor != null) {
						editor.refreshFromToolBar();
					}
				}));

		slurAction = new SlurTieAction(SlurTieAction.Type.SLUR, ActionId.NOTE_ARTICULATION_SLUR, "Slur",
				KeyEvent.VK_S, KeyStroke.getKeyStroke(KeyEvent.VK_SEMICOLON, 0), () -> slurArmed,
				selected -> setSlurArmed(selected));
		reg.register(slurAction);

		tieAction = new SlurTieAction(SlurTieAction.Type.TIE, ActionId.NOTE_ARTICULATION_TIE, "Tie",
				KeyEvent.VK_T, KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, 0), () -> tieArmed,
				selected -> setTieArmed(selected));
		reg.register(tieAction);

		stemUpAction = new StemDirectionAction(StemDirection.UP, ActionId.NOTE_STEM_UP, "Stem Up", KeyEvent.VK_M,
				KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.SHIFT_DOWN_MASK),
				() -> isEffectiveStemDirection(StemDirection.UP),
				selected -> setInsertStemDirection(selected ? StemDirection.UP : StemDirection.AUTO));
		reg.register(stemUpAction);

		stemDownAction = new StemDirectionAction(StemDirection.DOWN, ActionId.NOTE_STEM_DOWN, "Stem Down", KeyEvent.VK_M,
				KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.SHIFT_DOWN_MASK),
				() -> isEffectiveStemDirection(StemDirection.DOWN),
				selected -> setInsertStemDirection(selected ? StemDirection.DOWN : StemDirection.AUTO));
		reg.register(stemDownAction);

		dotAction = new NoteDotAction(NoteDotAction.Mode.CYCLE, ActionId.NOTE_ARTICULATION_DOT, "Dot", KeyEvent.VK_O,
				KeyStroke.getKeyStroke(KeyEvent.VK_PERIOD, 0), () -> isEffectiveDots(1), () -> insertDots,
				this::setInsertDots);
		reg.register(dotAction);

		doubleDotAction = new NoteDotAction(NoteDotAction.Mode.DOUBLE, ActionId.NOTE_ARTICULATION_DOUBLE_DOT,
				"Double Dot", KeyEvent.VK_O, KeyStroke.getKeyStroke(KeyEvent.VK_COLON, 0), () -> isEffectiveDots(2),
				() -> insertDots, this::setInsertDots);
		reg.register(doubleDotAction);

		staccatoAction = new NoteAttributeAction(Articulation.STACCATO, ActionId.NOTE_ARTICULATION_STACCATO,
				"Staccato", KeyEvent.VK_S, KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, 0),
				() -> isEffectiveArticulation(Articulation.STACCATO),
				selected -> setInsertArticulation(Articulation.STACCATO, selected));
		reg.register(staccatoAction);

		tenutoAction = new NoteAttributeAction(Articulation.TENUTO, ActionId.NOTE_ARTICULATION_TENUTO, "Tenuto",
				KeyEvent.VK_T, KeyStroke.getKeyStroke(KeyEvent.VK_UNDERSCORE, 0),
				() -> isEffectiveArticulation(Articulation.TENUTO),
				selected -> setInsertArticulation(Articulation.TENUTO, selected));
		reg.register(tenutoAction);

		accentAction = new NoteAttributeAction(Articulation.ACCENT, ActionId.NOTE_ARTICULATION_ACCENT, "Accent",
				KeyEvent.VK_E, KeyStroke.getKeyStroke(KeyEvent.VK_EXCLAMATION_MARK, 0),
				() -> isEffectiveArticulation(Articulation.ACCENT),
				selected -> setInsertArticulation(Articulation.ACCENT, selected));
		reg.register(accentAction);

		graceAction = new NoteAttributeAction(Articulation.GRACE, ActionId.NOTE_DURATION_GRACE, "Grace",
				KeyEvent.VK_G, KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, 0),
				() -> isEffectiveArticulation(Articulation.GRACE),
				selected -> setInsertArticulation(Articulation.GRACE, selected));
		reg.register(graceAction);

		hairpinCrescendoAction = new HairPinAction(HairPin.CRESCENDO, ActionId.NOTE_DYNAMICS_CRESCENDO, "Crescendo",
				KeyEvent.VK_R, KeyStroke.getKeyStroke(KeyEvent.VK_LESS, 0),
				() -> isEffectiveHairPin(HairPin.CRESCENDO),
				selected -> setInsertHairPin(selected ? HairPin.CRESCENDO : null));
		reg.register(hairpinCrescendoAction);

		hairpinDiminuendoAction = new HairPinAction(HairPin.DIMINUENDO, ActionId.NOTE_DYNAMICS_DIMINUENDO,
				"Diminuendo", KeyEvent.VK_I, KeyStroke.getKeyStroke(KeyEvent.VK_GREATER, 0),
				() -> isEffectiveHairPin(HairPin.DIMINUENDO),
				selected -> setInsertHairPin(selected ? HairPin.DIMINUENDO : null));
		reg.register(hairpinDiminuendoAction);

		reg.register(new PlayPauseScoreAction(() -> {
			if (playPauseButton.isEnabled()) {
				playPauseButton.doClick();
			}
		}));

		reg.register(new StopScoreAction(() -> {
			if (stopButton.isEnabled()) {
				stopButton.doClick();
			}
		}));
	}

	private void setSlurArmed(final boolean armed) {
		slurArmed = armed;
		slur.setSelected(armed);
		if (slurAction != null) {
			slurAction.syncState();
		}
	}

	private void setTieArmed(final boolean armed) {
		tieArmed = armed;
		tie.setSelected(armed);
		if (tieAction != null) {
			tieAction.syncState();
		}
	}

	private void refreshSlurTieButtons(final ScoreEditor editor) {
		if (editor == null || !editor.hasSelection()) {
			slur.setSelected(slurArmed);
			tie.setSelected(tieArmed);
		} else {
			slur.setSelected(editor.isSlurOnSelection());
			tie.setSelected(editor.isTieOnSelection());
		}
		if (slurAction != null) {
			slurAction.syncState();
		}
		if (tieAction != null) {
			tieAction.syncState();
		}
	}

	private void setInsertStemDirection(final StemDirection direction) {
		insertStemDirection = direction == null ? StemDirection.AUTO : direction;
		refreshStemDirectionButtons(currentEditor.get());
	}

	private boolean isEffectiveStemDirection(final StemDirection direction) {
		final ScoreEditor editor = currentEditor.get();
		if (editor != null && editor.hasSelection()) {
			return editor.isStemDirectionOnSelection(direction);
		}
		return insertStemDirection == direction;
	}

	private void refreshStemDirectionButtons(final ScoreEditor editor) {
		final StemDirection state;
		if (editor != null && editor.hasSelection()) {
			final boolean up = editor.isStemDirectionOnSelection(StemDirection.UP);
			final boolean down = editor.isStemDirectionOnSelection(StemDirection.DOWN);
			state = up ? StemDirection.UP : down ? StemDirection.DOWN : StemDirection.AUTO;
		} else {
			state = insertStemDirection;
		}
		stemUp.setSelected(state == StemDirection.UP);
		stemDown.setSelected(state == StemDirection.DOWN);
		if (stemUpAction != null) {
			stemUpAction.syncState();
		}
		if (stemDownAction != null) {
			stemDownAction.syncState();
		}
	}

	private void setInsertDots(final int dots) {
		insertDots = Math.max(0, Math.min(2, dots));
		refreshNoteAttributeButtons(currentEditor.get());
	}

	private boolean isEffectiveDots(final int dots) {
		final ScoreEditor editor = currentEditor.get();
		if (editor != null && editor.hasSelection()) {
			return editor.isDotsOnSelection(dots);
		}
		return insertDots == dots;
	}

	private void setInsertArticulation(final Articulation articulation, final boolean selected) {
		switch (articulation) {
		case STACCATO -> insertStaccato = selected;
		case TENUTO -> insertTenuto = selected;
		case ACCENT -> insertAccent = selected;
		case GRACE -> insertGrace = selected;
		default -> throw new IllegalArgumentException("unsupported entry articulation: " + articulation);
		}
		refreshNoteAttributeButtons(currentEditor.get());
	}

	private boolean getInsertArticulation(final Articulation articulation) {
		return switch (articulation) {
		case STACCATO -> insertStaccato;
		case TENUTO -> insertTenuto;
		case ACCENT -> insertAccent;
		case GRACE -> insertGrace;
		default -> false;
		};
	}

	private boolean isEffectiveArticulation(final Articulation articulation) {
		final ScoreEditor editor = currentEditor.get();
		if (editor != null && editor.hasSelection()) {
			return editor.isArticulationOnSelection(articulation);
		}
		return getInsertArticulation(articulation);
	}

	private void refreshNoteAttributeButtons(final ScoreEditor editor) {
		final boolean hasSelection = editor != null && editor.hasSelection();
		if (hasSelection) {
			dotted.setSelected(editor.isDotsOnSelection(1));
			doubleDotted.setSelected(editor.isDotsOnSelection(2));
			staccato.setSelected(editor.isArticulationOnSelection(Articulation.STACCATO));
			tenuto.setSelected(editor.isArticulationOnSelection(Articulation.TENUTO));
			accent.setSelected(editor.isArticulationOnSelection(Articulation.ACCENT));
			grace.setSelected(editor.isArticulationOnSelection(Articulation.GRACE));
		} else {
			dotted.setSelected(insertDots == 1);
			doubleDotted.setSelected(insertDots == 2);
			staccato.setSelected(insertStaccato);
			tenuto.setSelected(insertTenuto);
			accent.setSelected(insertAccent);
			grace.setSelected(insertGrace);
		}
		if (dotAction != null) {
			dotAction.syncState();
		}
		if (doubleDotAction != null) {
			doubleDotAction.syncState();
		}
		if (staccatoAction != null) {
			staccatoAction.syncState();
		}
		if (tenutoAction != null) {
			tenutoAction.syncState();
		}
		if (accentAction != null) {
			accentAction.syncState();
		}
		if (graceAction != null) {
			graceAction.syncState();
		}
	}

	private void setInsertHairPin(final HairPin hairPin) {
		insertHairPin = hairPin;
		refreshHairPinButtons(currentEditor.get());
	}

	private boolean isEffectiveHairPin(final HairPin hairPin) {
		final ScoreEditor editor = currentEditor.get();
		if (editor != null && editor.hasSelection()) {
			return editor.isHairPinOnSelection(hairPin);
		}
		return insertHairPin == hairPin;
	}

	private void refreshHairPinButtons(final ScoreEditor editor) {
		final boolean hasSelection = editor != null && editor.hasSelection();
		if (hasSelection) {
			hairpinCrescendo.setSelected(editor.isHairPinOnSelection(HairPin.CRESCENDO));
			hairpinDiminuendo.setSelected(editor.isHairPinOnSelection(HairPin.DIMINUENDO));
		} else {
			hairpinCrescendo.setSelected(insertHairPin == HairPin.CRESCENDO);
			hairpinDiminuendo.setSelected(insertHairPin == HairPin.DIMINUENDO);
		}
		if (hairpinCrescendoAction != null) {
			hairpinCrescendoAction.syncState();
		}
		if (hairpinDiminuendoAction != null) {
			hairpinDiminuendoAction.syncState();
		}
	}

	private class ToolBarActionsImpl implements ToolBarActions {

		@Override
		public void setMuteStaff(final boolean selected) {
			muteStaff.setSelected(selected);
		}

		@Override
		public boolean isMuteStaff() {
			return muteStaff.isSelected();
		}

		@Override
		public void setViewerMode(final boolean selected) {
			viewerMode.setSelected(selected);
		}

		@Override
		public boolean isViewerMode() {
			return viewerMode.isSelected();
		}

		@Override
		public void setLayeringMode(final boolean selected) {
			layeringMode.setSelected(selected);
		}

		@Override
		public boolean isLayeringMode() {
			return layeringMode.isSelected();
		}

		@Override
		public void setSlur(final boolean selected) {
			setSlurArmed(selected);
		}

		@Override
		public boolean isSlur() {
			return slurArmed;
		}

		@Override
		public void setTie(final boolean selected) {
			setTieArmed(selected);
		}

		@Override
		public boolean isTie() {
			return tieArmed;
		}

		@Override
		public void setStemDirection(final StemDirection direction) {
			setInsertStemDirection(direction);
		}

		@Override
		public StemDirection getStemDirection() {
			return insertStemDirection;
		}

		@Override
		public void setDots(final int dots) {
			setInsertDots(dots);
		}

		@Override
		public int getDots() {
			return insertDots;
		}

		@Override
		public void setStaccato(final boolean selected) {
			setInsertArticulation(Articulation.STACCATO, selected);
		}

		@Override
		public boolean isStaccato() {
			return insertStaccato;
		}

		@Override
		public void setTenuto(final boolean selected) {
			setInsertArticulation(Articulation.TENUTO, selected);
		}

		@Override
		public boolean isTenuto() {
			return insertTenuto;
		}

		@Override
		public void setAccent(final boolean selected) {
			setInsertArticulation(Articulation.ACCENT, selected);
		}

		@Override
		public boolean isAccent() {
			return insertAccent;
		}

		@Override
		public void setGrace(final boolean selected) {
			setInsertArticulation(Articulation.GRACE, selected);
		}

		@Override
		public boolean isGrace() {
			return insertGrace;
		}

		@Override
		public void setHairPin(final HairPin hairPin) {
			setInsertHairPin(hairPin);
		}

		@Override
		public HairPin getHairPin() {
			return insertHairPin;
		}

		@Override
		public void refresh() {
			// TODO Auto-generated method stub

		}

	}

	private static class ToggleIconButton extends JToggleButton {
		private static final long serialVersionUID = 3512735392241410549L;

		ToggleIconButton(final String icon) {
			super(icon);

			setFocusPainted(false);
			setMargin(new Insets(2, 2, 2, 2));
		}

		ToggleIconButton(final Icon icon) {
			super();
			setIcon(icon);

			setFocusPainted(false);
			setMargin(new Insets(2, 2, 2, 2));
			putClientProperty("JButton.buttonType", "toolBarButton");
			setPreferredSize(new Dimension(26, 32));
		}

		@Override
		public Color getForeground() {
			return isSelected() ? ThemeColor.ACTIVE_STAFF.getColor() : ThemeColor.INACTIVE_STAFF.getColor();
		}
	}

	/**
	 * Akin to JSeparator
	 */
	private static class ToolSeparator extends JComponent {
		private static final long serialVersionUID = 4406118386715527663L;

		private static final Dimension DIMENSION = new Dimension(5, 24);

		@Override
		protected void paintComponent(final Graphics g) {
			// FlatLAF uses "Separator.foreground" for standard lines
			g.setColor(UIManager.getColor("Separator.foreground"));
			// Draw centered vertically
			final int midX = getWidth() / 2;
			final int y1 = 2;
			final int y2 = getHeight() - 2;
			g.drawLine(midX, y1, midX, y2);
		}

		@Override
		public Dimension getPreferredSize() {
			return DIMENSION;
		}

		@Override
		public Dimension getMaximumSize() {
			return DIMENSION;
		}

		@Override
		public Dimension getMinimumSize() {
			return DIMENSION;
		}
	}

	public MainFrame(final ApplicationContext context) {
		super("Macchiato - Music Notation Editor");
		setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
		setLocationRelativeTo(null); // Center the frame on the screen
		setResizable(true);

		this.context = context;
		fileHistory = FileHistory.load(context.getOptions());
		ThemeColor.initializeColors(context.getOptions());

		final ToolBarActions toolBarActions = new ToolBarActionsImpl();
		context.setToolBarActions(toolBarActions);

		tools = new JToolBar();
		final ActionListener refreshEditorAction = e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null) { // should never be null, but...
				editor.refreshFromToolBar();
			}
		};
		viewerMode = new ToggleIconButton("\uD83D\uDC53");
		viewerMode.setToolTipText("Viewer Mode");
		viewerMode.setEnabled(false);
		viewerMode.addActionListener(refreshEditorAction);
		viewerMode.setFocusable(false);
		tools.add(viewerMode);
		layeringMode = new ToggleIconButton("\u21F6");
		layeringMode.setToolTipText("Allow Layering in Edit Mode");
		layeringMode.setEnabled(false);
		layeringMode.addActionListener(refreshEditorAction);
		layeringMode.setFocusable(false);
		tools.add(layeringMode);
		tools.add(new ToolSeparator());
		muteStaff = new ToggleIconButton("\uD83D\uDD07");
		muteStaff.setToolTipText("Mute Staff");
		muteStaff.setEnabled(false);
		muteStaff.addActionListener(refreshEditorAction);
		muteStaff.setFocusable(false);
		tools.add(muteStaff);

		tools.add(new ToolSeparator());

		playPauseButton = new PlayPauseButton(context);
		stopButton = playPauseButton.getStopButton();
		playPauseButton.setEnabled(false);
		tools.add(playPauseButton);
		tools.add(stopButton);

		tools.add(new ToolSeparator());

		noteAccidentalButtons = new NoteAccidentalButtons(context);
		for (final JToggleButton button : noteAccidentalButtons.getButtons()) {
			tools.add(button);
		}
		noteAccidentalButtons.setEnabled(false);

		tools.add(new ToolSeparator());

		noteDurationButtons = new NoteDurationButtons(context);
		for (final JToggleButton button : noteDurationButtons.getButtons()) {
			tools.add(button);
		}
		noteDurationButtons.setEnabled(false);

		tools.add(new ToolSeparator());

		dotted = new ToggleIconButton(new NoteAttributeIcon(context.getMusicFont(), NoteAttributeIcon.Type.DOTTED));
		dotted.setToolTipText("Dotted (.)");
		dotted.setEnabled(false);
		dotted.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleDotsOnSelection(1);
			} else {
				setInsertDots(dotted.isSelected() ? 1 : 0);
			}
			refreshNoteAttributeButtons(editor);
		});
		dotted.setFocusable(false);
		tools.add(dotted);

		doubleDotted = new ToggleIconButton(
				new NoteAttributeIcon(context.getMusicFont(), NoteAttributeIcon.Type.DOUBLE_DOTTED));
		doubleDotted.setToolTipText("Double Dotted (:)");
		doubleDotted.setEnabled(false);
		doubleDotted.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleDotsOnSelection(2);
			} else {
				setInsertDots(doubleDotted.isSelected() ? 2 : 0);
			}
			refreshNoteAttributeButtons(editor);
		});
		doubleDotted.setFocusable(false);
		tools.add(doubleDotted);

		slur = new ToggleIconButton(new SlurTieIcon(context.getMusicFont(), SlurTieIcon.Type.SLUR));
		slur.setToolTipText("Slur (;)");
		slur.setEnabled(false);
		slur.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleSlurOnSelection();
			} else {
				slurArmed = slur.isSelected();
			}
			refreshSlurTieButtons(editor);
		});
		slur.setFocusable(false);
		tools.add(slur);

		tie = new ToggleIconButton(new SlurTieIcon(context.getMusicFont(), SlurTieIcon.Type.TIE));
		tie.setToolTipText("Tie (/)");
		tie.setEnabled(false);
		tie.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleTieOnSelection();
			} else {
				tieArmed = tie.isSelected();
			}
			refreshSlurTieButtons(editor);
		});
		tie.setFocusable(false);
		tools.add(tie);

		staccato = new ToggleIconButton(new NoteAttributeIcon(context.getMusicFont(), NoteAttributeIcon.Type.STACCATO));
		staccato.setToolTipText("Staccato (,)");
		staccato.setEnabled(false);
		staccato.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleArticulationOnSelection(Articulation.STACCATO);
			} else {
				setInsertArticulation(Articulation.STACCATO, staccato.isSelected());
			}
			refreshNoteAttributeButtons(editor);
		});
		staccato.setFocusable(false);
		tools.add(staccato);

		tenuto = new ToggleIconButton(new NoteAttributeIcon(context.getMusicFont(), NoteAttributeIcon.Type.TENUTO));
		tenuto.setToolTipText("Tenuto (_)");
		tenuto.setEnabled(false);
		tenuto.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleArticulationOnSelection(Articulation.TENUTO);
			} else {
				setInsertArticulation(Articulation.TENUTO, tenuto.isSelected());
			}
			refreshNoteAttributeButtons(editor);
		});
		tenuto.setFocusable(false);
		tools.add(tenuto);

		accent = new ToggleIconButton(new NoteAttributeIcon(context.getMusicFont(), NoteAttributeIcon.Type.ACCENT));
		accent.setToolTipText("Accent (!)");
		accent.setEnabled(false);
		accent.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleArticulationOnSelection(Articulation.ACCENT);
			} else {
				setInsertArticulation(Articulation.ACCENT, accent.isSelected());
			}
			refreshNoteAttributeButtons(editor);
		});
		accent.setFocusable(false);
		tools.add(accent);

		grace = new ToggleIconButton(new NoteAttributeIcon(context.getMusicFont(), NoteAttributeIcon.Type.GRACE));
		grace.setToolTipText("Grace (=)");
		grace.setEnabled(false);
		grace.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleArticulationOnSelection(Articulation.GRACE);
			} else {
				setInsertArticulation(Articulation.GRACE, grace.isSelected());
			}
			refreshNoteAttributeButtons(editor);
		});
		grace.setFocusable(false);
		tools.add(grace);

		tools.add(new ToolSeparator());

		stemUp = new ToggleIconButton(new StemDirectionIcon(context.getMusicFont(), StemDirection.UP));
		stemUp.setToolTipText("Beam Up (Shift+Up)");
		stemUp.setEnabled(false);
		stemUp.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleStemDirectionOnSelection(StemDirection.UP);
			} else {
				setInsertStemDirection(stemUp.isSelected() ? StemDirection.UP : StemDirection.AUTO);
			}
			refreshStemDirectionButtons(editor);
		});
		stemUp.setFocusable(false);
		tools.add(stemUp);

		stemDown = new ToggleIconButton(new StemDirectionIcon(context.getMusicFont(), StemDirection.DOWN));
		stemDown.setToolTipText("Beam Down (Shift+Down)");
		stemDown.setEnabled(false);
		stemDown.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleStemDirectionOnSelection(StemDirection.DOWN);
			} else {
				setInsertStemDirection(stemDown.isSelected() ? StemDirection.DOWN : StemDirection.AUTO);
			}
			refreshStemDirectionButtons(editor);
		});
		stemDown.setFocusable(false);
		tools.add(stemDown);

		tools.add(new ToolSeparator());

		hairpinCrescendo = new ToggleIconButton(new HairpinIcon(HairPin.CRESCENDO));
		hairpinCrescendo.setToolTipText("Crescendo (<)");
		hairpinCrescendo.setEnabled(false);
		hairpinCrescendo.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleHairPinOnSelection(HairPin.CRESCENDO);
			} else {
				setInsertHairPin(hairpinCrescendo.isSelected() ? HairPin.CRESCENDO : null);
			}
			refreshHairPinButtons(editor);
		});
		hairpinCrescendo.setFocusable(false);
		tools.add(hairpinCrescendo);

		hairpinDiminuendo = new ToggleIconButton(new HairpinIcon(HairPin.DIMINUENDO));
		hairpinDiminuendo.setToolTipText("Diminuendo (>)");
		hairpinDiminuendo.setEnabled(false);
		hairpinDiminuendo.addActionListener(e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null && editor.hasSelection()) {
				editor.toggleHairPinOnSelection(HairPin.DIMINUENDO);
			} else {
				setInsertHairPin(hairpinDiminuendo.isSelected() ? HairPin.DIMINUENDO : null);
			}
			refreshHairPinButtons(editor);
		});
		hairpinDiminuendo.setFocusable(false);
		tools.add(hairpinDiminuendo);

		tools.add(Box.createHorizontalGlue());
		tools.setFocusable(false);

		initActions();
		if (slurAction != null) {
			slurAction.syncState();
		}
		if (tieAction != null) {
			tieAction.syncState();
		}
		if (stemUpAction != null) {
			stemUpAction.syncState();
		}
		if (stemDownAction != null) {
			stemDownAction.syncState();
		}
		if (dotAction != null) {
			dotAction.syncState();
		}
		if (doubleDotAction != null) {
			doubleDotAction.syncState();
		}
		if (staccatoAction != null) {
			staccatoAction.syncState();
		}
		if (tenutoAction != null) {
			tenutoAction.syncState();
		}
		if (accentAction != null) {
			accentAction.syncState();
		}
		if (graceAction != null) {
			graceAction.syncState();
		}
		if (hairpinCrescendoAction != null) {
			hairpinCrescendoAction.syncState();
		}
		if (hairpinDiminuendoAction != null) {
			hairpinDiminuendoAction.syncState();
		}

		menubar = new MainMenuBar(context);
		setJMenuBar(menubar);

		tabs = new JTabbedPane(SwingConstants.BOTTOM, JTabbedPane.SCROLL_TAB_LAYOUT);
		tabs.addChangeListener(e -> {
			final int idx = tabs.getSelectedIndex();
			if (idx >= 0) {
				final JPanel panel = (JPanel) tabs.getComponentAt(idx);
				final JScrollPane scroll = (JScrollPane) panel.getComponent(0);
				final ScoreEditor editor = (ScoreEditor) scroll.getViewport().getView();
				viewerMode.setEnabled(true);
				layeringMode.setEnabled(true);
				muteStaff.setEnabled(true);
				dotted.setEnabled(true);
				doubleDotted.setEnabled(true);
				slur.setEnabled(true);
				tie.setEnabled(true);
				staccato.setEnabled(true);
				tenuto.setEnabled(true);
				accent.setEnabled(true);
				grace.setEnabled(true);
				stemUp.setEnabled(true);
				stemDown.setEnabled(true);
				hairpinCrescendo.setEnabled(true);
				hairpinDiminuendo.setEnabled(true);
				playPauseButton.setEnabled(true);
				playPauseButton.setScoreEditor(editor);
				noteDurationButtons.setEnabled(true);
				noteAccidentalButtons.setEnabled(true);
				currentEditor.set(editor);
				context.getActionRegistry().setActiveEditor(editor);
				editor.syncNotationTypeface();
				refreshSlurTieButtons(editor);
				refreshNoteAttributeButtons(editor);
				refreshStemDirectionButtons(editor);
				refreshHairPinButtons(editor);
				SwingUtilities.invokeLater(editor::refreshToolBar);
				SwingUtilities.invokeLater(editor::requestFocusInWindow);
			} else {
				viewerMode.setSelected(false);
				viewerMode.setEnabled(false);
				layeringMode.setSelected(false);
				layeringMode.setEnabled(false);
				muteStaff.setSelected(false);
				muteStaff.setEnabled(false);
				slurArmed = false;
				tieArmed = false;
				dotted.setSelected(false);
				dotted.setEnabled(false);
				doubleDotted.setSelected(false);
				doubleDotted.setEnabled(false);
				slur.setEnabled(false);
				tie.setEnabled(false);
				staccato.setSelected(false);
				staccato.setEnabled(false);
				tenuto.setSelected(false);
				tenuto.setEnabled(false);
				accent.setSelected(false);
				accent.setEnabled(false);
				grace.setSelected(false);
				grace.setEnabled(false);
				refreshSlurTieButtons(null);
				stemUp.setEnabled(false);
				stemDown.setEnabled(false);
				hairpinCrescendo.setSelected(false);
				hairpinCrescendo.setEnabled(false);
				hairpinDiminuendo.setSelected(false);
				hairpinDiminuendo.setEnabled(false);
				insertStemDirection = StemDirection.AUTO;
				insertHairPin = null;
				insertDots = 0;
				insertStaccato = false;
				insertTenuto = false;
				insertAccent = false;
				insertGrace = false;
				playPauseButton.setSelected(false);
				playPauseButton.setScoreEditor(null);
				playPauseButton.setEnabled(false);
				stopButton.setSelected(false);
				stopButton.setEnabled(false);
				noteDurationButtons.setEnabled(false);
				noteAccidentalButtons.setEnabled(false);
				currentEditor.set(null);
				context.getActionRegistry().setActiveEditor(null);
				refreshNoteAttributeButtons(null);
				refreshStemDirectionButtons(null);
				refreshHairPinButtons(null);
			}
		});

		final JPanel content = new JPanel(new BorderLayout());
		content.add(tools, BorderLayout.NORTH);
		content.add(tabs, BorderLayout.CENTER);

		setContentPane(content);

		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(final WindowEvent e) {
				closeApplication();
			}
		});
		addWindowFocusListener(new WindowAdapter() {
			@Override
			public void windowGainedFocus(final WindowEvent e) {
				context.getMidiPortManager().setWindowActive(true);
			}

			@Override
			public void windowLostFocus(final WindowEvent e) {
				if (context.getOptions().getMidiPortUsage() == MidiPortUsage.WHILE_ACTIVE) {
					playPauseButton.stopFromPolicy();
				}
				context.getMidiPortManager().setWindowActive(false);
			}
		});

		setupKeyBindings();

		setSize(1024, 768);
		setLocationRelativeTo(null); // Center the frame on the screen
	}

	private void setupKeyBindings() {
		final JRootPane root = getRootPane();
		context.getActionRegistry().installKeyBindings(
				root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW), root.getActionMap());
	}

	private void closeApplication() {
		LOGGER.debug("Closing application");
		for (final ScoreEditor editor : List.copyOf(editors)) {
			if (!discardEditor(editor)) {
				return;
			}
		}
		context.getMidiPortManager().shutdown();
		dispose();
		System.exit(0);
	}

	private ScoreEditor createEditor(final String title, final Score score) {
		return createEditor(title, score, null, false);
	}

	private ScoreEditor createEditor(final String title, final Score score, final Path path, final boolean fromNwctxt) {
		final ScoreEditor result = new ScoreEditor(title, score, context, menubar, noteDurationButtons,
				noteAccidentalButtons);
		result.addSelectionListener(() -> {
			refreshSlurTieButtons(result);
			refreshNoteAttributeButtons(result);
			refreshStemDirectionButtons(result);
			refreshHairPinButtons(result);
		});

		result.lockCompute();

		final JPanel noteEditorPanel = new JPanel();
		noteEditorPanel.setLayout(new BorderLayout());
		final JScrollPane noteEditorScroll = new JScrollPane();
		noteEditorScroll.setViewport(new ScoreReminderViewport());
		noteEditorScroll.getViewport().setScrollMode(JViewport.BACKINGSTORE_SCROLL_MODE);
		noteEditorScroll.setViewportView(result);
		noteEditorScroll.setColumnHeaderView(result.getBarsHeader());
		noteEditorScroll.setRowHeaderView(result.getStavesHeader());
		noteEditorPanel.add(noteEditorScroll, BorderLayout.CENTER);

		disableScrollPaneKeyboardNavigation(noteEditorScroll);

		editors.add(result);
		if (path != null) {
			editorPaths.put(result, path);
		}
		if (fromNwctxt) {
			nwctxtImports.add(result);
		}
		addTab(result, noteEditorPanel);

		// Ensure tool bar is in sync with editor
		SwingUtilities.invokeLater(result::refreshToolBar);
		// Ensure focus after tab is selected and UI is updated
		SwingUtilities.invokeLater(result::requestFocusInWindow);

		result.unlockCompute();
		warmUp(result);
		return result;
	}

	private void warmUp(final ScoreEditor editor) {
		final Thread warm = new Thread(editor::warmUpLayout, "macchiato-layout-warmup");
		warm.setDaemon(true);
		warm.start();
	}

	private static void disableScrollPaneKeyboardNavigation(final JScrollPane scrollPane) {
		final InputMap inputMap = scrollPane.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);

		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "none");

		// Optional: disable PageUp / PageDown / Home / End scrolling as well
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_UP, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_DOWN, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_HOME, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_END, 0), "none");
	}

	private void saveEditor(final ScoreEditor editor) {
		final Path path = editorPaths.get(editor);
		if (path == null || nwctxtImports.contains(editor)) {
			saveEditorAs(editor);
			return;
		}
		try {
			writeMgz(editor, path);
		} catch (final IOException e) {
			LOGGER.debug("could not save file", e);
			JOptionPane.showMessageDialog(MainFrame.this,
					"<html>Error saving file <b>" + path + "</b>:<br/><br/><i>" + e.getMessage() + "</i></html>",
					"Application Error", JOptionPane.ERROR_MESSAGE);
		}
	}

	private void saveEditorAs(final ScoreEditor editor) {
		final JFileChooser fc = new JFileChooser();
		fc.setCurrentDirectory(context.getCurrentDirectory());
		fc.setFileSelectionMode(JFileChooser.FILES_ONLY);
		fc.addChoosableFileFilter(new FileNameExtensionFilter("Macchiato-gui files", "mgz"));
		fc.setAcceptAllFileFilterUsed(false);
		if (fc.showSaveDialog(MainFrame.this) != JFileChooser.APPROVE_OPTION) {
			return;
		}
		final File selected = fc.getSelectedFile();
		final Path path = selected.getName().toLowerCase().endsWith(".mgz")
				? selected.toPath()
				: selected.toPath().resolveSibling(selected.getName() + ".mgz");
		context.setCurrentDirectory(path.getParent().toFile());
		try {
			writeMgz(editor, path);
			editorPaths.put(editor, path);
			nwctxtImports.remove(editor);
			editor.setName(path.getFileName().toString());
			updateTabTitle(editor);
		} catch (final IOException | RuntimeException e) {
			LOGGER.debug("could not save file as", e);
			JOptionPane.showMessageDialog(MainFrame.this,
					"<html>Error saving file <b>" + path + "</b>:<br/><br/><i>" + e.getMessage() + "</i></html>",
					"Application Error", JOptionPane.ERROR_MESSAGE);
		}
	}

	private void saveAllEditors() {
		for (final ScoreEditor editor : List.copyOf(editors)) {
			saveEditor(editor);
		}
	}

	private void writeMgz(final ScoreEditor editor, final Path path) throws IOException {
		new MgzScoreWriter().write(editor.getScore(), editor.snapshotUiState(), path);
		editor.markClean();
		rememberFile(path);
	}

	private void updateTabTitle(final ScoreEditor editor) {
		for (int i = 0; i < tabs.getTabCount(); i++) {
			final JPanel panel = (JPanel) tabs.getComponentAt(i);
			final JScrollPane scroll = (JScrollPane) panel.getComponent(0);
			if (scroll.getViewport().getView() == editor) {
				tabs.setTitleAt(i, editor.getName());
				return;
			}
		}
	}

	private boolean discardEditor(final ScoreEditor editor) {
		if (!editor.isDirty()) {
			return true;
		}
		final int choice = JOptionPane.showOptionDialog(MainFrame.this,
				"Save the changes to \"" + editor.getName() + "\" before closing?", "Unsaved changes",
				JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE, null,
				new String[] { "Save", "Don't Save", "Cancel" }, "Save");
		return switch (choice) {
			case JOptionPane.YES_OPTION -> {
				saveEditor(editor);
				yield true;
			}
			case JOptionPane.NO_OPTION -> true;
			default -> false;
		};
	}

	private void addTab(final ScoreEditor editor, final JPanel noteEditorPanel) {
		tabs.addTab(editor.getName(), noteEditorPanel);
		final JMenuItem item = new JMenuItem(editor.getName());
		item.addActionListener(e -> tabs.setSelectedIndex(tabs.indexOfComponent(noteEditorPanel)));

		final int index = tabs.indexOfComponent(noteEditorPanel);
		tabs.setTabComponentAt(index, new ButtonTabComponent(editor, tabs, (i) -> {
			if (!discardEditor(editor)) {
				return false;
			}
			editors.remove(editor);
			menubar.getWindowMenu().remove(item);
			return true;
		}));
		tabs.setSelectedIndex(index);

		menubar.getWindowMenu().add(item);
	}

}
