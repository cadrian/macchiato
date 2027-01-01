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

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;

public class ApplicationOptions {

	public static ApplicationOptions load() throws IOException {
		if (Boolean.getBoolean("macchiato.test")) {
			// Keep automated tests isolated from the developer's real user config.
			return new ApplicationOptions(new Properties());
		}
		return new ApplicationOptions();
	}

	private static final ApplicationDirectories DIRECTORIES = ApplicationDirectories.system();
	private static final Path configDirectory = DIRECTORIES.getConfigDirectory();

	public static final String USED_MIDI_DEVICES = "UsedMidiDevices";
	public static final String FILE_HISTORY = "FileHistory";
	public static final String PLAY_START_COUNTDOWN = "PlayStartCountdown";
	public static final String PLAY_SHOW_COUNTDOWN = "PlayShowCountdown";
	public static final String PLAY_NOTES_ON_ENTRY = "PlayNotesOnEntry";
	public static final String PLAY_FROM = "PlayFrom";
	public static final String MIDI_PORT_USAGE = "MidiPortUsage";
	public static final String SONG_FILES_FOLDER = "SongFilesFolder";
	public static final String MIDI_FILES_FOLDER = "MidiFilesFolder";
	public static final String TEMPLATES_FOLDER = "TemplatesFolder";
	public static final String BACKUP_FILES_FOLDER = "BackupFilesFolder";
	public static final String CONFIG_FILES_FOLDER = "ConfigFilesFolder";
	public static final String AUTO_SAVE_RECOVERY_FOLDER = "AutoSaveRecoveryFolder";
	public static final String INSTRUMENT_TREE_FOLDER = "InstrumentTreeFolder";
	public static final String INSTRUMENT_TREE_FILE = "InstrumentTreeFile";
	public static final String CUSTOM_EXPRESSION_ANCHOR = "CustomExpressionAnchor";
	public static final String EXPRESSION_ANCHOR_SIZE = "ExpressionAnchorSize";
	public static final String OBJECT_ANCHOR_SIZE = "ObjectAnchorSize";
	public static final String SHOW_CROSSHAIR = "ShowCrosshair";
	public static final String PRINT_PAPER_NAME = "PrintPaperName";
	public static final String PRINT_PAPER_WIDTH_POINTS = "PrintPaperWidthPoints";
	public static final String PRINT_PAPER_HEIGHT_POINTS = "PrintPaperHeightPoints";
	public static final String PRINT_PAPER_ORIENTATION = "PrintPaperOrientation";
	public static final String PRINT_PAPER_DPI = "PrintPaperDpi";
	public static final String PLUGIN_TIMEOUT_MS = "PluginTimeoutMs";
	public static final String PLUGIN_FOLDERS = "PluginFolders";
	private static final String PLUGIN_FLAG_PREFIX = "PluginFlag.";

	public static final int DEFAULT_PLAY_START_COUNTDOWN = 1;
	public static final boolean DEFAULT_PLAY_SHOW_COUNTDOWN = true;
	public static final boolean DEFAULT_PLAY_NOTES_ON_ENTRY = true;
	public static final PlayFrom DEFAULT_PLAY_FROM = PlayFrom.INSERTION_POINT;
	public static final MidiPortUsage DEFAULT_MIDI_PORT_USAGE = MidiPortUsage.ALWAYS;
	public static final boolean DEFAULT_CUSTOM_EXPRESSION_ANCHOR = false;
	public static final double DEFAULT_EXPRESSION_ANCHOR_SIZE = 1.0;
	public static final double DEFAULT_OBJECT_ANCHOR_SIZE = 1.0;
	public static final boolean DEFAULT_SHOW_CROSSHAIR = false;
	public static final int DEFAULT_PLUGIN_TIMEOUT_MS = 1000;

	private final Properties properties = new Properties();
	/** Null for in-memory/test options, which must never touch the user config file. */
	private final Path savePath;

	private ApplicationOptions() throws IOException {
		savePath = configDirectory.resolve("application.properties");
		reload();
	}

	public ApplicationOptions(final Properties source) {
		this(source, null);
	}

	public ApplicationOptions(final Properties source, final Path savePath) {
		properties.putAll(source);
		this.savePath = savePath;
	}

	public void reload() throws IOException, FileNotFoundException {
		properties.clear();
		try (InputStream is = ApplicationOptions.class.getResourceAsStream("/application.properties")) {
			properties.load(is);
		}
		final Path configFile = configDirectory.resolve("application.properties");
		if (Files.isRegularFile(configFile)) {
			try (InputStream is = new FileInputStream(configFile.toFile())) {
				properties.load(is);
			}
		}
	}

	public String get(final String key) {
		return properties.getProperty(key);
	}

