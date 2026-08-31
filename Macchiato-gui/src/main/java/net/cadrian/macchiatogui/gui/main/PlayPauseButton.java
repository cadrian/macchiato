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

import javax.swing.JButton;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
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
			case PAUSED:
				setState(State.PLAYING);
				try {
					onPlay();
				} catch (final PlayerException e1) {
					LOGGER.error("Player play error", e1);
					// TODO error dialog
					setState(State.STOPPED);
				}
				break;

			case PLAYING:
				setState(State.PAUSED);
				try {
					onPause();
				} catch (final PlayerException e1) {
					LOGGER.error("Player pause error", e1);
					// TODO error dialog? I think it should not happen
					setState(State.STOPPED);
				}
				break;
			}
		});

		stopButton.addActionListener(e -> {
			if (currentState != State.STOPPED) {
				setState(State.STOPPED);
				try {
					onStop();
				} catch (final PlayerException e1) {
					LOGGER.warn("Ignoring player stop error", e1);
				}
				if (editor != null) {
					editor.stopPlaying();
				}
			}
		});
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

	private void onPlay() throws PlayerException {
		if (scorePlayer == null) {
			return;
		}
		player = scorePlayer.getPlayer(context, new ScorePlayer.Listener() {

			@Override
			public void onFinished() {
				SwingUtilities.invokeLater(() -> {
					setState(State.STOPPED);
					if (editor != null) {
						editor.stopPlaying();
					}
				});
			}

			@Override
			public void onEvent(final long time) {
				editor.playingAt(time);
			}

		});
		player.play();
	}

	private void onPause() throws PlayerException {
		if (player != null) {
			player.pause();
		}
	}

	private void onStop() throws PlayerException {
		if (player != null) {
			player.stop();
			player = null;
		}
	}

	public void setScoreEditor(final ScoreEditor editor) {
		if (player != null) {
			try {
				player.stop();
			} catch (final PlayerException e) {
				LOGGER.warn("Ignoring previous player error", e);
			}
			player = null;
		}
		this.editor = editor;
		scorePlayer = editor == null ? null : new ScorePlayer(editor.getScore());
	}
}