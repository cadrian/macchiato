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
package net.cadrian.macchiatogui.nwc.model;

import java.util.ArrayList;
import java.util.List;

public class Mpc extends VisibleElement {

	private MpcController controller = MpcController.TEMPO;
	private String rawController;
	private MpcStyle style = MpcStyle.LINEAR_SWEEP;
	private NoteDuration timeResolution = NoteDuration.EIGHTH;
	private int sweepResolution = 1;
	private final List<MpcPoint> points = new ArrayList<>();
	private TextPlacement placement = TextPlacement.AS_STAFF_SIGNATURE;

	public Mpc() {
		setVisibility(Visibility.NEVER);
		setWide(true);
		points.add(new MpcPoint(0, 64));
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitMpc(this);
	}

	public MpcController getController() {
		return controller;
	}

	public void setController(final MpcController controller) {
		this.controller = controller == null ? MpcController.TEMPO : controller;
		this.rawController = null;
	}

	public String getRawController() {
		return rawController;
	}

	public void setRawController(final String rawController) {
		this.rawController = rawController;
		this.controller = MpcController.of(rawController);
	}

	public String getControllerName() {
		return controller != null ? controller.getNwcValue() : rawController;
	}

	public String getShortCode() {
		return controller != null ? controller.getShortCode() : rawController;
	}

	public MpcStyle getStyle() {
		return style;
	}

	public void setStyle(final MpcStyle style) {
		this.style = style == null ? MpcStyle.LINEAR_SWEEP : style;
	}

	public NoteDuration getTimeResolution() {
		return timeResolution;
	}

	public void setTimeResolution(final NoteDuration timeResolution) {
		this.timeResolution = timeResolution == null ? NoteDuration.EIGHTH : timeResolution;
	}

	public int getSweepResolution() {
		return sweepResolution;
	}

	public void setSweepResolution(final int sweepResolution) {
		this.sweepResolution = Math.max(1, sweepResolution);
	}

	public List<MpcPoint> getPoints() {
		return points;
	}

	public void clearPoints() {
		points.clear();
	}

	public void addPoint(final MpcPoint point) {
		if (points.size() < 4) {
			points.add(point);
		}
	}

	public TextPlacement getPlacement() {
		return placement;
	}

	public void setPlacement(final TextPlacement placement) {
		this.placement = placement == null ? TextPlacement.AS_STAFF_SIGNATURE : placement;
	}

	@Override
	public String toString() {
		return "Mpc [controller=" + getControllerName() + ", style=" + style + ", timeResolution=" + timeResolution
				+ ", sweepResolution=" + sweepResolution + ", points=" + points + ", " + super.toString() + "]";
	}

}
