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
package net.cadrian.macchiatogui.context;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.KeyStroke;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.menu.EditActions;
import net.cadrian.macchiatogui.gui.menu.FileActions;
import net.cadrian.macchiatogui.gui.menu.HelpActions;
import net.cadrian.macchiatogui.gui.menu.InsertActions;
import net.cadrian.macchiatogui.gui.menu.NotesActions;
import net.cadrian.macchiatogui.gui.menu.StaffActions;
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;
import net.cadrian.macchiatogui.gui.menu.ToolsActions;
import net.cadrian.macchiatogui.gui.menu.ViewActions;
import net.cadrian.macchiatogui.midi.MidiDriver;
import net.cadrian.macchiatogui.midi.MidiDriverFactory;
import net.cadrian.macchiatogui.midi.MidiPortInfo;

/**
 * Context class for Macchiato GUI. This class holds application-wide context
 * information.
 */
public class ApplicationContext {

	private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationContext.class);

	private final MusicFont musicFont = new MusicFont();
	private final MidiDriver midiDriver = MidiDriverFactory.createDriver();

	private final AtomicReference<ToolBarActions> toolBarActions = new AtomicReference<>(NoopGuiActions.INSTANCE);
	private final AtomicReference<FileActions> fileActions = new AtomicReference<>(NoopGuiActions.INSTANCE);
	private final AtomicReference<EditActions> editActions = new AtomicReference<>(NoopGuiActions.INSTANCE);
	private final AtomicReference<ViewActions> viewActions = new AtomicReference<>(NoopGuiActions.INSTANCE);
	private final AtomicReference<StaffActions> staffActions = new AtomicReference<>(NoopGuiActions.INSTANCE);
	private final AtomicReference<InsertActions> insertActions = new AtomicReference<>(NoopGuiActions.INSTANCE);
	private final AtomicReference<NotesActions> notesActions = new AtomicReference<>(NoopGuiActions.INSTANCE);
	private final AtomicReference<ToolsActions> toolsActions = new AtomicReference<>(NoopGuiActions.INSTANCE);
	private final AtomicReference<HelpActions> helpActions = new AtomicReference<>(NoopGuiActions.INSTANCE);
	private final AtomicReference<KeyActions> keyActions = new AtomicReference<>(NoopGuiActions.INSTANCE);

	private final ApplicationOptions options;

	private final AtomicReference<File> currentDirectory = new AtomicReference<>(
			new File(System.getProperty("user.home")));

	public ApplicationContext() {
		for (final MidiPortInfo info : midiDriver.listOutputPorts()) {
			LOGGER.info("Nom         : {}", info.rawInfo().getName());
			LOGGER.info("Vendeur     : {}", info.rawInfo().getVendor());
			LOGGER.info("Description : {}", info.rawInfo().getDescription());
			try {
				final MidiDevice device = MidiSystem.getMidiDevice(info.rawInfo());
				LOGGER.info("Entrées max : {}", device.getMaxTransmitters()); // -1 = illimité
				LOGGER.info("Sorties max : {}", device.getMaxReceivers()); // -1 = illimité
			} catch (final MidiUnavailableException e) {
				LOGGER.error("Faild to load midi device", e);
			}
			LOGGER.info("----------------------------------------");
		}

		try {
			options = ApplicationOptions.load();
		} catch (final IOException e) {
			throw new RuntimeException("Failed to load application options", e);
		}
	}

	public void refresh() {
		toolBarActions.get().refresh();
		fileActions.get().refresh();
		editActions.get().refresh();
		viewActions.get().refresh();
		staffActions.get().refresh();
		insertActions.get().refresh();
		notesActions.get().refresh();
		toolsActions.get().refresh();
		helpActions.get().refresh();
		keyActions.get().refresh();
	}

	public MidiDriver getMidiDriver() {
		return midiDriver;
	}

	public ToolBarActions getToolBarActions() {
		return toolBarActions.get();
	}

	public void setToolBarActions(final ToolBarActions toolBarActions) {
		this.toolBarActions.set(toolBarActions != null ? toolBarActions : NoopGuiActions.INSTANCE);
	}

	public FileActions getFileActions() {
		return fileActions.get();
	}

	public void setFileActions(final FileActions fileActions) {
		this.fileActions.set(fileActions != null ? fileActions : NoopGuiActions.INSTANCE);
	}

	public EditActions getEditActions() {
		return editActions.get();
	}

	public void setEditActions(final EditActions editActions) {
		this.editActions.set(editActions != null ? editActions : NoopGuiActions.INSTANCE);
	}

	public ViewActions getViewActions() {
		return viewActions.get();
	}

	public void setViewActions(final ViewActions viewActions) {
		this.viewActions.set(viewActions != null ? viewActions : NoopGuiActions.INSTANCE);
	}

	public StaffActions getStaffActions() {
		return staffActions.get();
	}

	public void setStaffActions(final StaffActions staffActions) {
		this.staffActions.set(staffActions != null ? staffActions : NoopGuiActions.INSTANCE);
	}

	public InsertActions getInsertActions() {
		return insertActions.get();
	}

	public void setInsertActions(final InsertActions insertActions) {
		this.insertActions.set(insertActions != null ? insertActions : NoopGuiActions.INSTANCE);
	}

	public NotesActions getNotesActions() {
		return notesActions.get();
	}

	public void setNotesActions(final NotesActions notesActions) {
		this.notesActions.set(notesActions != null ? notesActions : NoopGuiActions.INSTANCE);
	}

	public ToolsActions getToolsActions() {
		return toolsActions.get();
	}

	public void setToolsActions(final ToolsActions toolsActions) {
		this.toolsActions.set(toolsActions != null ? toolsActions : NoopGuiActions.INSTANCE);
	}

	public HelpActions getHelpActions() {
		return helpActions.get();
	}

	public void setHelpActions(final HelpActions helpActions) {
		this.helpActions.set(helpActions != null ? helpActions : NoopGuiActions.INSTANCE);
	}

	public KeyActions getKeyActions() {
		return keyActions.get();
	}

	public void setKeyActions(final KeyActions keyActions) {
		this.keyActions.set(keyActions != null ? keyActions : NoopGuiActions.INSTANCE);
	}

	public MusicFont getMusicFont() {
		return musicFont;
	}

	public void installKeyboardActions(final InputMap inputMap, final ActionMap actionMap) {
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_UP, 0), "previousStaff");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_DOWN, 0), "nextStaff");

		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "cursorLeft");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "cursorRight");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "cursorUp");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "cursorDown");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_KP_LEFT, 0), "cursorLeft");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_KP_RIGHT, 0), "cursorRight");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_KP_UP, 0), "cursorUp");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_KP_DOWN, 0), "cursorDown");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.CTRL_DOWN_MASK), "cursorLeftBar");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, InputEvent.CTRL_DOWN_MASK), "cursorRightBar");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_HOME, 0), "cursorHome");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_END, 0), "cursorEnd");

		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_1, 0), "noteDurationWhole");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_2, 0), "noteDurationHalf");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_3, 0), "noteDurationQuarter");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_4, 0), "noteDurationEight");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_5, 0), "noteDurationSixteenth");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_6, 0), "noteDurationThirtysecond");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_7, 0), "noteAccidentalNatural");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_8, 0), "noteAccidentalFlat");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_9, 0), "noteAccidentalSharp");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD1, 0), "noteDurationWhole");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD2, 0), "noteDurationHalf");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD3, 0), "noteDurationQuarter");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD4, 0), "noteDurationEight");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD5, 0), "noteDurationSixteenth");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD6, 0), "noteDurationThirtysecond");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD7, 0), "noteAccidentalNatural");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD8, 0), "noteAccidentalFlat");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD9, 0), "noteAccidentalSharp");

		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "enterNote");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK), "enterChord");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "removeLeftElement");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, InputEvent.CTRL_DOWN_MASK), "removeChordNote");

		actionMap.put("previousStaff", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().previousStaff();
			}
		});

		actionMap.put("nextStaff", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().nextStaff();
			}
		});

		actionMap.put("cursorLeft", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().cursorLeft();
			}
		});

		actionMap.put("cursorRight", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().cursorRight();
			}
		});

		actionMap.put("cursorUp", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().cursorUp();
			}
		});

		actionMap.put("cursorDown", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().cursorDown();
			}
		});

		actionMap.put("cursorLeftBar", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().cursorLeftBar();
			}
		});

		actionMap.put("cursorRightBar", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().cursorRightBar();
			}
		});

		actionMap.put("cursorHome", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().cursorHome();
			}
		});

		actionMap.put("cursorEnd", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().cursorEnd();
			}
		});

		actionMap.put("noteDurationWhole", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().noteDurationWhole();
			}
		});

		actionMap.put("noteDurationHalf", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().noteDurationHalf();
			}
		});

		actionMap.put("noteDurationQuarter", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().noteDurationQuarter();
			}
		});

		actionMap.put("noteDurationEigth", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().noteDurationEigth();
			}
		});

		actionMap.put("noteDurationSixteenth", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().noteDurationSixteenth();
			}
		});

		actionMap.put("noteDurationThirtysecond", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().noteDurationThirtysecond();
			}
		});

		actionMap.put("noteAccidentalNatural", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().noteAccidentalNatural();
			}
		});

		actionMap.put("noteAccidentalFlat", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().noteAccidentalFlat();
			}
		});

		actionMap.put("noteAccidentalSharp", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().noteAccidentalSharp();
			}
		});

		actionMap.put("enterNote", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().enterNote();
			}
		});

		actionMap.put("enterChord", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().enterChord();
			}
		});

		actionMap.put("removeChordNote", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().removeChordNote();
			}
		});

		actionMap.put("removeLeftElement", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				keyActions.get().removeLeftElement();
			}
		});
	}

	public File getCurrentDirectory() {
		return currentDirectory.get();
	}

	public void setCurrentDirectory(final File currentDirectory) {
		assert currentDirectory.isDirectory();
		this.currentDirectory.set(currentDirectory);
	}

	public ApplicationOptions getOptions() {
		return options;
	}

}
