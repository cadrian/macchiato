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
import javax.swing.Timer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MidiPortUsage;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.midi.player.Player;
import net.cadrian.macchiatogui.midi.player.PlayerException;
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

	private State currentState = State.STOPPED;
	private final JButton stopButton;
	private final ApplicationContext context;

	private ScoreEditor editor;
	private ScorePlayer scorePlayer;
	private Player player;
	private Timer countdownTimer;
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
		final int countdown = context.getOptions().getPlayStartCountdown();
		if (countdown > 0) {
			countdownTimer = new Timer(countdown * 1000, event -> {
				countdownTimer = null;
				startPlayback(startTick);
			});
			countdownTimer.setRepeats(false);
			countdownTimer.start();
		} else {
			startPlayback(startTick);
		}
	}

	private void resumePlayback() {
		if (scorePlayer == null || editor == null) {
			return;
		}
		if (player != null) {
			setState(State.PLAYING);
			try {
				player.play();
			} catch (final PlayerException e) {
				LOGGER.error("Player resume error", e);
				resetAfterError();
			}
		} else {
			setState(State.PLAYING);
			startPlayback(pausedTick);
		}
	}

	private void startPlayback(final long startTick) {
		if (scorePlayer == null) {
			setState(State.STOPPED);
			return;
		}
		final int generation = ++playGeneration;
		try {
			final Player newPlayer = scorePlayer.getPlayer(context, createListener(generation), startTick);
			player = newPlayer;
			newPlayer.play();
		} catch (final PlayerException e) {
			LOGGER.error("Player play error", e);
			resetAfterError();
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
		if (countdownTimer != null) {
			countdownTimer.stop();
			countdownTimer = null;
			playGeneration++;
			setState(State.STOPPED);
			return;
		}
		if (player == null) {
			setState(State.PAUSED);
			return;
		}
		try {
			player.pause();
			pausedTick = player.getTickPosition();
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
		if (countdownTimer != null) {
			countdownTimer.stop();
			countdownTimer = null;
		}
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
		if (currentState != State.STOPPED || player != null || countdownTimer != null) {
			stopPlayback();
		}
	}

	private void resetAfterError() {
		playGeneration++;
		if (countdownTimer != null) {
			countdownTimer.stop();
			countdownTimer = null;
		}
		closePlayer();
		setState(State.STOPPED);
		if (editor != null) {
			editor.stopPlaying();
		}
	}

	private void closePlayer() {
		final Player current = player;
		player = null;
		if (current != null) {
			try {
				current.close();
			} catch (final IOException e) {
				LOGGER.warn("Error closing player", e);
			}
		}
	}

	public void setScoreEditor(final ScoreEditor editor) {
		if (currentState != State.STOPPED || player != null || countdownTimer != null) {
			stopPlayback();
		}
		this.editor = editor;
		scorePlayer = editor == null ? null : new ScorePlayer(editor.getScore());
	}
}
