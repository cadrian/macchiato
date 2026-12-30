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
import java.awt.print.PageFormat;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs interactive Java printing: native print dialog on the EDT, progress
 * dialog and cancellable print work off the EDT.
 */
public final class PrintJobRunner {

	private static final Logger LOGGER = LoggerFactory.getLogger(PrintJobRunner.class);

	private PrintJobRunner() {
		// utility class
	}

	/**
	 * Must be called on the EDT.
	 */
	public static void printInteractive(final Component parent, final PrintDocument document,
			final PrintSettings settings) {
		if (document == null || document.getPageCount() == 0) {
			JOptionPane.showMessageDialog(parent, "There are no printable pages.", "Print",
					JOptionPane.INFORMATION_MESSAGE);
			return;
		}
		final PrinterJob job;
		try {
			job = PrinterJob.getPrinterJob();
		} catch (final RuntimeException ex) {
			LOGGER.error("Could not create printer job", ex);
			showError(parent, ex);
			return;
		}
		if (job == null) {
			JOptionPane.showMessageDialog(parent, "No printer service is available.", "Print",
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		final PageFormat pageFormat = PrintablePageFormat.createPageFormat(settings, job.defaultPage());
		if (PrintablePageFormat.isContentOutsideImageable(settings, pageFormat)) {
			LOGGER.warn("Print content extends outside the printer imageable area; scaling content to fit");
		}
		final AtomicBoolean cancelled = new AtomicBoolean();
		job.setPrintable(new PrintDocumentPrintable(document, settings, cancelled::get), pageFormat);
		if (!job.printDialog()) {
			return;
		}

		final Window parentWindow = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
		final JDialog progress = createProgress(parentWindow, cancelled);
		progress.setVisible(true);
		final SwingWorker<PrinterException, Void> worker = new SwingWorker<>() {
			@Override
			protected PrinterException doInBackground() {
				try {
					job.print();
					return null;
				} catch (final PrinterException ex) {
					return ex;
				}
			}

			@Override
			protected void done() {
				progress.dispose();
				try {
					final PrinterException error = get();
					if (error != null && !cancelled.get()) {
						LOGGER.error("Printing failed", error);
						showError(parent, error);
					}
				} catch (final InterruptedException ex) {
					Thread.currentThread().interrupt();
				} catch (final ExecutionException ex) {
					LOGGER.error("Printing failed", ex.getCause());
					if (!cancelled.get()) {
						showError(parent, ex.getCause());
					}
				}
			}
		};
		worker.execute();
	}

	private static JDialog createProgress(final Window parent, final AtomicBoolean cancelled) {
		final JDialog dialog = new JDialog(parent, "Printing", JDialog.ModalityType.MODELESS);
		dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
		final JLabel label = new JLabel("Sending score to printer…");
		final JButton cancel = new JButton("Cancel");
		cancel.addActionListener(e -> {
			cancelled.set(true);
			cancel.setEnabled(false);
			label.setText("Cancelling…");
		});
		final JPanel content = new JPanel(new BorderLayout(8, 8));
		content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
		content.add(label, BorderLayout.CENTER);
		content.add(cancel, BorderLayout.EAST);
		dialog.setContentPane(content);
		dialog.pack();
		dialog.setLocationRelativeTo(parent);
		return dialog;
	}

	private static void showError(final Component parent, final Throwable error) {
		final String message = error == null || error.getMessage() == null ? "Printing failed" : error.getMessage();
		JOptionPane.showMessageDialog(parent, message, "Print", JOptionPane.ERROR_MESSAGE);
	}

}
