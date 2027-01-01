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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;

public class TestApplicationOptions {

	@Test
	public void playOptionsUseNwcDefaultsWhenMissing() {
		final ApplicationOptions options = new ApplicationOptions(new Properties());
		assertEquals(1, options.getPlayStartCountdown());
		assertTrue(options.isPlayShowCountdown());
		assertTrue(options.isPlayNotesOnEntry());
		assertEquals(PlayFrom.INSERTION_POINT, options.getPlayFrom());
		assertEquals(MidiPortUsage.ALWAYS, options.getMidiPortUsage());
	}

	@Test
	public void playOptionsRoundTrip() {
		final ApplicationOptions options = new ApplicationOptions(new Properties());
		options.setPlayStartCountdown(999);
		options.setPlayShowCountdown(false);
		options.setPlayNotesOnEntry(false);
		options.setPlayFrom(PlayFrom.TWO_MEASURES_BACK);
		options.setMidiPortUsage(MidiPortUsage.WHILE_PLAYING);
		assertEquals(999, options.getPlayStartCountdown());
		assertFalse(options.isPlayShowCountdown());
		assertFalse(options.isPlayNotesOnEntry());
		assertEquals(PlayFrom.TWO_MEASURES_BACK, options.getPlayFrom());
		assertEquals(MidiPortUsage.WHILE_PLAYING, options.getMidiPortUsage());
	}

	@Test
	public void invalidOrOutOfRangePlayOptionsUseDefaultsAndClamp() {
		final Properties properties = new Properties();
		properties.setProperty(ApplicationOptions.PLAY_START_COUNTDOWN, "999");
		properties.setProperty(ApplicationOptions.PLAY_SHOW_COUNTDOWN, "nonsense");
		properties.setProperty(ApplicationOptions.PLAY_NOTES_ON_ENTRY, "nonsense");
		properties.setProperty(ApplicationOptions.PLAY_FROM, "UNKNOWN");
		properties.setProperty(ApplicationOptions.MIDI_PORT_USAGE, "UNKNOWN");
		final ApplicationOptions options = new ApplicationOptions(properties);
		assertEquals(999, options.getPlayStartCountdown());
		assertFalse(options.isPlayShowCountdown());
		assertFalse(options.isPlayNotesOnEntry());
		assertEquals(ApplicationOptions.DEFAULT_PLAY_FROM, options.getPlayFrom());
		assertEquals(ApplicationOptions.DEFAULT_MIDI_PORT_USAGE, options.getMidiPortUsage());

		options.setPlayStartCountdown(-5);
		assertEquals(0, options.getPlayStartCountdown());
	}

	@Test
	public void anchorOptionsUseDefaultsAndRoundTrip() {
		final ApplicationOptions options = new ApplicationOptions(new Properties());
		assertFalse(options.isCustomExpressionAnchor());
		assertEquals(1.0, options.getExpressionAnchorSize(), 0.001);
		assertEquals(1.0, options.getObjectAnchorSize(), 0.001);
		options.setCustomExpressionAnchor(true);
		options.setExpressionAnchorSize(1.5);
		options.setObjectAnchorSize(2.0);
		assertTrue(options.isCustomExpressionAnchor());
		assertEquals(1.5, options.getExpressionAnchorSize(), 0.001);
		assertEquals(2.0, options.getObjectAnchorSize(), 0.001);
		options.setExpressionAnchorSize(-1.0);
		assertEquals(0.25, options.getExpressionAnchorSize(), 0.001);
		assertFalse(options.isShowCrosshair());
		options.setShowCrosshair(true);
		assertTrue(options.isShowCrosshair());
	}

	@Test
	public void printPaperFormatDefaultsAndRoundTrips() {
		final ApplicationOptions options = new ApplicationOptions(new Properties());
		assertEquals(PaperFormat.defaultFormat(), options.getPrintPaperFormat());
		final PaperFormat custom = PaperFormat.letter(PageOrientation.LANDSCAPE, 150);
		options.setPrintPaperFormat(custom);
		assertEquals(custom, options.getPrintPaperFormat());
		final Properties saved = new Properties();
		saved.setProperty(ApplicationOptions.PRINT_PAPER_NAME, custom.getName());
		saved.setProperty(ApplicationOptions.PRINT_PAPER_WIDTH_POINTS,
				Double.toString(custom.getPortraitWidthPoints()));
		saved.setProperty(ApplicationOptions.PRINT_PAPER_HEIGHT_POINTS,
				Double.toString(custom.getPortraitHeightPoints()));
		saved.setProperty(ApplicationOptions.PRINT_PAPER_ORIENTATION, custom.getOrientation().name());
		saved.setProperty(ApplicationOptions.PRINT_PAPER_DPI, Integer.toString(custom.getPrintDpi()));
		assertEquals(custom, new ApplicationOptions(saved).getPrintPaperFormat());
	}

