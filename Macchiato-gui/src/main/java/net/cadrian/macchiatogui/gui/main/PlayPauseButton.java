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
package net.cadrian.macchiatogui.gui.main;

import java.awt.Font;
import java.io.IOException;

import javax.swing.JButton;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MidiPortUsage;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.midi.player.Player;
import net.cadrian.macchiatogui.midi.player.PlayerException;
import net.cadrian.macchiatogui.midi.player.PlaybackCountdown;
import net.cadrian.macchiatogui.midi.player.ScorePlayer;

class PlayPauseButton extends JToggleButton {

	private static final long serialVersionUID = 40034776509451848L;

	private static final Logger LOGGER = LoggerFactory.getLogger(PlayPauseButton.class);

	private static final String SYMBOL_PLAY = "\u23F5"; // ⏵
	private static final String SYMBOL_PAUSE = "\u23F8"; // ⏸
	private static final String SYMBOL_STOP = "\u23F9"; // ⏹

	public enum State {
		STOPPED, PLAYING, PAUSED
	}

	private volatile State currentState = State.STOPPED;
	private final JButton stopButton;
	private final ApplicationContext context;
	private final CountdownController countdownController = new CountdownController();
	private final Object playerLock = new Object();

	private volatile ScoreEditor editor;
	private volatile ScorePlayer scorePlayer;
	private volatile Player player;
	private long pausedTick;
	private volatile int playGeneration;

	public PlayPauseButton(final ApplicationContext context) {
		super(SYMBOL_PLAY);

		this.context = context;

		stopButton = new JButton(SYMBOL_STOP);
		stopButton.setEnabled(false);

		setFont(new Font("Dialog", Font.PLAIN, 16));
		stopButton.setFont(new Font("Dialog", Font.PLAIN, 16));

		setFocusable(false);
		setFocusPainted(false);
		stopButton.setFocusable(false);

		addActionListener(e -> {
			switch (currentState) {
			case STOPPED:
				startFromConfigured();
				break;
			case PAUSED:
				resumePlayback();
				break;
			case PLAYING:
				pausePlayback();
				break;
			default:
				break;
			}
		});

		stopButton.addActionListener(e -> stopPlayback());
	}

	/**
	 * Met à jour l'état UI (icône, sélection, état du bouton Stop).
	 */
	public void setState(final State newState) {
		currentState = newState;

		switch (newState) {
		case PLAYING:
			setSelected(true);
			setText(SYMBOL_PAUSE);
			setToolTipText("Pause");
			stopButton.setEnabled(true);
			break;

		case PAUSED:
			setSelected(true); // Says selected during pause
			setText(SYMBOL_PLAY);
			setToolTipText("Play");
			stopButton.setEnabled(true);
			break;

		case STOPPED:
			setSelected(false); // Unselected on stop
			setText(SYMBOL_PLAY);
			setToolTipText("Play");
			stopButton.setEnabled(false);
			break;
		}
	}

	public JButton getStopButton() {
		return stopButton;
	}

	private void startFromConfigured() {
		if (scorePlayer == null || editor == null) {
			return;
		}
		final long startTick = editor.getPlaybackStartTick(context.getOptions().getPlayFrom());
		pausedTick = startTick;
		setState(State.PLAYING);
		final int generation = ++playGeneration;
		final int countdown = context.getOptions().getPlayStartCountdown();
		if (countdown > 0) {
			final PlaybackCountdown.CountdownPlan plan = PlaybackCountdown.plan(editor.getScore(), countdown);
			if (!plan.isEmpty()) {
				countdownController.start(plan, context.getOptions().isPlayShowCountdown(),
						() -> startPlayback(generation, startTick));
				return;
			}
		}
		startPlayback(generation, startTick);
	}

