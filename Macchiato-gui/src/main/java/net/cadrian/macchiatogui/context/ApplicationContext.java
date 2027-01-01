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

import net.cadrian.macchiatogui.gui.action.ActionInitializer;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;
import net.cadrian.macchiatogui.gui.menu.DefaultToolBarActions;
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;
import net.cadrian.macchiatogui.midi.MidiDriver;
import net.cadrian.macchiatogui.midi.MidiDriverFactory;
import net.cadrian.macchiatogui.midi.MidiNotePreview;
import net.cadrian.macchiatogui.midi.MidiPortInfo;
import net.cadrian.macchiatogui.midi.MidiPortManager;
import net.cadrian.macchiatogui.nwc.instrument.InstrumentLibrary;
import net.cadrian.macchiatogui.script.LuaRuntime;
import net.cadrian.macchiatogui.script.plugin.PluginRuntime;
import net.cadrian.macchiatogui.script.plugin.PluginCatalog;
import net.cadrian.macchiatogui.script.plugin.PluginFolderLocator;
import net.cadrian.macchiatogui.script.tool.UserToolRuntime;

/**
 * Context class for Macchiato GUI. This class holds application-wide context
 * information.
 */
public class ApplicationContext {

	private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationContext.class);

	private final MusicFont musicFont = new MusicFont();
	private final MidiDriver midiDriver = MidiDriverFactory.createDriver();
	private final ActionRegistry actionRegistry = new ActionRegistry();

	private final AtomicReference<ToolBarActions> toolBarActions = new AtomicReference<>(new DefaultToolBarActions());

	private final ApplicationOptions options;
	private final MidiPortManager midiPortManager;
	private final MidiNotePreview midiNotePreview;
	private final PluginCatalog pluginCatalog;
	private final LuaRuntime luaRuntime;
	private final PluginRuntime pluginRuntime;
	private final UserToolRuntime userToolRuntime;
	private volatile InstrumentLibrary instrumentLibrary;

	private final AtomicReference<File> currentDirectory = new AtomicReference<>();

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
		final File songFilesFolder = options.getSongFilesFolder().toFile();
		currentDirectory.set(songFilesFolder.isDirectory()
				? songFilesFolder
				: new File(System.getProperty("user.home")));
		midiPortManager = new MidiPortManager(midiDriver, options);
		midiNotePreview = new MidiNotePreview(this);
		midiPortManager.applyPolicy();
		instrumentLibrary = InstrumentLibrary.load(options.getInstrumentTreeFile());
		pluginCatalog = new PluginCatalog(options, PluginFolderLocator.system());
		luaRuntime = new LuaRuntime(() -> options.getPluginTimeoutMs());
		pluginRuntime = new PluginRuntime(luaRuntime, pluginCatalog);
		userToolRuntime = new UserToolRuntime(luaRuntime, pluginCatalog);

		ActionInitializer.initialize(actionRegistry, this);
	}

	public ActionRegistry getActionRegistry() {
		return actionRegistry;
	}

	public void refresh() {
		toolBarActions.get().refresh();
	}

	public MidiDriver getMidiDriver() {
		return midiDriver;
	}

	public MidiPortManager getMidiPortManager() {
		return midiPortManager;
	}

	public MidiNotePreview getMidiNotePreview() {
		return midiNotePreview;
	}

	public ToolBarActions getToolBarActions() {
		return toolBarActions.get();
	}

	public void setToolBarActions(final ToolBarActions toolBarActions) {
		this.toolBarActions.set(toolBarActions != null ? toolBarActions : new DefaultToolBarActions());
	}

	public MusicFont getMusicFont() {
		return musicFont;
	}

	public void installKeyboardActions(final InputMap inputMap, final ActionMap actionMap) {
		actionRegistry.installKeyBindings(inputMap, actionMap);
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

	public PluginCatalog getPluginCatalog() {
		return pluginCatalog;
	}

	public LuaRuntime getLuaRuntime() {
		return luaRuntime;
	}

	public PluginRuntime getPluginRuntime() {
		return pluginRuntime;
	}

	public UserToolRuntime getUserToolRuntime() {
		return userToolRuntime;
	}

	public InstrumentLibrary getInstrumentLibrary() {
		return instrumentLibrary;
	}

	public void reloadInstrumentLibrary() {
		instrumentLibrary = InstrumentLibrary.load(options.getInstrumentTreeFile());
	}

}