	@Test
	public void invalidPrintPaperFormatFallsBackToDefault() {
		final Properties properties = new Properties();
		properties.setProperty(ApplicationOptions.PRINT_PAPER_WIDTH_POINTS, "not-a-number");
		properties.setProperty(ApplicationOptions.PRINT_PAPER_HEIGHT_POINTS, "792");
		assertEquals(PaperFormat.defaultFormat(), new ApplicationOptions(properties).getPrintPaperFormat());
		properties.setProperty(ApplicationOptions.PRINT_PAPER_WIDTH_POINTS, "-1");
		assertEquals(PaperFormat.defaultFormat(), new ApplicationOptions(properties).getPrintPaperFormat());
		properties.setProperty(ApplicationOptions.PRINT_PAPER_WIDTH_POINTS, "612");
		properties.setProperty(ApplicationOptions.PRINT_PAPER_ORIENTATION, "UNKNOWN");
		assertEquals(PaperFormat.defaultFormat(), new ApplicationOptions(properties).getPrintPaperFormat());
	}

	@Test
	public void playFromLabelsMatchNwc() {
		assertEquals("from beginning", PlayFrom.BEGINNING.getLabel());
		assertEquals("from insertion point", PlayFrom.INSERTION_POINT.getLabel());
		assertEquals("from current measure", PlayFrom.CURRENT_MEASURE.getLabel());
		assertEquals("from 1 measure back", PlayFrom.ONE_MEASURE_BACK.getLabel());
		assertEquals("from 2 measures back", PlayFrom.TWO_MEASURES_BACK.getLabel());
		assertEquals("from 3 measures back", PlayFrom.THREE_MEASURES_BACK.getLabel());
	}

	@Test
	public void pluginOptionsRoundTripAndClamp() {
		final ApplicationOptions options = new ApplicationOptions(new Properties());
		assertEquals(ApplicationOptions.DEFAULT_PLUGIN_TIMEOUT_MS, options.getPluginTimeoutMs());
		options.setPluginTimeoutMs(250);
		assertEquals(250, options.getPluginTimeoutMs());
		options.setPluginTimeoutMs(0);
		assertEquals(1, options.getPluginTimeoutMs());
		options.setPluginTimeoutMs(-10);
		assertEquals(1, options.getPluginTimeoutMs());
		options.setPluginTimeoutMs(350);
		final java.util.Properties saved = new java.util.Properties();
		saved.setProperty(ApplicationOptions.PLUGIN_TIMEOUT_MS, "350");
		assertEquals(350, new ApplicationOptions(saved).getPluginTimeoutMs());
		saved.setProperty(ApplicationOptions.PLUGIN_TIMEOUT_MS, "invalid");
		assertEquals(ApplicationOptions.DEFAULT_PLUGIN_TIMEOUT_MS, new ApplicationOptions(saved).getPluginTimeoutMs());

		final ApplicationOptions folders = new ApplicationOptions(new Properties());
		assertTrue(folders.getPluginFolders().isEmpty());
		folders.setPluginFolders(List.of(Path.of("/tmp/a"), Path.of("/tmp/b")));
		assertEquals(List.of(Path.of("/tmp/a"), Path.of("/tmp/b")),
				folders.getPluginFolders());

		assertNull(options.getPluginEnabled("X"));
		assertNull(options.getPluginNwc275Compatible("X"));
		options.setPluginEnabled("X", false);
		options.setPluginNwc275Compatible("X", true);
		assertEquals(Boolean.FALSE, options.getPluginEnabled("X"));
		assertEquals(Boolean.TRUE, options.getPluginNwc275Compatible("X"));
	}

