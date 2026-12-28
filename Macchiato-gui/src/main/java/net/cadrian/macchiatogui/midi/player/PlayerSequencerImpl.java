package net.cadrian.macchiatogui.midi.player;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MetaMessage;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Sequence;
import javax.sound.midi.Sequencer;
import javax.sound.midi.ShortMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.midi.MidiDriver;
import net.cadrian.macchiatogui.midi.MidiOutputDevice;
import net.cadrian.macchiatogui.midi.MidiPortInfo;
import net.cadrian.macchiatogui.midi.player.ScorePlayer.Listener;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

class PlayerSequencerImpl implements Player {

	private static final Logger LOGGER = LoggerFactory.getLogger(PlayerSequencerImpl.class);

	static final int META_END_OF_TRACK = 0x2F;
	static final int META_UI_TRIGGER = 0x7F;

	private final Listener listener;
	private final List<MidiOutputDevice> midiDevices;
	private final MidiMessages messages;

	private final Sequencer master;
	private final List<Sequencer> slaves = new ArrayList<>();
	private final Map<MidiOutputDevice, Sequence> sequences = new HashMap<>();

	PlayerSequencerImpl(final ApplicationContext context, final Score score, final Listener listener)
			throws PlayerException {
		this.listener = listener;

		midiDevices = openMidiOutputDevices(context);
		if (midiDevices == null) {
			throw new PlayerException("No MIDI devices");
		}

		try {
			final MidiOutputDevice masterDevice = midiDevices.get(0);
			master = masterDevice.getSequencer();
			final Sequence masterSequence = new Sequence(Sequence.PPQ, (int) NoteDuration.Tick.QUARTER);
			masterSequence.createTrack();
			sequences.put(masterDevice, masterSequence);
			master.setSequence(masterSequence);
			for (int i = 1; i < midiDevices.size(); i++) {
				final MidiOutputDevice slaveDevice = midiDevices.get(i);
				final Sequencer slave = slaveDevice.getSequencer();
				slaves.add(slave);
				final Sequence slaveSequence = new Sequence(Sequence.PPQ, (int) NoteDuration.Tick.QUARTER);
				slaveSequence.createTrack();
				sequences.put(slaveDevice, slaveSequence);
				slave.setSequence(slaveSequence);
			}

			messages = new MidiMessages();
			final ScorePlayerVisitor player = new ScorePlayerVisitor(messages);
			final int staffCount = score.getStaffCount();
			for (int staffIndex = 0; staffIndex < staffCount; staffIndex++) {
				LOGGER.info("Adding events for staff {}", staffIndex);
				final Staff staff = score.getStaff(staffIndex);
				final StaffProperties staffProperties = staff.getProperties();
				final int deviceIndex = staffProperties.getDevice();
				if (deviceIndex < 0 || deviceIndex >= midiDevices.size()) {
					LOGGER.error("No device {} for staff {}", deviceIndex, staffIndex);
					throw new PlayerException("Missing device " + deviceIndex + " for staff " + staffIndex);
				}
				player.setChannel(staffProperties.getChannel());
				final MidiOutputDevice device = midiDevices.get(deviceIndex);
				player.setDevice(device);
				player.resetTimestamp();
				final DynamicAutomationPlanner.Plan plan = DynamicAutomationPlanner.plan(staff);
				player.setAutomation(plan.timeline(), plan.sampleTicks());
				sendProgramChange(messages, staff, staffProperties, device);
				final int elementCount = staff.getElementsCount();
				for (int elementIndex = 0; elementIndex < elementCount; elementIndex++) {
					final VisibleElement element = staff.getElement(elementIndex);
					element.accept(player);
				}
				player.finishStaff();
				player.finalizeTies();
			}

			final PlayerSequencerMessageVisitor v = new PlayerSequencerMessageVisitor(masterSequence, sequences);
			messages.accept(v);

			master.addMetaEventListener((final MetaMessage m) -> {
				switch (m.getType()) {
				case META_UI_TRIGGER:
					final long timestamp = ByteBuffer.wrap(m.getData()).getLong();
					listener.onEvent(timestamp);
					break;
				case META_END_OF_TRACK:
					listener.onFinished();
				}
			});

			master.setTickPosition(0);

		} catch (final InvalidMidiDataException | MidiUnavailableException e) {
			throw new PlayerException("MIDI error", e);
		}
	}

	private void sendProgramChange(final MidiMessages messages, final Staff staff,
			final StaffProperties staffProperties, final MidiOutputDevice device) throws PlayerException {
		final int channel = staffProperties.getChannel();
		final StaffInstrument staffInstrument = staff.getInstrument();
		try {
			if (staffInstrument.isSendBankSelect()) {
				// 1. Control Change #0 : Bank Select MSB
				messages.addShortMessage(device, 0, ShortMessage.CONTROL_CHANGE, channel, 0,
						staffInstrument.getBankMSB());

				// 2. Control Change #32 : Bank Select LSB
				messages.addShortMessage(device, 0, ShortMessage.CONTROL_CHANGE, channel, 32,
						staffInstrument.getBankLSB());
			}

			if (staffInstrument.isSendPatch()) {
				// 3. Program Change (must be last!)
				messages.addShortMessage(device, 0, ShortMessage.PROGRAM_CHANGE, channel, staffInstrument.getPatch(), 0);
			}
		} catch (final InvalidMidiDataException e) {
			throw new PlayerException("Could not change patch", e);

		}
	}

	public List<MidiOutputDevice> openMidiOutputDevices(final ApplicationContext context) throws PlayerException {
		final String[] usedDevices = context.getOptions().getCollection(ApplicationOptions.USED_MIDI_DEVICES);
		if (usedDevices == null) {
			throw new PlayerException("No configured MIDI device");
		}
		final List<MidiOutputDevice> midiDevices = new ArrayList<>(usedDevices.length);
		final MidiDriver midiDriver = context.getMidiDriver();
		final List<MidiPortInfo> outputPorts = midiDriver.listOutputPorts();
		for (final String device : usedDevices) {
			for (final MidiPortInfo info : outputPorts) {
				if (info.name().equalsIgnoreCase(device)) {
					try {
						midiDevices.add(midiDriver.openOutput(info));
					} catch (final MidiUnavailableException e) {
						throw new PlayerException("Device unavailable", e);
					}
					break;
				}
			}
		}
		return midiDevices;
	}

	@Override
	public void close() throws IOException {
		try {
			stop();
		} catch (final PlayerException e) {
			throw new IOException(e);
		}
	}

	@Override
	public void play() throws PlayerException {
		final long currentTick = master.getTickPosition();
		for (final Sequencer slave : slaves) {
			slave.setTickPosition(currentTick);
			slave.start();
		}
		master.start();
	}

	@Override
	public void pause() throws PlayerException {
		master.stop();
		for (final Sequencer slave : slaves) {
			slave.stop();
		}
	}

	@Override
	public void stop() throws PlayerException {
		pause();
		master.setTickPosition(0);
		listener.onFinished();
	}

}
