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
package net.cadrian.macchiatogui.gui.options;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigInteger;
import java.util.Vector;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.EmptyBorder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.gui.main.ThemeColor;

class ColorOptionsPanel extends AbstractOptionsPanel {

	private static final long serialVersionUID = 3451424657963937480L;

	private static final Logger LOGGER = LoggerFactory.getLogger(ColorOptionsPanel.class);

	// A simple data model holder for our properties
	public record ColorProperty(ThemeColor themeColor, Color color) {
		@Override
		public String toString() {
			return themeColor.getNwcName();
		}
	}

	ColorOptionsPanel(final ApplicationContext context) {
		super(context);

		// Use GridBagLayout for rock-solid explicit structural resizing
		setLayout(new GridBagLayout());
		setBorder(new EmptyBorder(12, 12, 12, 12)); // Generous outer padding

		// --- LEFT SIDE COMPONENTS ---

		final JPanel leftPanel = new JPanel(new BorderLayout(0, 8));

		// 1. Title
		final JLabel titleLabel = new JLabel("List of Color Items:");
		leftPanel.add(titleLabel, BorderLayout.NORTH);

		// 2. Data & JList
		final Vector<ColorProperty> data = new Vector<>();
		for (final ThemeColor themeColor : ThemeColor.values()) {
			data.add(new ColorProperty(themeColor, themeColor.getColor()));
		}

		final JList<ColorProperty> propertyList = new JList<>(data);
		propertyList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		propertyList.setCellRenderer(new ColorPropertyCellRenderer());

		// Ensure standard list cell height behaves cleanly
		propertyList.setFixedCellHeight(28);

		// 3. ScrollPane configuration (Strictly Vertical)
		final JScrollPane scrollPane = new JScrollPane(propertyList, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		leftPanel.add(scrollPane, BorderLayout.CENTER);

		// --- RIGHT SIDE COMPONENTS (Action Buttons) ---

		// A vertical box layout keeps them stacked at their natural height
		final JPanel rightPanel = new JPanel();
		rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));

		final JButton changeButton = new JButton("Change…");
		final JButton restoreButton = new JButton("Restore Defaults");

		// Align them cleanly to the left edge of the right-hand column zone
		changeButton.setAlignmentX(Component.LEFT_ALIGNMENT);
		restoreButton.setAlignmentX(Component.LEFT_ALIGNMENT);

		// Add an action listener to the Change button
		changeButton.addActionListener(e -> {
			// 1. Get the currently selected row item index
			final int selectedIndex = propertyList.getSelectedIndex();
			if (selectedIndex == -1) {
				// Safe protection: If nothing is selected, just ignore
				return;
			}

			// 2. Fetch the current data item
			final ColorProperty selectedProperty = data.get(selectedIndex);

			// 3. Launch FlatLaf's customized JColorChooser modal dialog
			// Parameters: parent, title, initial selected color
			final Color chosenColor = JColorChooser.showDialog(this,
					"Select Color for " + selectedProperty.themeColor().getNwcName(), selectedProperty.color());

			// 4. Update the item data map and force the list UI layout to redraw
			if (chosenColor != null) {
				// Replace the item with the updated color snapshot
				data.set(selectedIndex, new ColorProperty(selectedProperty.themeColor(), chosenColor));

				// Notify the JList underlying model framework to repaint that cell row
				propertyList.setListData(data);
				propertyList.setSelectedIndex(selectedIndex); // Restore active focus

				// Prepare save
				addOptionSaver((final ApplicationOptions options) -> {
					LOGGER.debug("Saving color change for {} to {}", selectedProperty.themeColor().getNwcName(),
							chosenColor);
					options.set(selectedProperty.themeColor().getPropertyName(),
							Integer.toHexString(chosenColor.getRGB()));
					selectedProperty.themeColor().setColor(chosenColor);
				});
			}
		});

