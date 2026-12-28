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
package net.cadrian.macchiatogui.midi.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.cadrian.macchiatogui.context.PlayFrom;

/**
 * Resolves the configured playback start location to a score tick.
 */
public final class PlaybackStartResolver {

	private PlaybackStartResolver() {
		throw new IllegalStateException("no instance");
	}

	public static long resolve(final PlayFrom playFrom, final long insertionTick, final List<Long> measureStartTicks) {
		if (playFrom == null || playFrom == PlayFrom.BEGINNING) {
			return 0;
		}
		if (playFrom == PlayFrom.INSERTION_POINT) {
			return Math.max(0, insertionTick);
		}
		if (measureStartTicks == null || measureStartTicks.isEmpty()) {
			return 0;
		}
		final List<Long> starts = new ArrayList<>(measureStartTicks);
		Collections.sort(starts);
		if (starts.get(0) > insertionTick) {
			return 0;
		}
		int current = 0;
		for (int i = 0; i < starts.size(); i++) {
			if (starts.get(i) <= insertionTick) {
				current = i;
			} else {
				break;
			}
		}
		final int target = Math.max(0, current - playFrom.getMeasuresBack());
		return starts.get(target);
	}

}
