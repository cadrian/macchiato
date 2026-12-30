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
import static org.junit.Assert.assertTrue;

import java.util.Properties;

import org.junit.Test;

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
	public void playFromLabelsMatchNwc() {
		assertEquals("from beginning", PlayFrom.BEGINNING.getLabel());
		assertEquals("from insertion point", PlayFrom.INSERTION_POINT.getLabel());
		assertEquals("from current measure", PlayFrom.CURRENT_MEASURE.getLabel());
		assertEquals("from 1 measure back", PlayFrom.ONE_MEASURE_BACK.getLabel());
		assertEquals("from 2 measures back", PlayFrom.TWO_MEASURES_BACK.getLabel());
		assertEquals("from 3 measures back", PlayFrom.THREE_MEASURES_BACK.getLabel());
	}

	@Test
	public void portUsageAllowsNotesOnEntryExceptWhilePlaying() {
		assertTrue(MidiPortUsage.ALWAYS.allowsNotesOnEntry());
		assertTrue(MidiPortUsage.WHILE_ACTIVE.allowsNotesOnEntry());
		assertFalse(MidiPortUsage.WHILE_PLAYING.allowsNotesOnEntry());
	}

}
