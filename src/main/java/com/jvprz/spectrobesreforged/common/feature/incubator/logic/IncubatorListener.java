package com.jvprz.spectrobesreforged.common.feature.incubator.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * What an awakening incubator hears: game vibrations and a nearby playing jukebox, or, in microphone mode, only
 * its owner's microphone. Everything here is runtime state except the microphone mode, which the incubator saves.
 */
public final class IncubatorListener {

    /** Signal source id shown in the menu while the owner's microphone drives the meter. */
    public static final int MICROPHONE_SOURCE = 4;
    private static final int JUKEBOX_RADIUS = 16;
    private static final int JUKEBOX_SEARCH_INTERVAL = 10;
    /** Minimum ticks between two accepted microphone readings. */
    private static final int MICROPHONE_MIN_INTERVAL = 3;
    /** A microphone reading older than this many ticks counts as silence. */
    private static final int MICROPHONE_TIMEOUT = 12;

    private final BlockPos pos;
    private final AwakeningSignal signal = new AwakeningSignal();
    private int source;
    private boolean microphoneMode;
    private int microphoneLevel;
    private long microphoneTick = Long.MIN_VALUE;
    @Nullable
    private BlockPos activeJukeboxPos;
    private int jukeboxSearchCooldown;

    public IncubatorListener(BlockPos pos) {
        this.pos = pos;
    }

    /** Where the sound heard last tick came from, for the menu. */
    public int source() {
        return source;
    }

    public boolean microphoneMode() {
        return microphoneMode;
    }

    /** Frequency heard this tick: game sounds and jukebox, or only the microphone in microphone mode. */
    public int hear(Level level) {
        if (microphoneMode) {
            source = MICROPHONE_SOURCE;
            return microphoneTick != Long.MIN_VALUE && level.getGameTime() - microphoneTick <= MICROPHONE_TIMEOUT
                ? microphoneLevel : 0;
        }
        updateActiveJukebox(level);
        int frequency = signal.tick(jukeboxFrequency(level));
        source = signal.source();
        return frequency;
    }

    public void enableMicrophone() {
        microphoneMode = true;
        source = MICROPHONE_SOURCE;
    }

    /** Takes a microphone reading if it is in microphone mode and not too soon after the last one. */
    public boolean receiveMicrophone(long now, int value) {
        if (!microphoneMode) return false;
        if (microphoneTick != Long.MIN_VALUE && now - microphoneTick < MICROPHONE_MIN_INTERVAL) return false;
        microphoneTick = now;
        microphoneLevel = Math.clamp(value, 0, IncubatorAcoustics.MAX_FREQUENCY);
        return true;
    }

    /** A game vibration of this frequency reached the incubator. */
    public void receiveImpulse(int frequency, long now) {
        signal.receive(frequency, now);
    }

    /** Forgets everything heard, and leaves microphone mode. */
    public void reset() {
        signal.reset();
        source = 0;
        microphoneMode = false;
        microphoneLevel = 0;
        microphoneTick = Long.MIN_VALUE;
        activeJukeboxPos = null;
        jukeboxSearchCooldown = 0;
    }

    /** After loading: nothing heard yet, in the saved microphone mode. */
    public void restore(boolean microphone) {
        reset();
        if (microphone) enableMicrophone();
    }

    private void updateActiveJukebox(Level level) {
        if (jukeboxSearchCooldown > 0) {
            jukeboxSearchCooldown--;
            return;
        }
        jukeboxSearchCooldown = JUKEBOX_SEARCH_INTERVAL;
        if (activeJukebox(level) == null) activeJukeboxPos = IncubatorMusic.findNearestPlayingJukebox(level, pos, JUKEBOX_RADIUS);
    }

    /** The remembered jukebox if it is still in range and playing; forgets it otherwise. */
    @Nullable
    private JukeboxBlockEntity activeJukebox(Level level) {
        if (activeJukeboxPos == null) return null;
        if (
            activeJukeboxPos.distSqr(pos) > JUKEBOX_RADIUS * JUKEBOX_RADIUS ||
            !(level.getBlockEntity(activeJukeboxPos) instanceof JukeboxBlockEntity jukebox) ||
            !jukebox.getSongPlayer().isPlaying()
        ) {
            activeJukeboxPos = null;
            return null;
        }
        return jukebox;
    }

    private int jukeboxFrequency(Level level) {
        var jukebox = activeJukebox(level);
        if (jukebox == null) return 0;
        return IncubatorMusic.frequency(
            jukebox.getSongPlayer().getTicksSinceSongStarted(),
            Math.sqrt(jukebox.getBlockPos().distSqr(pos)),
            JUKEBOX_RADIUS,
            IncubatorAcoustics.MAX_FREQUENCY
        );
    }
}
