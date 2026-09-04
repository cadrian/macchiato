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

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;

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

	public void onKeyPressed(final int keyCode, final int modifiersEx) {
		switch (keyCode) {
		case KeyEvent.VK_PAGE_UP:
			if ((modifiersEx & InputEvent.SHIFT_DOWN_MASK) == 0) {
				keyActions.get().previousStaff();
			}
			break;
		case KeyEvent.VK_PAGE_DOWN:
			if ((modifiersEx & InputEvent.SHIFT_DOWN_MASK) == 0) {
				keyActions.get().nextStaff();
			}
			break;
		case KeyEvent.VK_UP, KeyEvent.VK_KP_UP:
			if ((modifiersEx & InputEvent.SHIFT_DOWN_MASK) == 0) {
				keyActions.get().cursorUp();
			}
			break;
		case KeyEvent.VK_DOWN, KeyEvent.VK_KP_DOWN:
			if ((modifiersEx & InputEvent.SHIFT_DOWN_MASK) == 0) {
				keyActions.get().cursorDown();
			}
			break;
		default:
			System.out.println("Unhandled key pressed: " + keyCode);
		}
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
