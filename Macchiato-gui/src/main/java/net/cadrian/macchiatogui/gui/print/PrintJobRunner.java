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
import java.awt.print.Book;
import java.awt.print.PageFormat;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.print.PrintService;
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
		printInteractive(parent, document, settings, null);
	}

	/**
	 * Must be called on the EDT. {@code sourceName} is the source file name (or
	 * score title), used as the print job name so PDF-printer output is named
	 * after the source file.
	 */
	public static void printInteractive(final Component parent, final PrintDocument document,
			final PrintSettings settings, final String sourceName) {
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
		final Book book = new Book();
		book.append(new PrintDocumentPrintable(document, settings, cancelled::get), pageFormat, document.getPageCount());
		job.setPageable(book);
		final String jobName = jobNameFor(sourceName);
		job.setJobName(jobName);
		if (!job.printDialog()) {
			return;
		}
		job.setJobName(jobName);

		final Window parentWindow = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
		final JDialog progress = createProgress(parentWindow, cancelled);
		progress.setVisible(true);
		final SwingWorker<PrinterException, Void> worker = new SwingWorker<>() {
			@Override
			protected PrinterException doInBackground() {
				if (canPrintViaLp()) {
					try {
						printViaLp(document, settings, jobName, job.getPrintService());
						return null;
					} catch (final IOException | RuntimeException ex) {
						LOGGER.warn("CUPS lp printing failed, falling back to Java printing", ex);
					}
				}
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

	private static boolean canPrintViaLp() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("linux");
	}

	private static void printViaLp(final PrintDocument document, final PrintSettings settings, final String jobName,
			final PrintService service) throws IOException {
		if (service == null || service.getName() == null || service.getName().isBlank()) {
			throw new IOException("No CUPS printer selected");
		}
		final Path pdf = Files.createTempFile("macchiato-print-", ".pdf");
		try {
			PdfExporter.export(document, settings, null, pdf);
			final Process process = new ProcessBuilder("lp", "-d", service.getName(), "-t", jobName, pdf.toString())
					.redirectErrorStream(true).start();
			final int code;
			try {
				code = process.waitFor();
			} catch (final InterruptedException ex) {
				Thread.currentThread().interrupt();
				throw new IOException("lp interrupted", ex);
			}
			if (code != 0) {
				throw new IOException("lp exited with code " + code);
			}
		} finally {
			Files.deleteIfExists(pdf);
		}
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

	/**
	 * Base source name used as the print job name (extension removed, so a PDF
	 * printer creates {@code <source>.pdf}).
	 */
	public static String jobNameFor(final String sourceName) {
		final String base = baseName(sourceName);
		return base.isEmpty() ? "Macchiato" : base;
	}

	/**
	 * Default exported PDF file name for a source file/title.
	 */
	public static String pdfFileNameFor(final String sourceName) {
		final String trimmed = sourceName == null ? "" : sourceName.trim();
		if (trimmed.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
			return trimmed;
		}
		return jobNameFor(sourceName) + ".pdf";
	}

	private static String baseName(final String sourceName) {
		if (sourceName == null) {
			return "";
		}
		String name = sourceName.trim();
		final int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
		if (slash >= 0) {
			name = name.substring(slash + 1);
		}
		final int dot = name.lastIndexOf('.');
		if (dot > 0) {
			name = name.substring(0, dot);
		}
		return name;
	}

	private static void showError(final Component parent, final Throwable error) {
		final String message = error == null || error.getMessage() == null ? "Printing failed" : error.getMessage();
		JOptionPane.showMessageDialog(parent, message, "Print", JOptionPane.ERROR_MESSAGE);
	}

}