	public void set(final String key, final String value) {
		if (value == null) {
			properties.remove(key);
		} else {
			properties.setProperty(key, value);
		}
	}

	public String[] getCollection(final String key) {
		final String countStr = properties.getProperty(key + ".count");
		if (countStr == null) {
			return null;
		}
		final int count = Integer.parseInt(countStr);
		final String[] result = new String[count];
		for (int i = 0; i < count; i++) {
			result[i] = properties.getProperty(key + "." + i);
		}
		return result;
	}

	public void setCollection(final String key, final String... values) {
		setCollection(key, values == null ? null : Arrays.asList(values));
	}

	public void setCollection(final String key, final List<String> values) {
		final String countStr = properties.getProperty(key + ".count");
		if (countStr != null) {
			final int count = Integer.parseInt(countStr);
			for (int i = 0; i < count; i++) {
				properties.remove(key + "." + i);
			}
		}
		if (values == null) {
			properties.remove(key + ".count");
		} else {
			final int count = values.size();
			properties.setProperty(key + ".count", Integer.toString(count));
			for (int i = 0; i < count; i++) {
				properties.setProperty(key + "." + i, values.get(i));
			}
		}
	}


	public int getPlayStartCountdown() {
		final String value = get(PLAY_START_COUNTDOWN);
		if (value == null) {
			return DEFAULT_PLAY_START_COUNTDOWN;
		}
		try {
			return Math.max(0, Integer.parseInt(value));
		} catch (final NumberFormatException e) {
			return DEFAULT_PLAY_START_COUNTDOWN;
		}
	}

	public void setPlayStartCountdown(final int ticks) {
		set(PLAY_START_COUNTDOWN, Integer.toString(Math.max(0, ticks)));
	}

	public boolean isPlayShowCountdown() {
		final String value = get(PLAY_SHOW_COUNTDOWN);
		return value == null ? DEFAULT_PLAY_SHOW_COUNTDOWN : Boolean.parseBoolean(value);
	}

	public void setPlayShowCountdown(final boolean showCountdown) {
		set(PLAY_SHOW_COUNTDOWN, Boolean.toString(showCountdown));
	}

	public boolean isPlayNotesOnEntry() {
		final String value = get(PLAY_NOTES_ON_ENTRY);
		return value == null ? DEFAULT_PLAY_NOTES_ON_ENTRY : Boolean.parseBoolean(value);
	}

	public void setPlayNotesOnEntry(final boolean playNotesOnEntry) {
		set(PLAY_NOTES_ON_ENTRY, Boolean.toString(playNotesOnEntry));
	}

	public boolean isShowCrosshair() {
		final String value = get(SHOW_CROSSHAIR);
		return value == null ? DEFAULT_SHOW_CROSSHAIR : Boolean.parseBoolean(value);
	}

	public void setShowCrosshair(final boolean show) {
		set(SHOW_CROSSHAIR, Boolean.toString(show));
	}

	public PaperFormat getPrintPaperFormat() {
		final PaperFormat fallback = PaperFormat.defaultFormat();
		final String name = get(PRINT_PAPER_NAME);
		final String width = get(PRINT_PAPER_WIDTH_POINTS);
		final String height = get(PRINT_PAPER_HEIGHT_POINTS);
		final String orientation = get(PRINT_PAPER_ORIENTATION);
		final String dpi = get(PRINT_PAPER_DPI);
		if (width == null || height == null) {
			return fallback;
		}
		try {
			final double widthPoints = Double.parseDouble(width);
			final double heightPoints = Double.parseDouble(height);
			if (!Double.isFinite(widthPoints) || widthPoints <= 0 || !Double.isFinite(heightPoints)
					|| heightPoints <= 0) {
				return fallback;
			}
			final PageOrientation pageOrientation = orientation == null ? PageOrientation.PORTRAIT
					: PageOrientation.valueOf(orientation);
			final int printDpi = dpi == null ? PaperFormat.DEFAULT_DPI : Integer.parseInt(dpi);
			return new PaperFormat(name, widthPoints, heightPoints, pageOrientation, printDpi);
		} catch (final IllegalArgumentException e) {
			return fallback;
		}
	}

	public void setPrintPaperFormat(final PaperFormat paperFormat) {
		final PaperFormat value = paperFormat == null ? PaperFormat.defaultFormat() : paperFormat;
		set(PRINT_PAPER_NAME, value.getName());
		set(PRINT_PAPER_WIDTH_POINTS, Double.toString(value.getPortraitWidthPoints()));
		set(PRINT_PAPER_HEIGHT_POINTS, Double.toString(value.getPortraitHeightPoints()));
		set(PRINT_PAPER_ORIENTATION, value.getOrientation().name());
		set(PRINT_PAPER_DPI, Integer.toString(value.getPrintDpi()));
	}