		restoreButton.addActionListener(ev -> {
			final JDialog confirmDialog = new JOptionPane(
					"Are you sure you want to restore all themeColor to their default values?",
					JOptionPane.QUESTION_MESSAGE, JOptionPane.YES_NO_OPTION)
					.createDialog(this, "Confirm Restore Defaults");
			confirmDialog.setVisible(true);
			final Object selectedValue = ((JOptionPane) confirmDialog.getContentPane().getComponent(0)).getValue();
			if (selectedValue == null || !selectedValue.equals(JOptionPane.YES_OPTION)) {
				return; // User canceled the restore action
			}

			for (int i = 0; i < data.size(); i++) {
				final ColorProperty property = data.get(i);
				final Color defaultColor = property.themeColor().getDefaultColor();
				data.set(i, new ColorProperty(property.themeColor(), defaultColor));
				property.themeColor().setColor(defaultColor);
			}

			// Prepare save
			addOptionSaver((final ApplicationOptions options) -> {
				LOGGER.debug("Restoring all themeColor to their default values");
				for (final ThemeColor themeColor : ThemeColor.values()) {
					options.set(themeColor.getPropertyName(), null);
				}
			});
		});

		// Standardize spacing between buttons using FlatLaf metrics guidelines
		rightPanel.add(changeButton);
		rightPanel.add(Box.createVerticalStrut(6));
		rightPanel.add(restoreButton);

		// --- GRIDBAG CONNECTIONS ---
		final GridBagConstraints gbc = new GridBagConstraints();

		// Attach the left panel (takes up all available extra horizontal & vertical
		// real estate)
		gbc.gridx = 0;
		gbc.gridy = 0;
		gbc.weightx = 1.0;
		gbc.weighty = 1.0;
		gbc.fill = GridBagConstraints.BOTH;
		gbc.insets = new Insets(0, 0, 0, 12); // Right margin spacing before buttons
		add(leftPanel, gbc);

		// Attach the right panel (pinned to top right, horizontal width strictly
		// bounded to button size)
		gbc.gridx = 1;
		gbc.gridy = 0;
		gbc.weightx = 0.0;
		gbc.weighty = 0.0;
		gbc.fill = GridBagConstraints.NONE;
		gbc.anchor = GridBagConstraints.NORTHWEST;
		gbc.insets = new Insets(titleLabel.getPreferredSize().height + 8, 0, 0, 0); // Push down to match scroll pane
																					// line top
		add(rightPanel, gbc);
	}

	@Override
	protected void loadOptions(final ApplicationOptions options) {
		for (final ThemeColor themeColor : ThemeColor.values()) {
			final String name = themeColor.getPropertyName();
			final String prop = options.get(name);
			if (prop != null) {
				final BigInteger c = new BigInteger("00" + prop, 16);
				final byte[] ba = c.toByteArray();
				final int a = ba[0] & 0x000000ff;
				final int r = ba[1] & 0x000000ff;
				final int g = ba[2] & 0x000000ff;
				final int b = ba[3] & 0x000000ff;
				LOGGER.debug("color {}: r={} g={} b={} a={}", name, r, g, b, a);
				themeColor.setColor(new Color(r, g, b, a));
			}
		}
	}

	/**
	 * Inner custom cell renderer to show property name and its actual color block
	 * side-by-side.
	 */
	private static class ColorPropertyCellRenderer extends DefaultListCellRenderer {
		private static final long serialVersionUID = 3307831450610479212L;
		private final JPanel panel = new JPanel(new BorderLayout(8, 0));
		private final JLabel nameLabel = new JLabel();
		private final JPanel colorIndicator = new JPanel();

		public ColorPropertyCellRenderer() {
			panel.setBorder(new EmptyBorder(2, 6, 2, 6));

			// Fixed sizing constraint for the inline visual color swatch block
			colorIndicator.setPreferredSize(new Dimension(16, 16));
			colorIndicator.setMinimumSize(new Dimension(16, 16));

			panel.add(colorIndicator, BorderLayout.WEST);
			panel.add(nameLabel, BorderLayout.CENTER);
		}

		@Override
		public Component getListCellRendererComponent(final JList<?> list, final Object value, final int index,
				final boolean isSelected, final boolean cellHasFocus) {
			if (value instanceof final ColorProperty item) {
				nameLabel.setText(item.themeColor().getNwcName());
				colorIndicator.setBackground(item.color());

				// Track standard look-and-feel highlight logic selections smoothly
				if (isSelected) {
					panel.setBackground(list.getSelectionBackground());
					nameLabel.setForeground(list.getSelectionForeground());
				} else {
					panel.setBackground(list.getBackground());
					nameLabel.setForeground(list.getForeground());
				}

				// Force color swatch border definition line for clear visual separation
				colorIndicator.setBorder(
						BorderFactory.createLineBorder(isSelected ? list.getSelectionForeground() : Color.GRAY, 1));
			}
			return panel;
		}
	}

}
