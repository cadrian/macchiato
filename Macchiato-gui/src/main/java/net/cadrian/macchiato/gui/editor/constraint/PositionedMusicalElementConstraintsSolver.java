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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

	private double stemUpX;
	private double stemDownX;

	private final Setter<PositionedMusicalItem> auto;
	private final Setter<NoteDuration> durAuto;
	private final Setter<PositionedMusicalItem> up;
	private final Setter<NoteDuration> durUp;
	private final Setter<PositionedMusicalItem> down;
	private final Setter<NoteDuration> durDown;
	private final Setter<PositionedMusicalItem> rest;
	private final Setter<NoteDuration> durRest;

	private final double zoom;
	private final List<PositionedMusicalItem> items;
	private final Map<PositionedMusicalItem, ConstraintNode<PositionedMusicalItem>> nodes = new HashMap<>();

	public PositionedMusicalElementConstraintsSolver(final List<PositionedMusicalItem> items, final double zoom,
			final Setter<PositionedMusicalItem> up, final Setter<NoteDuration> durUp,
			final Setter<PositionedMusicalItem> down, final Setter<NoteDuration> durDown,
			final Setter<PositionedMusicalItem> rest, final Setter<NoteDuration> durRest) {
		this.items = items;
		this.zoom = zoom;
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

		for (final PositionedMusicalItem item : items) {
			final ConstraintNode<PositionedMusicalItem> node = new ConstraintNode<>(item);
			nodes.put(item, node);
			node.addConstraint(new PositionedMusicalElementConstraintAccidental(item, zoom));
		}

		stemUpX = items.get(0).getStemPositionX(zoom);
		stemDownX = items.get(0).getNotePositionX(zoom);
	}

	@Override
	public boolean solve() {
		boolean result = false;
		for (final ConstraintNode<PositionedMusicalItem> node : nodes.values()) {
			final boolean changed = node.solve();
			result |= changed;
		}
		if (result) {
			stemUpX = items.get(0).getStemPositionX(zoom);
			stemDownX = items.get(0).getNotePositionX(zoom);
		}
		return result;
	}

	public double getStemUpX() {
		return stemUpX;
	}

	public double getStemDownX() {
		return stemDownX;
	}

	private static class StemDirectionDetector implements PositionedMusicalItemVisitor {

		private boolean auto = false;
		private double ymin = 1000;
		private double ymax = -1000;

		public Setter<PositionedMusicalItem> getAutoSetter(final Setter<PositionedMusicalItem> up,
				final Setter<PositionedMusicalItem> down) {
			if (!auto) {
				return null;
			}
			final double midy = (ymin + ymax) / 2;
			if (midy >= 0) {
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
			if (midy >= 0) {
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
			if (noteHeadItem.getStemPosition() != null) {
				// Direction was already decided upstream (e.g. by a beam group's
				// shared stem direction) — nothing to auto-detect for this item.
				return;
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
					durUp.set(noteHeadItem.getItemDuration().getDuration());
					return;
				case DOWN:
					down.set(noteHeadItem);
					durDown.set(noteHeadItem.getItemDuration().getDuration());
					return;
				case AUTO:
					// continue below
				}
			}
			final NoteHeadItem.StemPosition stemPosition = noteHeadItem.getStemPosition();
			if (stemPosition != null) {
				// Direction was already decided upstream (e.g. by a beam group's
				// shared stem direction) — use it directly rather than re-deriving
				// from this single item's own position.
				switch (stemPosition) {
				case RIGHT:
					up.set(noteHeadItem);
					durUp.set(noteHeadItem.getItemDuration().getDuration());
					return;
				case LEFT:
					down.set(noteHeadItem);
					durDown.set(noteHeadItem.getItemDuration().getDuration());
					return;
				}
			}
			auto.set(noteHeadItem);
			durAuto.set(noteHeadItem.getItemDuration().getDuration());
		}

		@Override
		public void visitRestItem(final RestItem restItem) {
			rest.set(restItem);
			durRest.set(restItem.getItemDuration().getDuration());
		}

	}

}
