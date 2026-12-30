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
package net.cadrian.macchiatogui.gui.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToolBar;
import javax.swing.JViewport;
import javax.swing.SwingWorker;
import javax.swing.undo.UndoableEdit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.print.PageRenderer;
import net.cadrian.macchiatogui.gui.print.PdfExportRunner;
import net.cadrian.macchiatogui.gui.print.PrintablePageFormat;
import net.cadrian.macchiatogui.gui.print.PrintDocument;
import net.cadrian.macchiatogui.gui.print.PrintDocumentPaginator;
import net.cadrian.macchiatogui.gui.print.PrintJobRunner;
import net.cadrian.macchiatogui.gui.print.PrintPage;
import net.cadrian.macchiatogui.gui.print.PrintPreviewModel;
import net.cadrian.macchiatogui.gui.print.PrintSettings;
import net.cadrian.macchiatogui.gui.print.PrintView;
import net.cadrian.macchiatogui.nwc.model.SongInfo;

/**
 * Modeless print preview dialog with page navigation, zoom/fit, page-format
 * controls, background pagination, and cursor-page initial navigation.
 */
public class PrintPreviewDialog extends JDialog {

	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LoggerFactory.getLogger(PrintPreviewDialog.class);
	private static final Color DESK = new Color(0x60, 0x60, 0x60);

	private final ScoreEditor editor;
	private final ApplicationContext context;
	private final PrintPreviewModel model;
	private final PrintPreviewSettingsPanel settingsPanel;

	private final JButton printButton;
	private final JButton exportButton;
	private final JButton pageSetupButton;
	private final JButton previousButton;
	private final JButton nextButton;
	private final JButton zoomOutButton;
	private final JButton zoomInButton;
	private final JButton fitButton;
	private final JButton closeButton;
	private final JLabel pageLabel = new JLabel("Page – of –");
	private final JLabel zoomLabel = new JLabel("25%");
	private final JLabel statusLabel = new JLabel(" ");
	private final PreviewCanvas canvas = new PreviewCanvas();
	private final JScrollPane scroll;
	private final Map<String, BufferedImage> pageCache = new HashMap<>();

	private SwingWorker<PrintDocument, Void> worker;
	private boolean closed;

	public PrintPreviewDialog(final Window parent, final ScoreEditor editor, final ApplicationContext context,
			final long cursorTick) {
		this(parent, editor, context, cursorTick, null, null);
	}

