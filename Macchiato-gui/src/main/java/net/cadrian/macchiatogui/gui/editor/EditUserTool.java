/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;
import net.cadrian.macchiatogui.nwc.parser.NwctxtModelWriter;

/**
 * One undoable user-tool score replacement. The before/after nwctxt is kept so
 * even multi-staff / multi-element tool output is restored as a single edit.
 */
class EditUserTool extends AbstractRebuildEdit {

	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LoggerFactory.getLogger(EditUserTool.class);

	private final String beforeText;
	private final String afterText;

	EditUserTool(final ScoreEditor editor, final String beforeText, final String afterText) {
		super(editor);
		this.beforeText = beforeText;
		this.afterText = afterText;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		apply(beforeText);
		rebuild();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		apply(afterText);
		rebuild();
	}

	void execute() {
		apply(afterText);
		rebuild();
	}

	private void apply(final String text) {
		if (text == null || text.isBlank()) {
			return;
		}
		Path temp = null;
		try {
			temp = Files.createTempFile("macchiato-user-tool", ".nwctxt");
			Files.writeString(temp, NwctxtModelWriter.stripUnsupportedLines(text), StandardCharsets.UTF_8);
			final Score parsed = new NwcModelBuilder(temp.toString()).read();
			editor.getScore().replaceWith(parsed);
		} catch (final IOException | RuntimeException e) {
			LOGGER.warn("Could not apply user-tool output", e);
		} finally {
			if (temp != null) {
				try {
					Files.deleteIfExists(temp);
				} catch (final IOException e) {
					// ignore
				}
			}
		}
	}
}
