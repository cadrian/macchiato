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
package net.cadrian.macchiatogui.gui.print;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.nwc.model.SongInfo;

/**
 * Swing file chooser, overwrite confirmation, progress and background worker
 * around {@link PdfExporter}.
 */
public final class PdfExportRunner {

	private static final Logger LOGGER = LoggerFactory.getLogger(PdfExportRunner.class);

	@FunctionalInterface
	private interface ExportAction {
		void run() throws Exception;
	}

	private PdfExportRunner() {
		// utility class
	}

	/**
	 * Choose a PDF destination on the EDT. Must be called on the EDT.
	 */
	public static Path chooseTarget(final Component parent, final Path defaultTarget, final File currentDirectory) {
		final File startDirectory;
		if (defaultTarget != null && defaultTarget.toAbsolutePath().getParent() != null) {
			startDirectory = defaultTarget.toAbsolutePath().getParent().toFile();
		} else if (currentDirectory != null) {
			startDirectory = currentDirectory;
		} else {
			startDirectory = null;
		}
		final JFileChooser chooser = new JFileChooser(startDirectory);
		chooser.setDialogTitle("Export PDF");
		chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
		chooser.setFileFilter(new FileNameExtensionFilter("PDF files", "pdf"));
		chooser.setAcceptAllFileFilterUsed(false);
		if (defaultTarget != null) {
			chooser.setSelectedFile(defaultTarget.toFile());
		}
		if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
			return null;
		}
		final Path target = normalizedPdfPath(chooser.getSelectedFile().toPath());
		if (Files.exists(target)) {
			final int result = JOptionPane.showConfirmDialog(parent,
					"<html>The file <b>" + target.getFileName() + "</b> already exists.<br/>"
							+ "Do you want to replace it?</html>",
					"Export PDF", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
			if (result != JOptionPane.YES_OPTION) {
				return null;
			}
		}
		return target;
	}

	public static Path normalizedPdfPath(final Path selected) {
		final String name = selected.getFileName().toString();
		if (name.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
			return selected;
		}
		return selected.resolveSibling(name + ".pdf");
	}

	/**
	 * Paginate and export a view on a background worker. Must be called on the
	 * EDT.
	 */
	public static void exportViewAsync(final Component parent, final PrintView view, final PrintSettings settings,
			final Path target) {
		exportAsync(parent, "Exporting PDF…", () -> {
			final PrintDocument document = PrintDocumentPaginator.paginate(view, settings, () -> false);
			if (document == null || document.getPageCount() == 0) {
				throw new IOException("There are no printable pages.");
			}
			PdfExporter.export(document, settings, view.getSongInfo(), target);
		});
	}

	/**
	 * Export an already composed document on a background worker. Must be called
	 * on the EDT.
	 */
	public static void exportDocumentAsync(final Component parent, final PrintDocument document,
			final PrintSettings settings, final SongInfo songInfo, final Path target) {
		exportAsync(parent, "Exporting PDF…", () -> {
			if (document == null || document.getPageCount() == 0) {
				throw new IOException("There are no printable pages.");
			}
			PdfExporter.export(document, settings, songInfo, target);
		});
	}

	private static void exportAsync(final Component parent, final String message, final ExportAction action) {
		final Window parentWindow = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
		final JDialog progress = createProgress(parentWindow, message);
		progress.setVisible(true);
		final SwingWorker<Void, Void> worker = new SwingWorker<>() {
			@Override
			protected Void doInBackground() throws Exception {
				action.run();
				return null;
			}

			@Override
			protected void done() {
				progress.dispose();
				try {
					get();
				} catch (final InterruptedException ex) {
					Thread.currentThread().interrupt();
				} catch (final ExecutionException ex) {
					LOGGER.error("PDF export failed", ex.getCause());
					final String text = ex.getCause() == null || ex.getCause().getMessage() == null
							? "PDF export failed"
							: ex.getCause().getMessage();
					JOptionPane.showMessageDialog(parent, text, "Export PDF", JOptionPane.ERROR_MESSAGE);
				}
			}
		};
		worker.execute();
	}

	private static JDialog createProgress(final Window parent, final String message) {
		final JDialog dialog = new JDialog(parent, "Export PDF", JDialog.ModalityType.MODELESS);
		dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
		final JLabel label = new JLabel(message);
		final JPanel content = new JPanel(new BorderLayout());
		content.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
		content.add(label, BorderLayout.CENTER);
		dialog.setContentPane(content);
		dialog.pack();
		dialog.setLocationRelativeTo(parent);
		return dialog;
	}

}
