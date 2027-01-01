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
package net.cadrian.macchiatogui.gui.editor.constraint;

import java.util.ArrayList;
import java.util.List;

import net.cadrian.macchiatogui.gui.editor.element.ChordLayout;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalItem;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalItemVisitor;
import net.cadrian.macchiatogui.gui.editor.element.RestItem;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

/**
 * Deterministic, compute-only layout of a positioned musical element's items:
 * stem side dispatch, notehead/accidental columns via {@link ChordLayout}, and
 * rest assignment. All work happens in the constructor; there is no iterative
 * solve pass.
 */
public class PositionedMusicalElementConstraintsSolver {

	@FunctionalInterface
	public interface Setter<T> {
		void set(T item);
	}

	public record Config(List<PositionedMusicalItem> items, double zoom, float extraNoteSpace,
			float extraAccidentalSpace) {

		public Config(final List<PositionedMusicalItem> items, final double zoom, final float extraNoteSpace) {
			this(items, zoom, extraNoteSpace, 0f);
		}
	}

	public record SideSinks(Setter<PositionedMusicalItem> items, Setter<NoteDuration> durations) {

		public static final SideSinks NOOP = new SideSinks(item -> {
		}, duration -> {
		});
	}

	public record Sinks(SideSinks up, SideSinks down, SideSinks rest) {

		public static final Sinks NOOP = new Sinks(SideSinks.NOOP, SideSinks.NOOP, SideSinks.NOOP);
	}

	private final double stemUpX;
	private final double stemDownX;
	private final double extraNoteSpace;

	private final Setter<PositionedMusicalItem> auto;
	private final Setter<NoteDuration> durAuto;
	private final Setter<PositionedMusicalItem> up;
	private final Setter<NoteDuration> durUp;
	private final Setter<PositionedMusicalItem> down;
	private final Setter<NoteDuration> durDown;
	private final Setter<PositionedMusicalItem> rest;
	private final Setter<NoteDuration> durRest;

	private final List<NoteHeadItem> upNotes = new ArrayList<>();
	private final List<NoteHeadItem> downNotes = new ArrayList<>();

	public PositionedMusicalElementConstraintsSolver(final Config config, final Sinks sinks) {
		final List<PositionedMusicalItem> items = config.items();
		final double zoom = config.zoom();
		final float extraNoteSpace = config.extraNoteSpace();
		final float extraAccidentalSpace = config.extraAccidentalSpace();
		final Setter<PositionedMusicalItem> up = sinks.up().items();
		final Setter<NoteDuration> durUp = sinks.up().durations();
		final Setter<PositionedMusicalItem> down = sinks.down().items();
		final Setter<NoteDuration> durDown = sinks.down().durations();
		final Setter<PositionedMusicalItem> rest = sinks.rest().items();
		final Setter<NoteDuration> durRest = sinks.rest().durations();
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

		// Deterministic chord layout replaces the per-item accidental constraint.
		// Collect noteheads per side based on the StemPosition the dispatcher used
		// (RIGHT = up, LEFT = down). For WHOLE notes (StemPosition null), fall back
		// to the auto-detected direction; if none, default to the up side.
		for (final PositionedMusicalItem item : items) {
			if (item instanceof final NoteHeadItem nhi) {
				if (nhi.getStemPosition() == NoteHeadItem.StemPosition.RIGHT) {
					upNotes.add(nhi);
				} else if (nhi.getStemPosition() == NoteHeadItem.StemPosition.LEFT) {
					downNotes.add(nhi);
				} else if (auto == up) {
					upNotes.add(nhi);
				} else if (auto == down) {
					downNotes.add(nhi);
				} else {
					// WHOLE note with no stem — still needs notehead placement.
					upNotes.add(nhi);
				}
			}
		}

		final double noteheadWidth = noteheadWidthOf(items, zoom);
		final double extraAccidentalPixels = extraAccidentalSpace * noteheadWidth;
		final ChordLayout upLayout = new ChordLayout(upNotes, noteheadWidth, zoom, true, extraAccidentalPixels);
		stemUpX = upLayout.getStemX();
		final ChordLayout downLayout = new ChordLayout(downNotes, noteheadWidth, zoom, false,
				extraAccidentalPixels);
		double downStemX = downLayout.getStemX();
		if (hasCrossSideCollision() && !upNotes.isEmpty() && !downNotes.isEmpty()) {
			for (final NoteHeadItem item : downNotes) {
				item.setPosition(item.getPositionX() - noteheadWidth);
				if (item.hasAccidental()) {
					item.setAccidentalOffset(item.getAccidentalOffset() - noteheadWidth);
				}
			}
			downStemX -= noteheadWidth;
		}
		stemDownX = downStemX;
		this.extraNoteSpace = extraNoteSpace * noteheadWidth
				- Math.max(upLayout.getSideAccSpace(), downLayout.getSideAccSpace());
	}

	private boolean hasCrossSideCollision() {
		for (final NoteHeadItem up : upNotes) {
			for (final NoteHeadItem down : downNotes) {
				if (Math.abs(up.getPositionY() - down.getPositionY()) <= 1) {
					return true;
				}
			}
		}
		return false;
	}

	private static double noteheadWidthOf(final List<PositionedMusicalItem> items, final double zoom) {
		for (final PositionedMusicalItem item : items) {
			if (item instanceof final NoteHeadItem nhi) {
				return nhi.getReferenceNoteheadWidth(zoom);
			}
		}
		return 0;
	}

	public double getStemUpX() {
		return stemUpX;
	}

	public double getStemDownX() {
		return stemDownX;
	}

	public double getExtraNoteSpace() {
		return extraNoteSpace;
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
