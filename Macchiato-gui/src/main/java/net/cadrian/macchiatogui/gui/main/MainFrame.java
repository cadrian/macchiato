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
import java.io.IOException;
import java.awt.KeyboardFocusManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.Box;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MidiPortUsage;
import net.cadrian.macchiatogui.gui.action.NoteheadPaletteAction;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionMetadata;
import net.cadrian.macchiatogui.gui.action.IntBinding;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;
import net.cadrian.macchiatogui.gui.action.CharacterShortcutDispatcher;
import net.cadrian.macchiatogui.gui.action.NewFileAction;
import net.cadrian.macchiatogui.gui.action.NoteAttributeAction;
import net.cadrian.macchiatogui.gui.action.NoteDotAction;
import net.cadrian.macchiatogui.gui.action.OpenFileAction;
import net.cadrian.macchiatogui.gui.action.PlayPauseScoreAction;
import net.cadrian.macchiatogui.gui.action.PrintAction;
import net.cadrian.macchiatogui.gui.action.PrintPreviewAction;
import net.cadrian.macchiatogui.gui.action.ExportPdfAction;
import net.cadrian.macchiatogui.gui.action.QuitAction;
import net.cadrian.macchiatogui.gui.action.SaveAllFilesAction;
import net.cadrian.macchiatogui.gui.action.SaveFileAction;
import net.cadrian.macchiatogui.gui.action.SaveFileAsAction;
import net.cadrian.macchiatogui.gui.action.ShowAboutAction;
import net.cadrian.macchiatogui.gui.action.ShowFileHistoryAction;
import net.cadrian.macchiatogui.gui.action.ShowFileInfoAction;
import net.cadrian.macchiatogui.gui.action.ShowManageObjectsAction;
import net.cadrian.macchiatogui.gui.action.ShowUserToolAction;
import net.cadrian.macchiatogui.gui.action.HairPinAction;
import net.cadrian.macchiatogui.gui.action.ShowOptionsAction;
import net.cadrian.macchiatogui.gui.action.StemDirectionAction;
import net.cadrian.macchiatogui.gui.action.SlurTieAction;
import net.cadrian.macchiatogui.gui.action.StopScoreAction;
import net.cadrian.macchiatogui.gui.action.ToggleBinding;
import net.cadrian.macchiatogui.gui.action.ToggleCrosshairAction;
import net.cadrian.macchiatogui.gui.action.ToggleLayeringModeAction;
import net.cadrian.macchiatogui.gui.action.ToggleMuteStaffAction;
import net.cadrian.macchiatogui.gui.action.ToggleViewerModeAction;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.menu.MainMenuBar;
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;
import net.cadrian.macchiatogui.gui.dialog.ManageObjectsDialog;
import net.cadrian.macchiatogui.gui.dialog.UserToolDialog;
import net.cadrian.macchiatogui.gui.options.OptionsDialog;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class MainFrame extends JFrame {

	private static final long serialVersionUID = 8333866962573842094L;

	private static final Logger LOGGER = LoggerFactory.getLogger(MainFrame.class);

	private final ApplicationContext context;
	private final MainFrameFileController fileController;
	private final JToolBar tools;
	private final JTabbedPane tabs;
	private final MainMenuBar menubar;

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
	private final ToggleIconButton staccatissimo;
	private final ToggleIconButton marcato;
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
	private boolean insertStaccatissimo;
	private boolean insertMarcato;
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
	private NoteAttributeAction staccatissimoAction;
	private NoteAttributeAction marcatoAction;
	private NoteAttributeAction tenutoAction;
	private NoteAttributeAction accentAction;
	private NoteAttributeAction graceAction;
	private HairPinAction hairpinCrescendoAction;
	private HairPinAction hairpinDiminuendoAction;

	private final NoteAccidentalButtons noteAccidentalButtons;
	private final NoteDurationButtons noteDurationButtons;
	private ItemColorButton itemColorCombo;
	private String insertItemColor;
	private NoteheadShape insertNoteheadShape = NoteheadShape.STANDARD;
	private NoteheadButton noteheadButton;

	private void initActions() {
		final ActionRegistry reg = context.getActionRegistry();
		reg.register(new NewFileAction(fileController::newFile));
		reg.register(new OpenFileAction(fileController::openFileDialog));
		reg.register(new SaveFileAction(fileController::saveEditor));
		reg.register(new SaveFileAsAction(fileController::saveEditorAs));
		reg.register(new SaveAllFilesAction(fileController::saveAllEditors));
		reg.register(new ShowFileInfoAction(ScoreEditor::editFileInfo));
		reg.register(new PrintPreviewAction());
		reg.register(new PrintAction());
		reg.register(new ExportPdfAction());
		reg.register(new ShowFileHistoryAction(fileController::showFileHistory));
		reg.register(new QuitAction(this::closeApplication));
		reg.register(new ShowManageObjectsAction(() -> new ManageObjectsDialog(MainFrame.this, context,
				context.getPluginCatalog(), currentEditor() == null ? null : currentEditor().getScore())
				.setVisible(true)));
		reg.register(new ShowUserToolAction(() -> {
			final ScoreEditor editor = currentEditor();
			if (editor == null) {
				return;
			}
			final UserToolDialog dialog = new UserToolDialog(MainFrame.this, context);
			dialog.showDialog();
			final var descriptor = dialog.getSelectedDescriptor(); // retained for testability
			if (descriptor != null) {
				editor.runUserTool(descriptor);
			}
		}));
		reg.register(new ShowOptionsAction(() -> new OptionsDialog(MainFrame.this, context).setVisible(true)));
		reg.register(new ShowAboutAction(() -> LOGGER.debug("show about")));

		final ToggleCrosshairAction crosshairAction = new ToggleCrosshairAction(
				() -> context.getOptions().isShowCrosshair(),
				selected -> {
					context.getOptions().setShowCrosshair(selected);
					try {
						context.getOptions().save();
					} catch (final IOException ex) {
						LOGGER.error("Could not save options", ex);
					}
					final ScoreEditor editor = currentEditor();
					if (editor != null) {
						editor.repaint();
					}
				});
		reg.overrideStub(crosshairAction);
		crosshairAction.syncState();

		reg.register(new ToggleViewerModeAction(
				() -> viewerMode.isSelected(),
				selected -> {
					viewerMode.setSelected(selected);
					final ScoreEditor editor = currentEditor();
					if (editor != null) {
						editor.refreshFromToolBar();
					}
				}));

		reg.register(new ToggleLayeringModeAction(
				() -> layeringMode.isSelected(),
				selected -> {
					layeringMode.setSelected(selected);
					final ScoreEditor editor = currentEditor();
					if (editor != null) {
						editor.refreshFromToolBar();
					}
				}));

		reg.register(new ToggleMuteStaffAction(
				() -> muteStaff.isSelected(),
				selected -> {
					muteStaff.setSelected(selected);
					final ScoreEditor editor = currentEditor();
					if (editor != null) {
						editor.refreshFromToolBar();
					}
				}));

		slurAction = new SlurTieAction(SlurTieAction.Type.SLUR,
				new ActionMetadata(ActionId.NOTE_ARTICULATION_SLUR, "Slur", KeyEvent.VK_S,
						KeyStroke.getKeyStroke(KeyEvent.VK_SEMICOLON, 0)),
				new ToggleBinding(() -> slurArmed, selected -> setSlurArmed(selected)));
		reg.overrideStub(slurAction);

		tieAction = new SlurTieAction(SlurTieAction.Type.TIE,
				new ActionMetadata(ActionId.NOTE_ARTICULATION_TIE, "Tie", KeyEvent.VK_T,
						KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, 0)),
				new ToggleBinding(() -> tieArmed, selected -> setTieArmed(selected)));
		tieAction.withSecondaryKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, InputEvent.SHIFT_DOWN_MASK));
		tieAction.withSecondaryKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_COLON, InputEvent.SHIFT_DOWN_MASK));
		reg.overrideStub(tieAction);

		stemUpAction = new StemDirectionAction(StemDirection.UP,
				new ActionMetadata(ActionId.NOTE_STEM_UP, "Stem Up", KeyEvent.VK_M,
						KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.SHIFT_DOWN_MASK)),
				new ToggleBinding(() -> isEffectiveStemDirection(StemDirection.UP),
						selected -> setInsertStemDirection(selected ? StemDirection.UP : StemDirection.AUTO)));
		reg.overrideStub(stemUpAction);

		stemDownAction = new StemDirectionAction(StemDirection.DOWN,
				new ActionMetadata(ActionId.NOTE_STEM_DOWN, "Stem Down", KeyEvent.VK_M,
						KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.SHIFT_DOWN_MASK)),
				new ToggleBinding(() -> isEffectiveStemDirection(StemDirection.DOWN),
						selected -> setInsertStemDirection(selected ? StemDirection.DOWN : StemDirection.AUTO)));
		reg.overrideStub(stemDownAction);

		dotAction = new NoteDotAction(NoteDotAction.Mode.CYCLE,
				new ActionMetadata(ActionId.NOTE_ARTICULATION_DOT, "Dot", KeyEvent.VK_O,
						KeyStroke.getKeyStroke(KeyEvent.VK_PERIOD, 0)),
				new ToggleBinding(() -> isEffectiveDots(1), null), new IntBinding(() -> insertDots, this::setInsertDots));
		dotAction.withSecondaryKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_PERIOD, InputEvent.SHIFT_DOWN_MASK));
		dotAction.withSecondaryKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_SEMICOLON, InputEvent.SHIFT_DOWN_MASK));
		reg.overrideStub(dotAction);

		doubleDotAction = new NoteDotAction(NoteDotAction.Mode.DOUBLE,
				new ActionMetadata(ActionId.NOTE_ARTICULATION_DOUBLE_DOT, "Double Dot", KeyEvent.VK_O,
						KeyStroke.getKeyStroke(KeyEvent.VK_COLON, 0)),
				new ToggleBinding(() -> isEffectiveDots(2), null), new IntBinding(() -> insertDots, this::setInsertDots));
		reg.overrideStub(doubleDotAction);

		staccatoAction = new NoteAttributeAction(Articulation.STACCATO,
				new ActionMetadata(ActionId.NOTE_ARTICULATION_STACCATO, "Staccato", KeyEvent.VK_S,
						KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, 0)),
				new ToggleBinding(() -> isEffectiveArticulation(Articulation.STACCATO),
						selected -> setInsertArticulation(Articulation.STACCATO, selected)));
		reg.overrideStub(staccatoAction);

		tenutoAction = new NoteAttributeAction(Articulation.TENUTO,
				new ActionMetadata(ActionId.NOTE_ARTICULATION_TENUTO, "Tenuto", KeyEvent.VK_T,
						KeyStroke.getKeyStroke(KeyEvent.VK_UNDERSCORE, 0)),
				new ToggleBinding(() -> isEffectiveArticulation(Articulation.TENUTO),
						selected -> setInsertArticulation(Articulation.TENUTO, selected)));
		reg.overrideStub(tenutoAction);

		accentAction = new NoteAttributeAction(Articulation.ACCENT,
				new ActionMetadata(ActionId.NOTE_ARTICULATION_ACCENT, "Accent", KeyEvent.VK_E,
						KeyStroke.getKeyStroke(KeyEvent.VK_EXCLAMATION_MARK, 0)),
				new ToggleBinding(() -> isEffectiveArticulation(Articulation.ACCENT),
						selected -> setInsertArticulation(Articulation.ACCENT, selected)));
		reg.overrideStub(accentAction);

		staccatissimoAction = new NoteAttributeAction(Articulation.STACCATISSIMO,
				new ActionMetadata(ActionId.NOTE_ARTICULATION_STACCATISSIMO, "Staccatissimo", KeyEvent.VK_S,
						KeyStroke.getKeyStroke(KeyEvent.VK_QUOTE, 0)),
				new ToggleBinding(() -> isEffectiveArticulation(Articulation.STACCATISSIMO),
						selected -> setInsertArticulation(Articulation.STACCATISSIMO, selected)));
		reg.overrideStub(staccatissimoAction);

		marcatoAction = new NoteAttributeAction(Articulation.MARCATO,
				new ActionMetadata(ActionId.NOTE_ARTICULATION_MARCATO, "Marcato", KeyEvent.VK_M,
						KeyStroke.getKeyStroke(KeyEvent.VK_CIRCUMFLEX, 0)),
				new ToggleBinding(() -> isEffectiveArticulation(Articulation.MARCATO),
						selected -> setInsertArticulation(Articulation.MARCATO, selected)));
		reg.overrideStub(marcatoAction);

		graceAction = new NoteAttributeAction(Articulation.GRACE,
				new ActionMetadata(ActionId.NOTE_DURATION_GRACE, "Grace", KeyEvent.VK_G,
						KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, 0)),
				new ToggleBinding(() -> isEffectiveArticulation(Articulation.GRACE),
						selected -> setInsertArticulation(Articulation.GRACE, selected)));
		reg.overrideStub(graceAction);

		hairpinCrescendoAction = new HairPinAction(HairPin.CRESCENDO,
				new ActionMetadata(ActionId.NOTE_DYNAMICS_CRESCENDO, "Crescendo", KeyEvent.VK_R,
						KeyStroke.getKeyStroke(KeyEvent.VK_LESS, 0)),
				new ToggleBinding(() -> isEffectiveHairPin(HairPin.CRESCENDO),
						selected -> setInsertHairPin(selected ? HairPin.CRESCENDO : null)));
		reg.overrideStub(hairpinCrescendoAction);

		hairpinDiminuendoAction = new HairPinAction(HairPin.DIMINUENDO,
				new ActionMetadata(ActionId.NOTE_DYNAMICS_DIMINUENDO, "Diminuendo", KeyEvent.VK_I,
						KeyStroke.getKeyStroke(KeyEvent.VK_GREATER, 0)),
				new ToggleBinding(() -> isEffectiveHairPin(HairPin.DIMINUENDO),
						selected -> setInsertHairPin(selected ? HairPin.DIMINUENDO : null)));
		reg.overrideStub(hairpinDiminuendoAction);

		final NoteheadPaletteAction noteheadAction = new NoteheadPaletteAction(noteheadButton::showMenu);
		reg.overrideStub(noteheadAction);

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
		refreshStemDirectionButtons(currentEditor());
	}

	private boolean isEffectiveStemDirection(final StemDirection direction) {
		final ScoreEditor editor = currentEditor();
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
		refreshNoteAttributeButtons(currentEditor());
	}

	private boolean isEffectiveDots(final int dots) {
		final ScoreEditor editor = currentEditor();
		if (editor != null && editor.hasSelection()) {
			return editor.isDotsOnSelection(dots);
		}
		return insertDots == dots;
	}

	private void setInsertArticulation(final Articulation articulation, final boolean selected) {
		switch (articulation) {
		case STACCATO -> insertStaccato = selected;
		case STACCATISSIMO -> insertStaccatissimo = selected;
		case MARCATO -> insertMarcato = selected;
		case TENUTO -> insertTenuto = selected;
		case ACCENT -> insertAccent = selected;
		case GRACE -> insertGrace = selected;
		default -> throw new IllegalArgumentException("unsupported entry articulation: " + articulation);
		}
		refreshNoteAttributeButtons(currentEditor());
	}

	private boolean getInsertArticulation(final Articulation articulation) {
		return switch (articulation) {
		case STACCATO -> insertStaccato;
		case STACCATISSIMO -> insertStaccatissimo;
		case MARCATO -> insertMarcato;
		case TENUTO -> insertTenuto;
		case ACCENT -> insertAccent;
		case GRACE -> insertGrace;
		default -> false;
		};
	}

	private boolean isEffectiveArticulation(final Articulation articulation) {
		final ScoreEditor editor = currentEditor();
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
			staccatissimo.setSelected(editor.isArticulationOnSelection(Articulation.STACCATISSIMO));
			marcato.setSelected(editor.isArticulationOnSelection(Articulation.MARCATO));
			tenuto.setSelected(editor.isArticulationOnSelection(Articulation.TENUTO));
			accent.setSelected(editor.isArticulationOnSelection(Articulation.ACCENT));
			grace.setSelected(editor.isArticulationOnSelection(Articulation.GRACE));
		} else {
			dotted.setSelected(insertDots == 1);
			doubleDotted.setSelected(insertDots == 2);
			staccato.setSelected(insertStaccato);
			staccatissimo.setSelected(insertStaccatissimo);
			marcato.setSelected(insertMarcato);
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
		if (staccatissimoAction != null) {
			staccatissimoAction.syncState();
		}
		if (marcatoAction != null) {
			marcatoAction.syncState();
		}
		if (tenutoAction != null) {
			tenutoAction.syncState();
		}
		if (accentAction != null) {
			accentAction.syncState();
		}
		if (staccatissimoAction != null) {
			staccatissimoAction.syncState();
		}
		if (marcatoAction != null) {
			marcatoAction.syncState();
		}
		if (graceAction != null) {
			graceAction.syncState();
		}
	}

	private void setInsertHairPin(final HairPin hairPin) {
		insertHairPin = hairPin;
		refreshHairPinButtons(currentEditor());
	}

	private boolean isEffectiveHairPin(final HairPin hairPin) {
		final ScoreEditor editor = currentEditor();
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
		public NoteheadShape getNoteheadShape() {
			return insertNoteheadShape;
		}

		@Override
		public void setNoteheadShape(final NoteheadShape shape) {
			insertNoteheadShape = shape == null ? NoteheadShape.STANDARD : shape;
		}

		@Override
		public String getItemColor() {
			return insertItemColor;
		}

		@Override
		public void setItemColor(final String color) {
			insertItemColor = color;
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
		public void setStaccatissimo(final boolean selected) {
			setInsertArticulation(Articulation.STACCATISSIMO, selected);
		}

		@Override
		public boolean isStaccatissimo() {
			return insertStaccatissimo;
		}

		@Override
		public void setMarcato(final boolean selected) {
			setInsertArticulation(Articulation.MARCATO, selected);
		}

		@Override
		public boolean isMarcato() {
			return insertMarcato;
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
		ThemeColor.initializeColors(context.getOptions());

		final ToolBarActions toolBarActions = new ToolBarActionsImpl();
		context.setToolBarActions(toolBarActions);

		tools = new JToolBar();
		final ActionListener refreshEditorAction = e -> {
			final ScoreEditor editor = currentEditor();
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

		noteheadButton = new NoteheadButton(context);
		noteheadButton.setEnabled(false);
		noteheadButton.setSelectionHandler(shape -> {
			final ScoreEditor editor = currentEditor();
			if (editor != null && editor.hasSelection()) {
				editor.selectNoteheadShapeOnSelection(shape);
			} else {
				insertNoteheadShape = shape;
				context.getToolBarActions().setNoteheadShape(shape);
			}
			refreshNoteheadButton(editor);
		});
		tools.add(noteheadButton);

		itemColorCombo = new ItemColorButton();
		itemColorCombo.setEnabled(false);
		itemColorCombo.setSelectionHandler(color -> {
			final ScoreEditor editor = currentEditor();
			if (editor != null && editor.hasSelection()) {
				editor.changeColorOnSelection(color);
			} else {
				insertItemColor = color;
				context.getToolBarActions().setItemColor(color);
			}
			refreshItemColorCombo(editor);
		});
		tools.add(itemColorCombo);

		tools.add(new ToolSeparator());

		dotted = new ToggleIconButton(new NoteAttributeIcon(context.getMusicFont(), NoteAttributeIcon.Type.DOTTED));
		dotted.setToolTipText("Dotted (.)");
		dotted.setEnabled(false);
		dotted.addActionListener(e -> {
			final ScoreEditor editor = currentEditor();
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
			final ScoreEditor editor = currentEditor();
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
			final ScoreEditor editor = currentEditor();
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
			final ScoreEditor editor = currentEditor();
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
			final ScoreEditor editor = currentEditor();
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
			final ScoreEditor editor = currentEditor();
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
			final ScoreEditor editor = currentEditor();
			if (editor != null && editor.hasSelection()) {
				editor.toggleArticulationOnSelection(Articulation.ACCENT);
			} else {
				setInsertArticulation(Articulation.ACCENT, accent.isSelected());
			}
			refreshNoteAttributeButtons(editor);
		});
		accent.setFocusable(false);
		tools.add(accent);

		staccatissimo = new ToggleIconButton(
				new NoteAttributeIcon(context.getMusicFont(), NoteAttributeIcon.Type.STACCATISSIMO));
		staccatissimo.setToolTipText("Staccatissimo (')");
		staccatissimo.setEnabled(false);
		staccatissimo.addActionListener(e -> {
			final ScoreEditor editor = currentEditor();
			if (editor != null && editor.hasSelection()) {
				editor.toggleArticulationOnSelection(Articulation.STACCATISSIMO);
			} else {
				setInsertArticulation(Articulation.STACCATISSIMO, staccatissimo.isSelected());
			}
			refreshNoteAttributeButtons(editor);
		});
		staccatissimo.setFocusable(false);
		tools.add(staccatissimo);

		marcato = new ToggleIconButton(new NoteAttributeIcon(context.getMusicFont(), NoteAttributeIcon.Type.MARCATO));
		marcato.setToolTipText("Marcato (^)");
		marcato.setEnabled(false);
		marcato.addActionListener(e -> {
			final ScoreEditor editor = currentEditor();
			if (editor != null && editor.hasSelection()) {
				editor.toggleArticulationOnSelection(Articulation.MARCATO);
			} else {
				setInsertArticulation(Articulation.MARCATO, marcato.isSelected());
			}
			refreshNoteAttributeButtons(editor);
		});
		marcato.setFocusable(false);
		tools.add(marcato);

		grace = new ToggleIconButton(new NoteAttributeIcon(context.getMusicFont(), NoteAttributeIcon.Type.GRACE));
		grace.setToolTipText("Grace (=)");
		grace.setEnabled(false);
		grace.addActionListener(e -> {
			final ScoreEditor editor = currentEditor();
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
			final ScoreEditor editor = currentEditor();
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
			final ScoreEditor editor = currentEditor();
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
			final ScoreEditor editor = currentEditor();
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
			final ScoreEditor editor = currentEditor();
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

		fileController = new MainFrameFileController(this, context, noteDurationButtons, noteAccidentalButtons);
		tabs = fileController.getTabs();
		noteAccidentalButtons.setSelectionHandler(accidental -> {
			final ScoreEditor editor = currentEditor();
			if (editor != null) {
				editor.selectAccidental(accidental);
			}
		});
		noteAccidentalButtons.setCourtesyHandler(() -> {
			final ScoreEditor editor = currentEditor();
			if (editor != null) {
				editor.selectCourtesy();
			}
		});
		noteDurationButtons.setSelectionHandler(duration -> {
			final ScoreEditor editor = currentEditor();
			if (editor != null) {
				editor.selectDuration(duration);
			}
		});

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
		if (staccatissimoAction != null) {
			staccatissimoAction.syncState();
		}
		if (marcatoAction != null) {
			marcatoAction.syncState();
		}
		if (tenutoAction != null) {
			tenutoAction.syncState();
		}
		if (accentAction != null) {
			accentAction.syncState();
		}
		if (staccatissimoAction != null) {
			staccatissimoAction.syncState();
		}
		if (marcatoAction != null) {
			marcatoAction.syncState();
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
				staccatissimo.setEnabled(true);
				marcato.setEnabled(true);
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
				itemColorCombo.setEnabled(true);
				noteheadButton.setEnabled(true);
				fileController.setCurrentEditor(editor);
				context.getActionRegistry().setActiveEditor(editor);
				editor.syncNotationTypeface();
				refreshSlurTieButtons(editor);
				refreshNoteAttributeButtons(editor);
				refreshNoteEntryButtons(editor);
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
				staccatissimo.setSelected(false);
				staccatissimo.setEnabled(false);
				marcato.setSelected(false);
				marcato.setEnabled(false);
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
				insertStaccatissimo = false;
				insertMarcato = false;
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
				itemColorCombo.setEnabled(false);
				noteheadButton.setEnabled(false);
				fileController.setCurrentEditor(null);
				context.getActionRegistry().setActiveEditor(null);
				refreshNoteAttributeButtons(null);
				refreshNoteEntryButtons(null);
				refreshStemDirectionButtons(null);
				refreshHairPinButtons(null);
			}
		});

		final JPanel content = new JPanel(new BorderLayout());
		content.add(tools, BorderLayout.NORTH);
		content.add(tabs, BorderLayout.CENTER);

		setContentPane(content);

		final CountdownOverlay countdownOverlay = new CountdownOverlay();
		getRootPane().setGlassPane(countdownOverlay);
		countdownOverlay.setVisible(false);
		playPauseButton.setCountdownOverlay(countdownOverlay);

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

	private ScoreEditor currentEditor() {
		return fileController.getCurrentEditor();
	}

	void refreshEditorControls(final ScoreEditor editor) {
		refreshSlurTieButtons(editor);
		refreshNoteAttributeButtons(editor);
		refreshStemDirectionButtons(editor);
		refreshHairPinButtons(editor);
	}

	private void refreshNoteEntryButtons(final ScoreEditor editor) {
		refreshItemColorCombo(editor);
		refreshNoteheadButton(editor);
		if (editor != null) {
			editor.refreshNoteEntryButtonState();
		} else {
			noteDurationButtons.showSelection(noteDurationButtons.getSelectedDuration());
			noteAccidentalButtons.showSelection(noteAccidentalButtons.getSelectedAccidental());
			noteAccidentalButtons.showCourtesy(noteAccidentalButtons.isCourtesySelected());
		}
	}

	private void refreshNoteheadButton(final ScoreEditor editor) {
		if (noteheadButton == null) {
			return;
		}
		if (editor != null && editor.hasSelection()) {
			final NoteheadShape uniform = editor.selectedUniformNoteheadShapeOrNull();
			noteheadButton.selectShape(uniform == null ? NoteheadShape.STANDARD : uniform);
		} else {
			noteheadButton.selectShape(insertNoteheadShape);
		}
	}

	private void refreshItemColorCombo(final ScoreEditor editor) {
		if (itemColorCombo == null) {
			return;
		}
		if (editor != null && editor.hasSelection()) {
			final String uniform = editor.selectedUniformColorOrNull();
			if (editor.areSelectedColorsUniform()) {
				itemColorCombo.selectColor(uniform);
			} else {
				itemColorCombo.selectColor(null);
			}
		} else {
			itemColorCombo.selectColor(insertItemColor);
		}
	}

	private void setupKeyBindings() {
		final JRootPane root = getRootPane();
		context.getActionRegistry().installKeyBindings(
				root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW), root.getActionMap());
		KeyboardFocusManager focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
		focusManager.addKeyEventDispatcher(e -> dispatchPluginKey(e));
		focusManager.addKeyEventDispatcher(
				new CharacterShortcutDispatcher(context.getActionRegistry(), this));
	}

	private boolean dispatchPluginKey(final java.awt.event.KeyEvent e) {
		if (e.getID() != java.awt.event.KeyEvent.KEY_PRESSED) {
			return false;
		}
		if ((e.getModifiersEx() & (java.awt.event.InputEvent.CTRL_DOWN_MASK
				| java.awt.event.InputEvent.ALT_DOWN_MASK
				| java.awt.event.InputEvent.META_DOWN_MASK
				| java.awt.event.InputEvent.ALT_GRAPH_DOWN_MASK)) != 0) {
			return false;
		}
		final char ch = e.getKeyChar();
		if (ch == java.awt.event.KeyEvent.CHAR_UNDEFINED || !Character.isDefined(ch)) {
			return false;
		}
		final ScoreEditor editor = currentEditor();
		if (editor == null || !editor.isShowing()) {
			return false;
		}
		final java.awt.Window window = SwingUtilities.getWindowAncestor(editor);
		if (window == null || focusManagerFocusedWindow() != window) {
			return false;
		}
		final java.awt.Component focus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
		if (!(focus instanceof JComponent component) || !SwingUtilities.isDescendingFrom(component, editor)
				|| component instanceof javax.swing.text.JTextComponent
				|| SwingUtilities.getAncestorOfClass(javax.swing.text.JTextComponent.class, component) != null) {
			return false;
		}
		if (editor.handlePluginKeyChar(ch)) {
			e.consume();
			return true;
		}
		return false;
	}

	private static java.awt.Window focusManagerFocusedWindow() {
		return KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusedWindow();
	}

	private void closeApplication() {
		LOGGER.debug("Closing application");
		if (!fileController.discardAllEditors()) {
			return;
		}
		context.getMidiPortManager().shutdown();
		dispose();
		System.exit(0);
	}


}