	public boolean isCustomExpressionAnchor() {
		final String value = get(CUSTOM_EXPRESSION_ANCHOR);
		return value == null ? DEFAULT_CUSTOM_EXPRESSION_ANCHOR : Boolean.parseBoolean(value);
	}

	public void setCustomExpressionAnchor(final boolean custom) {
		set(CUSTOM_EXPRESSION_ANCHOR, Boolean.toString(custom));
	}

	public double getExpressionAnchorSize() {
		return getAnchorSize(EXPRESSION_ANCHOR_SIZE, DEFAULT_EXPRESSION_ANCHOR_SIZE);
	}

	public void setExpressionAnchorSize(final double size) {
		set(EXPRESSION_ANCHOR_SIZE, Double.toString(clampAnchorSize(size)));
	}

	public double getObjectAnchorSize() {
		return getAnchorSize(OBJECT_ANCHOR_SIZE, DEFAULT_OBJECT_ANCHOR_SIZE);
	}

	public void setObjectAnchorSize(final double size) {
		set(OBJECT_ANCHOR_SIZE, Double.toString(clampAnchorSize(size)));
	}

	private double getAnchorSize(final String key, final double defaultValue) {
		final String value = get(key);
		if (value == null) {
			return defaultValue;
		}
		try {
			return clampAnchorSize(Double.parseDouble(value));
		} catch (final NumberFormatException e) {
			return defaultValue;
		}
	}

	private static double clampAnchorSize(final double size) {
		if (Double.isNaN(size)) {
			return 1.0;
		}
		return Math.max(0.25, Math.min(4.0, size));
	}

	public PlayFrom getPlayFrom() {
		final String value = get(PLAY_FROM);
		if (value == null) {
			return DEFAULT_PLAY_FROM;
		}
		try {
			return PlayFrom.valueOf(value);
		} catch (final IllegalArgumentException e) {
			return DEFAULT_PLAY_FROM;
		}
	}

	public void setPlayFrom(final PlayFrom playFrom) {
		set(PLAY_FROM, (playFrom == null ? DEFAULT_PLAY_FROM : playFrom).name());
	}

	public MidiPortUsage getMidiPortUsage() {
		final String value = get(MIDI_PORT_USAGE);
		if (value == null) {
			return DEFAULT_MIDI_PORT_USAGE;
		}
		try {
			return MidiPortUsage.valueOf(value);
		} catch (final IllegalArgumentException e) {
			return DEFAULT_MIDI_PORT_USAGE;
		}
	}

	public void setMidiPortUsage(final MidiPortUsage portUsage) {
		set(MIDI_PORT_USAGE, (portUsage == null ? DEFAULT_MIDI_PORT_USAGE : portUsage).name());
	}

	public static Path getDefaultSongFilesFolder() {
		return DIRECTORIES.getDataDirectory().resolve("songs");
	}

	public static Path getDefaultMidiFilesFolder() {
		return DIRECTORIES.getDataDirectory().resolve("midi");
	}

	public static Path getDefaultTemplatesFolder() {
		return DIRECTORIES.getDataDirectory().resolve("templates");
	}

	public static Path getDefaultBackupFilesFolder() {
		return DIRECTORIES.getDataDirectory().resolve("backups");
	}

	public static Path getDefaultConfigFilesFolder() {
		return configDirectory;
	}

	public static Path getDefaultAutoSaveRecoveryFolder() {
		return DIRECTORIES.getStateDirectory().resolve("recovery");
	}

	public static Path getDefaultInstrumentTreeFolder() {
		return configDirectory.resolve("instruments");
	}

	public static Path getDefaultPluginFolder() {
		return DIRECTORIES.getDataDirectory().resolve("plugins");
	}

	public Path getSongFilesFolder() {
		return getFolder(SONG_FILES_FOLDER, getDefaultSongFilesFolder());
	}

	public void setSongFilesFolder(final String folder) {
		setFolder(SONG_FILES_FOLDER, folder);
	}

	public Path getMidiFilesFolder() {
		return getFolder(MIDI_FILES_FOLDER, getDefaultMidiFilesFolder());
	}

	public void setMidiFilesFolder(final String folder) {
		setFolder(MIDI_FILES_FOLDER, folder);
	}

	public Path getTemplatesFolder() {
		return getFolder(TEMPLATES_FOLDER, getDefaultTemplatesFolder());
	}

	public void setTemplatesFolder(final String folder) {
		setFolder(TEMPLATES_FOLDER, folder);
	}

	public Path getBackupFilesFolder() {
		return getFolder(BACKUP_FILES_FOLDER, getDefaultBackupFilesFolder());
	}

