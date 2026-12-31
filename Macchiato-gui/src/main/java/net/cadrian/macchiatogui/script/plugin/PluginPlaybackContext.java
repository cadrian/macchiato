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
package net.cadrian.macchiatogui.script.plugin;

import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.KeySignature;

public record PluginPlaybackContext(long startTick, Clef clef, KeySignature keySignature, long barLength,
		int defaultVelocity, long ppq, PlaybackSink sink) {

	public interface PlaybackSink {
		void note(long startTick, long durationTicks, int midiNote, int velocity);

		void midi(long startTick, int command, int data1, int data2);
	}

}
