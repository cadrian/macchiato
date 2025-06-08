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
package net.cadrian.macchiato.gui.editor.constraint;

import java.util.List;

import net.cadrian.macchiato.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiato.gui.editor.element.PositionedMusicalItem;
import net.cadrian.macchiato.gui.editor.element.PositionedMusicalItemVisitor;
import net.cadrian.macchiato.gui.editor.element.RestItem;
import net.cadrian.macchiato.nwc.model.NoteDuration;

public class PositionedMusicalElementConstraintsSolver implements ConstraintsSolver<PositionedMusicalItem> {

	@FunctionalInterface
	public interface Setter<T> {
		void set(T item);
	}

	private final double stemUpX;
	private final double stemDownX;

	private final Setter<PositionedMusicalItem> auto;
	private final Setter<NoteDuration> durAuto;
	private final Setter<PositionedMusicalItem> up;
	private final Setter<NoteDuration> durUp;
	private final Setter<PositionedMusicalItem> down;
	private final Setter<NoteDuration> durDown;
	private final Setter<PositionedMusicalItem> rest;
	private final Setter<NoteDuration> durRest;

	public PositionedMusicalElementConstraintsSolver(final List<PositionedMusicalItem> items, final double zoom,
			final Setter<PositionedMusicalItem> up, final Setter<NoteDuration> durUp,
			final Setter<PositionedMusicalItem> down, final Setter<NoteDuration> durDown,
			final Setter<PositionedMusicalItem> rest, final Setter<NoteDuration> durRest) {
		this.up = up;
		this.durUp = durUp;
		this.down = down;
		this.durDown = durDown;
		this.rest = rest;
		this.durRest = durRest;

		final StemDirectionDetector detector = new StemDirectionDetector();
		for (final PositionedMusicalItem item : items) {
			item.accept(detector);
		}
		auto = detector.getAutoSetter(up, down);
		durAuto = detector.getDurAutoSetter(durUp, durDown);

		final StemDirectionDispatcher dispatcher = new StemDirectionDispatcher();
		for (final PositionedMusicalItem item : items) {
			item.accept(dispatcher);
		}

		stemUpX = items.get(0).getWidth(zoom);
		stemDownX = 0;
	}

	@Override
	public boolean solve() {
		// TODO
		return false;
	}

	public double getStemUpX() {
		return stemUpX;
	}

	public double getStemDownX() {
		return stemDownX;
	}

	private class StemDirectionDetector implements PositionedMusicalItemVisitor {

		private boolean auto = false;
		private double ymin = 1000;
		private double ymax = -1000;

		public Setter<PositionedMusicalItem> getAutoSetter(final Setter<PositionedMusicalItem> up,
				final Setter<PositionedMusicalItem> down) {
			if (!auto) {
				return null;
			}
			final double midy = (ymin + ymax) / 2;
			if (midy > 4) {
				return down;
			}
			return up;
		}

		public Setter<NoteDuration> getDurAutoSetter(final Setter<NoteDuration> durUp,
				final Setter<NoteDuration> durDown) {
			if (!auto) {
				return null;
			}
			final double midy = (ymin + ymax) / 2;
			if (midy > 4) {
				return durDown;
			}
			return durUp;
		}

		@Override
		public void visitNoteHeadItem(final NoteHeadItem noteHeadItem) {
			if (noteHeadItem.getStemDirection() != null) {
				switch (noteHeadItem.getStemDirection()) {
				case UP:
					return;
				case DOWN:
					return;
				case AUTO:
					// continue below
				}
			}
			auto = true;
			final double positionY = noteHeadItem.getPositionY();
			if (ymin > positionY) {
				ymin = positionY;
			}
			if (ymax < positionY) {
				ymax = positionY;
			}
		}

		@Override
		public void visitRestItem(final RestItem restItem) {
			// ignored
		}

	}

	private class StemDirectionDispatcher implements PositionedMusicalItemVisitor {

		@Override
		public void visitNoteHeadItem(final NoteHeadItem noteHeadItem) {
			if (noteHeadItem.getStemDirection() != null) {
				switch (noteHeadItem.getStemDirection()) {
				case UP:
					up.set(noteHeadItem);
					durUp.set(noteHeadItem.getNoteDuration().getDuration());
					return;
				case DOWN:
					down.set(noteHeadItem);
					durDown.set(noteHeadItem.getNoteDuration().getDuration());
					return;
				case AUTO:
					// continue below
				}
			}
			auto.set(noteHeadItem);
			durAuto.set(noteHeadItem.getNoteDuration().getDuration());
		}

		@Override
		public void visitRestItem(final RestItem restItem) {
			rest.set(restItem);
			durRest.set(restItem.getRestDuration().getDuration());
		}

	}

}