	private void resumePlayback() {
		if (scorePlayer == null || editor == null) {
			return;
		}
		final Player current = player;
		if (current != null) {
			setState(State.PLAYING);
			try {
				current.play();
			} catch (final PlayerException e) {
				LOGGER.error("Player resume error", e);
				resetAfterError();
			}
		} else {
			setState(State.PLAYING);
			final int generation = ++playGeneration;
			startPlayback(generation, pausedTick);
		}
	}

	private void startPlayback(final int generation, final long startTick) {
		if (generation != playGeneration) {
			return;
		}
		final ScorePlayer currentScorePlayer = scorePlayer;
		if (currentScorePlayer == null) {
			SwingUtilities.invokeLater(() -> {
				if (generation == playGeneration) {
					setState(State.STOPPED);
				}
			});
			return;
		}
		try {
			final Player newPlayer = currentScorePlayer.getPlayer(context, createListener(generation), startTick);
			synchronized (playerLock) {
				if (generation != playGeneration) {
					closeQuietly(newPlayer);
					return;
				}
				player = newPlayer;
				newPlayer.play();
			}
		} catch (final PlayerException e) {
			LOGGER.error("Player play error", e);
			SwingUtilities.invokeLater(() -> {
				if (generation == playGeneration) {
					resetAfterError();
				}
			});
		}
	}

	private ScorePlayer.Listener createListener(final int generation) {
		return new ScorePlayer.Listener() {
			@Override
			public void onFinished() {
				SwingUtilities.invokeLater(() -> handleFinished(generation));
			}

			@Override
			public void onEvent(final long time) {
				if (generation != playGeneration) {
					return;
				}
				final ScoreEditor current = editor;
				if (current != null) {
					current.playingAt(time);
				}
			}
		};
	}

	private void handleFinished(final int generation) {
		if (generation != playGeneration) {
			return;
		}
		playGeneration++;
		closePlayer();
		setState(State.STOPPED);
		if (editor != null) {
			editor.stopPlaying();
		}
	}

	private void pausePlayback() {
		if (countdownController.isActive()) {
			countdownController.cancel();
			playGeneration++;
			setState(State.STOPPED);
			return;
		}
		final Player current = player;
		if (current == null) {
			setState(State.PAUSED);
			return;
		}
		try {
			current.pause();
			pausedTick = current.getTickPosition();
			if (context.getOptions().getMidiPortUsage() == MidiPortUsage.WHILE_PLAYING) {
				playGeneration++;
				closePlayer();
			}
			setState(State.PAUSED);
		} catch (final PlayerException e) {
			LOGGER.error("Player pause error", e);
			resetAfterError();
		}
	}

	private void stopPlayback() {
		countdownController.cancel();
		playGeneration++;
		closePlayer();
		setState(State.STOPPED);
		if (editor != null) {
			editor.stopPlaying();
		}
	}

	/**
	 * Stop and release playback when the application window becomes inactive under
	 * the "While Active" policy.
	 */
	void stopFromPolicy() {
		if (currentState != State.STOPPED || player != null || countdownController.isActive()) {
			stopPlayback();
		}
	}

	private void resetAfterError() {
		countdownController.cancel();
		playGeneration++;
		closePlayer();
		setState(State.STOPPED);
		if (editor != null) {
			editor.stopPlaying();
		}
	}

	private void closePlayer() {
		final Player current;
		synchronized (playerLock) {
			current = player;
			player = null;
		}
		closeQuietly(current);
	}

	private static void closeQuietly(final Player current) {
		if (current != null) {
			try {
				current.close();
			} catch (final IOException e) {
				LOGGER.warn("Error closing player", e);
			}
		}
	}

	void setCountdownOverlay(final CountdownOverlay overlay) {
		countdownController.setPresenter(overlay);
		if (overlay != null) {
			overlay.setPaintReporter(countdownController::reportPaintNanos);
		}
	}

	public void setScoreEditor(final ScoreEditor editor) {
		if (currentState != State.STOPPED || player != null || countdownController.isActive()) {
			stopPlayback();
		}
		this.editor = editor;
		scorePlayer = editor == null ? null : new ScorePlayer(editor.getScore());
	}
}