	public PrintPreviewDialog(final Window parent, final ScoreEditor editor, final ApplicationContext context,
			final long cursorTick, final Runnable onPrint, final Runnable onExportPdf) {
		super(parent, "Print Preview", ModalityType.MODELESS);
		this.editor = editor;
		this.context = context;
		model = new PrintPreviewModel(editor.getScore(), context, cursorTick);

		printButton = new JButton("Print");
		printButton.setToolTipText("Print");
		printButton.addActionListener(e -> {
			if (onPrint != null) {
				onPrint.run();
			} else {
				printCurrent();
			}
		});
		exportButton = new JButton("Export PDF");
		exportButton.setToolTipText("Export PDF");
		exportButton.addActionListener(e -> {
			if (onExportPdf != null) {
				onExportPdf.run();
			} else {
				exportCurrentPdf();
			}
		});
		pageSetupButton = new JButton("Page Setup");
		pageSetupButton.addActionListener(e -> openPageSetup());
		previousButton = new JButton("Previous");
		previousButton.addActionListener(e -> selectPage(model.getSelectedPageIndex() - 1));
		nextButton = new JButton("Next");
		nextButton.addActionListener(e -> selectPage(model.getSelectedPageIndex() + 1));
		zoomOutButton = new JButton("−");
		zoomOutButton.addActionListener(e -> setZoom(model.getZoom() / 1.25));
		zoomInButton = new JButton("+");
		zoomInButton.addActionListener(e -> setZoom(model.getZoom() * 1.25));
		fitButton = new JButton("Fit");
		fitButton.addActionListener(e -> fitPage());
		closeButton = new JButton("Close");
		closeButton.addActionListener(e -> closeDialog());

		final JToolBar toolbar = new JToolBar();
		toolbar.setFloatable(false);
		toolbar.add(printButton);
		toolbar.add(exportButton);
		toolbar.add(pageSetupButton);
		toolbar.addSeparator();
		toolbar.add(previousButton);
		toolbar.add(pageLabel);
		toolbar.add(nextButton);
		toolbar.addSeparator();
		toolbar.add(zoomOutButton);
		toolbar.add(zoomLabel);
		toolbar.add(zoomInButton);
		toolbar.add(fitButton);

		settingsPanel = new PrintPreviewSettingsPanel(model, this::rebuild);

		final JPanel north = new JPanel(new BorderLayout());
		north.add(toolbar, BorderLayout.NORTH);
		north.add(settingsPanel, BorderLayout.SOUTH);

		scroll = new JScrollPane(canvas);
		scroll.setBackground(DESK);
		scroll.getViewport().setBackground(DESK);

		final JPanel bottom = new JPanel(new BorderLayout());
		bottom.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
		final JPanel closePanel = new JPanel();
		closePanel.add(closeButton);
		bottom.add(statusLabel, BorderLayout.CENTER);
		bottom.add(closePanel, BorderLayout.EAST);

		setLayout(new BorderLayout());
		add(north, BorderLayout.NORTH);
		add(scroll, BorderLayout.CENTER);
		add(bottom, BorderLayout.SOUTH);

		DialogSupport.bindEscapeToCancel(this, this::closeDialog);
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(final WindowEvent e) {
				closeDialog();
			}
		});
		updatePageControls();
		updateZoomLabel();
	}

	public void showDialog() {
		pack();
		setSize(new Dimension(900, 900));
		setLocationRelativeTo(getOwner());
		setVisible(true);
		rebuild();
	}

	public PrintPreviewModel getModel() {
		return model;
	}

	private void rebuild() {
		if (closed) {
			return;
		}
		if (worker != null) {
			worker.cancel(true);
			worker = null;
		}
		model.setCursorTick(editor.getCursorTick());
		model.clearDocument();
		pageCache.clear();
		canvas.setPageImage(null);
		statusLabel.setText("Paginating…");
		updatePageControls();
		final PrintSettings settings = model.getSettings();
		final PrintView view;
		try {
			view = model.buildView();
		} catch (final RuntimeException ex) {
			LOGGER.error("Could not build print preview view", ex);
			showError(ex);
			statusLabel.setText("Pagination failed");
			return;
		}
		worker = new SwingWorker<>() {
			@Override
			protected PrintDocument doInBackground() {
				return PrintDocumentPaginator.paginate(view, settings, () -> isCancelled());
			}

			@Override
			protected void done() {
				if (isCancelled() || closed) {
					return;
				}
				try {
					final PrintDocument document = get();
					if (document == null || isCancelled()) {
						return;
					}
					model.applyDocument(document);
					pageCache.clear();
					updatePageControls();
					renderCurrentPage();
					statusLabel.setText(getPageCount() == 0 ? "No pages" : "Ready");
				} catch (final CancellationException ignored) {
					// superseded by a newer rebuild
				} catch (final InterruptedException ex) {
					Thread.currentThread().interrupt();
				} catch (final ExecutionException ex) {
					LOGGER.error("Print preview pagination failed", ex.getCause());
					showError(ex.getCause());
					statusLabel.setText("Pagination failed");
				}
			}
		};
		worker.execute();
	}

	private int getPageCount() {
		return model.getPageCount();
	}

	private void selectPage(final int index) {
		model.setSelectedPageIndex(index);
		updatePageControls();
		renderCurrentPage();
	}

	private void updatePageControls() {
		final int count = getPageCount();
		final int selected = model.getSelectedPageIndex();
		if (count == 0) {
			pageLabel.setText("Page – of –");
		} else {
			pageLabel.setText("Page " + (selected + 1) + " of " + count);
		}
		previousButton.setEnabled(selected > 0);
		nextButton.setEnabled(selected >= 0 && selected < count - 1);
		final boolean ready = model.getDocument() != null && count > 0;
		printButton.setEnabled(ready);
		exportButton.setEnabled(ready);
	}

	private void updateZoomLabel() {
		zoomLabel.setText(Math.round(model.getZoom() * 100.0) + "%");
	}

	private void setZoom(final double zoom) {
		model.setZoom(zoom);
		updateZoomLabel();
		renderCurrentPage();
	}

	private void fitPage() {
		final PrintPage page = model.getSelectedPage();
		if (page == null) {
			return;
		}
		final JViewport viewport = scroll.getViewport();
		Dimension extent = viewport.getExtentSize();
		if (extent.width <= 20 || extent.height <= 20) {
			extent = scroll.getSize();
		}
		if (extent.width <= 20 || extent.height <= 20) {
			extent = new Dimension(760, 760);
		}
		final double scale = Math.min((extent.width - 24.0) / page.width(), (extent.height - 24.0) / page.height());
		setZoom(scale);
	}

	private void renderCurrentPage() {
		final PrintPage page = model.getSelectedPage();
		if (page == null) {
			canvas.setPageImage(null);
			return;
		}
		final double zoom = model.getZoom();
		final String key = model.getSelectedPageIndex() + "@" + zoom;
		BufferedImage image = pageCache.get(key);
		if (image == null) {
			final int width = Math.max(1, (int) Math.ceil(page.width() * zoom));
			final int height = Math.max(1, (int) Math.ceil(page.height() * zoom));
			image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
			final Graphics2D g2 = image.createGraphics();
			try {
				g2.setColor(Color.WHITE);
				g2.fillRect(0, 0, width, height);
				final PrintSettings settings = model.getSettings();
				final PrintablePageFormat.PageTransform transform = PrintablePageFormat.computePdfPageTransform(settings);
				final double screenScale = zoom * settings.getPrintDpi() / 72.0;
				g2.translate(transform.offsetX() * screenScale, transform.offsetY() * screenScale);
				g2.scale(zoom * transform.scale(), zoom * transform.scale());
				PageRenderer.paintPage(g2, page, settings);
			} finally {
				g2.dispose();
			}
			pageCache.put(key, image);
		}
		canvas.setPageImage(image);
	}

	private void printCurrent() {
		final PrintDocument document = model.getDocument();
		if (document == null || document.getPageCount() == 0) {
			JOptionPane.showMessageDialog(this, "The preview is not ready yet.", "Print",
					JOptionPane.INFORMATION_MESSAGE);
			return;
		}
		PrintJobRunner.printInteractive(this, document, model.getSettings(), editor.getName());
	}

	private void exportCurrentPdf() {
		final PrintDocument document = model.getDocument();
		if (document == null || document.getPageCount() == 0) {
			JOptionPane.showMessageDialog(this, "The preview is not ready yet.", "Export PDF",
					JOptionPane.INFORMATION_MESSAGE);
			return;
		}
		final Path target = PdfExportRunner.chooseTarget(this, editor.defaultPdfExportPath(),
				context.getCurrentDirectory());
		if (target == null) {
			return;
		}
		final SongInfo info = editor.getScore().getProperties().getSongInfo().copy();
		PdfExportRunner.exportDocumentAsync(this, document, model.getSettings(), info, target);
	}

	private void openPageSetup() {
		final UndoableEdit edit = editor.editPageSetup();
		if (edit != null) {
			model.reloadFrom(editor.getPageSetup());
			settingsPanel.load();
			model.setCursorTick(editor.getCursorTick());
			rebuild();
		}
	}

	private void closeDialog() {
		if (closed) {
			return;
		}
		closed = true;
		if (worker != null) {
			worker.cancel(true);
			worker = null;
		}
		try {
			model.applyToScore(editor);
		} catch (final RuntimeException ex) {
			LOGGER.error("Could not apply print page format", ex);
		}
		context.getOptions().setPrintPaperFormat(model.getPaperFormat());
		try {
			context.getOptions().save();
		} catch (final IOException ex) {
			LOGGER.warn("Could not save print options", ex);
		}
		dispose();
	}

	private void showError(final Throwable error) {
		JOptionPane.showMessageDialog(this, error == null ? "Unknown error" : error.getMessage(),
				"Print Preview", JOptionPane.ERROR_MESSAGE);
	}

	private static final class PreviewCanvas extends JComponent {
		private static final long serialVersionUID = 1L;
		private BufferedImage image;

		PreviewCanvas() {
			setPreferredSize(new Dimension(400, 300));
		}

		void setPageImage(final BufferedImage image) {
			this.image = image;
			if (image == null) {
				setPreferredSize(new Dimension(400, 300));
			} else {
				setPreferredSize(new Dimension(image.getWidth() + 24, image.getHeight() + 24));
			}
			revalidate();
			repaint();
		}

		@Override
		protected void paintComponent(final Graphics g) {
			super.paintComponent(g);
			final Graphics2D g2 = (Graphics2D) g.create();
			try {
				g2.setColor(DESK);
				g2.fillRect(0, 0, getWidth(), getHeight());
				if (image == null) {
					return;
				}
				final int x = Math.max(12, (getWidth() - image.getWidth()) / 2);
				final int y = Math.max(12, (getHeight() - image.getHeight()) / 2);
				g2.setColor(new Color(0, 0, 0, 60));
				g2.fillRect(x + 3, y + 3, image.getWidth(), image.getHeight());
				g2.drawImage(image, x, y, null);
			} finally {
				g2.dispose();
			}
		}
	}

}
