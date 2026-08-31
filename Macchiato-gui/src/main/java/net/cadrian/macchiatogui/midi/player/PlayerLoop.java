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

import java.util.Iterator;
import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.midi.player.ScorePlayer.Listener;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Tempo;

/**
 * The actual score player, running in a dedicated Thread. Final objects are
 * shared with {@link PlayerImpl}
 */
class PlayerLoop implements Runnable, PlayerMessageVisitor {

	private static final long POLLING_PERIOD = 50L;

	private static final Logger LOGGER = LoggerFactory.getLogger(PlayerLoop.class);

	private final AtomicReference<State> state;
	private final MidiMessages messages;
	private final Listener listener;

	private Iterator<Long> timestamps;

	private long start;
	private Long next;
	private long pauseTime;
	private long nextTimestamp;

	private long tempoMS = computeTicks(60, Tempo.DEFAULT_DURATION);

	PlayerLoop(final AtomicReference<State> state, final MidiMessages messages, final Listener listener) {
		this.state = state;
		this.messages = messages;
		this.listener = listener;
	}

	@Override
	public void run() {
		LOGGER.info("Starting player thread");

		boolean finished = false;
		do {
			final State state;
			synchronized (this.state) {
				state = this.state.get();
			}
			// LOGGER.debug("state={}", state);

			switch (state) {
			case STOPPED:
				// nothing to do, waiting for start
				try {
					Thread.sleep(POLLING_PERIOD);
				} catch (final InterruptedException e) {
					LOGGER.warn("Interrupted", e);
					Thread.currentThread().interrupt();
					return;
				}
				break;
			case STARTING:
				timestamps = messages.getTimestamps().iterator();
				// Give a bit of leeway before starting
				start = System.currentTimeMillis() + POLLING_PERIOD;
				synchronized (this.state) {
					this.state.set(State.PLAYING);
					this.state.notifyAll();
				}
				break;
			case RESUMING:
				final long resumeTime = System.currentTimeMillis();
				// TODO resume all sounds
				start += resumeTime - pauseTime;
				synchronized (this.state) {
					this.state.set(State.PLAYING);
					this.state.notifyAll();
				}
				break;
			case PLAYING:
				if (next == null) {
					LOGGER.debug("Getting next events index");
					if (timestamps.hasNext()) {
						next = timestamps.next();
						final long nextTime = computeNextTime(next);
						nextTimestamp = start + nextTime;
						LOGGER.debug("Next events timestamp: {} -- next time: {}", nextTimestamp, nextTime);
					} else {
						LOGGER.debug("No more events");
						if (listener != null) {
							listener.onFinished();
						}
						synchronized (this.state) {
							this.state.set(State.STOPPED);
							this.state.notifyAll();
						}
						finished = true;
					}
				}

				// LOGGER.debug("Next events index: {}", next);

				if (!finished) {
					assert next != null;
					final long now = System.currentTimeMillis();
					// LOGGER.debug("Now: {} (start: {})", now, start);

					final boolean playNow;
					if (nextTimestamp <= now) {
						playNow = true;
					} else {
						try {
							if (nextTimestamp < now - POLLING_PERIOD) {
								final long delta = now - nextTimestamp;
								// LOGGER.debug("Sleeping for {} ms", delta);
								Thread.sleep(delta);
								playNow = true;
							} else {
								// LOGGER.debug("Sleeping for 50 ms");
								Thread.sleep(POLLING_PERIOD);
								playNow = false;
							}
						} catch (final InterruptedException e) {
							LOGGER.warn("Interrupted", e);
							Thread.currentThread().interrupt();
							return;
						}
					}

					if (playNow) {
						final long drift = System.currentTimeMillis() - nextTimestamp;
						LOGGER.debug("drift={}", drift);

						if (listener != null) {
							listener.onEvent(next);
						}

						for (final PlayerMessage message : messages.getDeviceMessages(next)) {
							// LOGGER.debug("Sending message: {}", message);
							message.accept(this);
						}
						// start += drift; // TODO see if it is a good idea or not

						// Done: next events please
						next = null;
					}
				}
				break;
			case PAUSING:
				pauseTime = System.currentTimeMillis();
				// TODO pause all sounds
				synchronized (this.state) {
					this.state.set(State.PAUSED);
					this.state.notifyAll();
				}
				break;
			case PAUSED:
				try {
					Thread.sleep(POLLING_PERIOD);
				} catch (final InterruptedException e) {
					LOGGER.warn("Interrupted", e);
					Thread.currentThread().interrupt();
					return;
				}
			case STOPPING:
				finished = true;
				synchronized (this.state) {
					this.state.set(State.STOPPED);
					this.state.notifyAll();
				}
				break;
			}
		} while (!finished);

		LOGGER.info("Finished playing.");
	}

	/**
	 * Compute the next time according to the current tempo.
	 */
	private long computeNextTime(final long next) {
		// 60_000 ms = 60 secondes
		return next * 60_000L / tempoMS;
	}

	@Override
	public void visitPlayerMidiMessage(final PlayerMidiMessage message) {
		message.getDevice().send(message.getMessage());
	}

	@Override
	public void visitPlayerTempoChangeMessage(final PlayerTempoChangeMessage message) {
		final int tempoBPM = message.getTempo();
		final Duration tempoBeat = message.getBeat();

		tempoMS = computeTicks(tempoBPM, tempoBeat);
	}

	public long computeTicks(final int tempoBPM, final Duration tempoBeat) {
		final long ticks = tempoBeat.getDuration().tick;
		return tempoBPM * switch (tempoBeat.getDotted()) {
		case 0 -> ticks;
		case 1 -> ticks + ticks / 2;
		case 2 -> ticks + ticks / 2 + ticks / 4;
		default -> ticks;
		};
	}

}