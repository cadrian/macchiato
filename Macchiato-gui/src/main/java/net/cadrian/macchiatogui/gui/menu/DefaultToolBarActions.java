package net.cadrian.macchiatogui.gui.menu;

import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class DefaultToolBarActions implements ToolBarActions {

	private volatile boolean muteStaff;
	private volatile boolean viewerMode;
	private volatile boolean layeringMode;
	private volatile boolean slur;
	private volatile boolean tie;
	private volatile StemDirection stemDirection = StemDirection.AUTO;
	private volatile int dots;
	private volatile String itemColor;
	private volatile NoteheadShape noteheadShape = NoteheadShape.STANDARD;
	private volatile boolean staccato;
	private volatile boolean staccatissimo;
	private volatile boolean marcato;
	private volatile boolean tenuto;
	private volatile boolean accent;
	private volatile boolean grace;
	private volatile HairPin hairPin;

	@Override
	public void setMuteStaff(final boolean selected) {
		this.muteStaff = selected;
	}

	@Override
	public boolean isMuteStaff() {
		return muteStaff;
	}

	@Override
	public void setViewerMode(final boolean selected) {
		this.viewerMode = selected;
	}

	@Override
	public boolean isViewerMode() {
		return viewerMode;
	}

	@Override
	public void setLayeringMode(final boolean selected) {
		this.layeringMode = selected;
	}

	@Override
	public boolean isLayeringMode() {
		return layeringMode;
	}

	@Override
	public void setSlur(final boolean selected) {
		this.slur = selected;
	}

	@Override
	public boolean isSlur() {
		return slur;
	}

	@Override
	public void setTie(final boolean selected) {
		this.tie = selected;
	}

	@Override
	public boolean isTie() {
		return tie;
	}

	@Override
	public void setStemDirection(final StemDirection direction) {
		this.stemDirection = direction == null ? StemDirection.AUTO : direction;
	}

	@Override
	public StemDirection getStemDirection() {
		return stemDirection;
	}

	@Override
	public void setDots(final int dots) {
		this.dots = Math.max(0, Math.min(2, dots));
	}

	@Override
	public int getDots() {
		return dots;
	}

	@Override
	public NoteheadShape getNoteheadShape() {
		return noteheadShape;
	}

	@Override
	public void setNoteheadShape(final NoteheadShape shape) {
		this.noteheadShape = shape == null ? NoteheadShape.STANDARD : shape;
	}

	@Override
	public String getItemColor() {
		return itemColor;
	}

	@Override
	public void setItemColor(final String color) {
		this.itemColor = color;
	}

	@Override
	public void setStaccato(final boolean selected) {
		this.staccato = selected;
	}

	@Override
	public boolean isStaccato() {
		return staccato;
	}

	@Override
	public void setStaccatissimo(final boolean selected) {
		this.staccatissimo = selected;
	}

	@Override
	public boolean isStaccatissimo() {
		return staccatissimo;
	}

	@Override
	public void setMarcato(final boolean selected) {
		this.marcato = selected;
	}

	@Override
	public boolean isMarcato() {
		return marcato;
	}

	@Override
	public void setTenuto(final boolean selected) {
		this.tenuto = selected;
	}

	@Override
	public boolean isTenuto() {
		return tenuto;
	}

	@Override
	public void setAccent(final boolean selected) {
		this.accent = selected;
	}

	@Override
	public boolean isAccent() {
		return accent;
	}

	@Override
	public void setGrace(final boolean selected) {
		this.grace = selected;
	}

	@Override
	public boolean isGrace() {
		return grace;
	}

	@Override
	public void setHairPin(final HairPin hairPin) {
		this.hairPin = hairPin;
	}

	@Override
	public HairPin getHairPin() {
		return hairPin;
	}

	@Override
	public void refresh() {
	}

}