	public void setBackupFilesFolder(final String folder) {
		setFolder(BACKUP_FILES_FOLDER, folder);
	}

	public Path getConfigFilesFolder() {
		return getFolder(CONFIG_FILES_FOLDER, getDefaultConfigFilesFolder());
	}

	public void setConfigFilesFolder(final String folder) {
		setFolder(CONFIG_FILES_FOLDER, folder);
	}

	public Path getAutoSaveRecoveryFolder() {
		return getFolder(AUTO_SAVE_RECOVERY_FOLDER, getDefaultAutoSaveRecoveryFolder());
	}

	public void setAutoSaveRecoveryFolder(final String folder) {
		setFolder(AUTO_SAVE_RECOVERY_FOLDER, folder);
	}

	public Path getInstrumentTreeFolder() {
		return getFolder(INSTRUMENT_TREE_FOLDER, getDefaultInstrumentTreeFolder());
	}

	public void setInstrumentTreeFolder(final String folder) {
		setFolder(INSTRUMENT_TREE_FOLDER, folder);
	}

	private Path getFolder(final String key, final Path defaultValue) {
		final String value = get(key);
		if (value == null || value.isBlank()) {
			return defaultValue;
		}
		try {
			return Paths.get(value);
		} catch (final InvalidPathException e) {
			return defaultValue;
		}
	}

	private void setFolder(final String key, final String folder) {
		set(key, folder == null || folder.isBlank() ? null : folder);
	}

	public int getPluginTimeoutMs() {
		final String value = get(PLUGIN_TIMEOUT_MS);
		if (value == null) {
			return DEFAULT_PLUGIN_TIMEOUT_MS;
		}
		try {
			final int parsed = Integer.parseInt(value);
			return parsed > 0 ? parsed : DEFAULT_PLUGIN_TIMEOUT_MS;
		} catch (final NumberFormatException e) {
			return DEFAULT_PLUGIN_TIMEOUT_MS;
		}
	}

	public void setPluginTimeoutMs(final int timeoutMs) {
		set(PLUGIN_TIMEOUT_MS, Integer.toString(Math.max(1, timeoutMs)));
	}

	public List<Path> getPluginFolders() {
		final List<Path> result = new ArrayList<>();
		final String[] entries = getCollection(PLUGIN_FOLDERS);
		if (entries != null) {
			for (final String entry : entries) {
				if (entry == null || entry.isBlank()) {
					continue;
				}
				try {
					result.add(Paths.get(entry));
				} catch (final InvalidPathException e) {
					// ignore invalid persisted path
				}
			}
		}
		return result;
	}

	public void setPluginFolders(final List<Path> folders) {
		final List<String> values = new ArrayList<>();
		if (folders != null) {
			for (final Path folder : folders) {
				if (folder != null && !folder.toString().isBlank()) {
					values.add(folder.toString());
				}
			}
		}
		setCollection(PLUGIN_FOLDERS, values);
	}

	private static String pluginFlagKey(final String objectType, final String flag) {
		return PLUGIN_FLAG_PREFIX + objectType + '.' + flag;
	}

	public Boolean getPluginEnabled(final String objectType) {
		return getBooleanValue(pluginFlagKey(objectType, "Enabled"));
	}

	public void setPluginEnabled(final String objectType, final boolean enabled) {
		set(pluginFlagKey(objectType, "Enabled"), Boolean.toString(enabled));
	}

	public Boolean getPluginNwc275Compatible(final String objectType) {
		return getBooleanValue(pluginFlagKey(objectType, "Nwc275Compatible"));
	}

	public void setPluginNwc275Compatible(final String objectType, final boolean compatible) {
		set(pluginFlagKey(objectType, "Nwc275Compatible"), Boolean.toString(compatible));
	}

	private Boolean getBooleanValue(final String key) {
		final String value = get(key);
		if (value == null) {
			return null;
		}
		if ("true".equalsIgnoreCase(value)) {
			return Boolean.TRUE;
		}
		if ("false".equalsIgnoreCase(value)) {
			return Boolean.FALSE;
		}
		return null;
	}

	public Path getInstrumentTreeFile() {
		final String value = get(INSTRUMENT_TREE_FILE);
		return value == null || value.isBlank() ? null : Paths.get(value);
	}

	public void setInstrumentTreeFile(final String file) {
		set(INSTRUMENT_TREE_FILE, file == null || file.isBlank() ? null : file);
	}

	public void save() throws IOException {
		if (savePath == null) {
			return;
		}
		final Path parent = savePath.getParent();
		if (parent != null && !Files.exists(parent)) {
			Files.createDirectories(parent);
		}
		try (OutputStream os = new FileOutputStream(savePath.toFile())) {
			properties.store(os, "Macchiato Application Options");
		}
	}

}