	@Test
	public void folderOptionsUseDefaultsAndRoundTrip() {
		final ApplicationOptions options = new ApplicationOptions(new Properties());
		assertEquals(ApplicationOptions.getDefaultSongFilesFolder(), options.getSongFilesFolder());
		assertEquals(ApplicationOptions.getDefaultMidiFilesFolder(), options.getMidiFilesFolder());
		assertEquals(ApplicationOptions.getDefaultTemplatesFolder(), options.getTemplatesFolder());
		assertEquals(ApplicationOptions.getDefaultBackupFilesFolder(), options.getBackupFilesFolder());
		assertEquals(ApplicationOptions.getDefaultConfigFilesFolder(), options.getConfigFilesFolder());
		assertEquals(ApplicationOptions.getDefaultAutoSaveRecoveryFolder(), options.getAutoSaveRecoveryFolder());
		assertEquals(ApplicationOptions.getDefaultInstrumentTreeFolder(), options.getInstrumentTreeFolder());
		assertEquals(Path.of("songs"), ApplicationOptions.getDefaultSongFilesFolder().getFileName());

		options.setSongFilesFolder("/tmp/songs");
		options.setMidiFilesFolder("/tmp/midi");
		options.setTemplatesFolder("/tmp/templates");
		options.setBackupFilesFolder("/tmp/backups");
		options.setConfigFilesFolder("/tmp/config");
		options.setAutoSaveRecoveryFolder("/tmp/recovery");
		options.setInstrumentTreeFolder("/tmp/instruments");
		assertEquals(Path.of("/tmp/songs"), options.getSongFilesFolder());
		assertEquals(Path.of("/tmp/midi"), options.getMidiFilesFolder());
		assertEquals(Path.of("/tmp/templates"), options.getTemplatesFolder());
		assertEquals(Path.of("/tmp/backups"), options.getBackupFilesFolder());
		assertEquals(Path.of("/tmp/config"), options.getConfigFilesFolder());
		assertEquals(Path.of("/tmp/recovery"), options.getAutoSaveRecoveryFolder());
		assertEquals(Path.of("/tmp/instruments"), options.getInstrumentTreeFolder());

		options.setSongFilesFolder(" ");
		assertEquals(ApplicationOptions.getDefaultSongFilesFolder(), options.getSongFilesFolder());
	}

	@Test
	public void invalidFolderOptionsFallBackToDefaults() {
		final Properties properties = new Properties();
		properties.setProperty(ApplicationOptions.SONG_FILES_FOLDER, "\0");
		properties.setProperty(ApplicationOptions.MIDI_FILES_FOLDER, "\0");
		properties.setProperty(ApplicationOptions.TEMPLATES_FOLDER, "\0");
		properties.setProperty(ApplicationOptions.BACKUP_FILES_FOLDER, "\0");
		properties.setProperty(ApplicationOptions.CONFIG_FILES_FOLDER, "\0");
		properties.setProperty(ApplicationOptions.AUTO_SAVE_RECOVERY_FOLDER, "\0");
		properties.setProperty(ApplicationOptions.INSTRUMENT_TREE_FOLDER, "\0");
		final ApplicationOptions options = new ApplicationOptions(properties);
		assertEquals(ApplicationOptions.getDefaultSongFilesFolder(), options.getSongFilesFolder());
		assertEquals(ApplicationOptions.getDefaultMidiFilesFolder(), options.getMidiFilesFolder());
		assertEquals(ApplicationOptions.getDefaultTemplatesFolder(), options.getTemplatesFolder());
		assertEquals(ApplicationOptions.getDefaultBackupFilesFolder(), options.getBackupFilesFolder());
		assertEquals(ApplicationOptions.getDefaultConfigFilesFolder(), options.getConfigFilesFolder());
		assertEquals(ApplicationOptions.getDefaultAutoSaveRecoveryFolder(), options.getAutoSaveRecoveryFolder());
		assertEquals(ApplicationOptions.getDefaultInstrumentTreeFolder(), options.getInstrumentTreeFolder());
	}

	@Test
	public void portUsageAllowsNotesOnEntryExceptWhilePlaying() {
		assertTrue(MidiPortUsage.ALWAYS.allowsNotesOnEntry());
		assertTrue(MidiPortUsage.WHILE_ACTIVE.allowsNotesOnEntry());
		assertFalse(MidiPortUsage.WHILE_PLAYING.allowsNotesOnEntry());
	}

}
