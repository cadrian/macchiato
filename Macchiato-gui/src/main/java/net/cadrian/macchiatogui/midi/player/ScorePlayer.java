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

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Score;

/**
 * Allow to play a given score
 */
public class ScorePlayer {

	public interface Listener {
		void onEvent(long time);

		void onFinished();
	}

	private final Score score;

	public ScorePlayer(final Score score) {
		this.score = score;
	}

	public Player getPlayer(final ApplicationContext context, final Listener listener) throws PlayerException {
		return getPlayer(context, listener, 0);
	}

	public Player getPlayer(final ApplicationContext context, final Listener listener, final long startTick)
			throws PlayerException {
		return new PlayerSequencerImpl(context, score, listener, Math.max(0, startTick));
	}

}
