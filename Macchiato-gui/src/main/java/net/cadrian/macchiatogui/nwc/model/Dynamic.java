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

public class Dynamic extends VisibleElement {

	private DynamicStyle style;
	private Integer velocity;
	private Integer volume;

	public Dynamic() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitDynamic(this);
	}

	public DynamicStyle getStyle() {
		return style;
	}

	public void setStyle(final DynamicStyle style) {
		this.style = style;
	}

	public boolean isDefaultVelocity() {
		return velocity == null;
	}

	public boolean isVelocityOverridden() {
		return velocity != null;
	}

	public Integer getVelocityOverride() {
		return velocity;
	}

	public void setVelocityOverride(final Integer velocity) {
		this.velocity = velocity;
	}

	public int getVelocity() {
		return velocity == null ? style.velocity : velocity;
	}

	public void setVelocity(final int velocity) {
		this.velocity = velocity;
	}

	public boolean isVolumeOverridden() {
		return volume != null;
	}

	public Integer getVolumeOverride() {
		return volume;
	}

	public void setVolumeOverride(final Integer volume) {
		this.volume = volume;
	}

}
