package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Set;

/**
 * One Spectrobe attack, read from {@code data/<namespace>/attacks/<name>.json}. It names the kind of movement it uses
 * ({@link #move}) and tunes it with numbers, sounds and particles, so a species only points at its attacks by name.
 * The same record travels to the client (sizes and animations) inside the game data snapshot.
 *
 * <p>Ticks count from 1, the first tick of the attack. Unused blocks may be left out.
 */
public record AttackDefinition(
    /** {@code dash}, {@code bite}, {@code sweep}, {@code strike} or {@code wave}. */
    String move,
    /** How close to its target the Spectrobe must be to start it, in blocks. */
    double reach,
    /** How long the attack lasts, in ticks. */
    int ticks,
    /** Animation clip played during the attack. */
    String animation,
    /** Tick its animation ends on; the attack itself may keep going (waves still travelling). */
    @SerializedName("animation_end") int animationEnd,
    /** Looping clip while it charges up this ability, or null to keep its usual stance. */
    @SerializedName("charge_animation") String chargeAnimation,
    /** Multiplier on the fighter's power for every hit of this attack. */
    Float power,
    /** Its own cry as it starts, pitched; null for none. */
    Cry cry,
    /** Sounds played on given ticks. */
    List<Sound> sounds,
    /** Particles played on given ticks. */
    List<Burst> bursts,
    /** Sparks gathering toward a point (and an aiming line) before it strikes. */
    Windup windup,
    /** Particles on every Krawl it hits. */
    @SerializedName("on_hit") List<Burst> onHit,
    Dash dash,
    Bite bite,
    Area sweep,
    Area strike,
    Wave wave
) {
    public static final Set<String> MOVES = Set.of("dash", "bite", "sweep", "strike", "wave");

    public AttackDefinition {
        if (move == null || !MOVES.contains(move)) throw new IllegalArgumentException("Unknown move: " + move);
        if (!(reach > 0 && reach <= 32) || ticks < 1 || ticks > 400) throw new IllegalArgumentException("Invalid reach or ticks");
        animation = clip(animation == null ? "attack" : animation);
        chargeAnimation = chargeAnimation == null ? null : clip(chargeAnimation);
        animationEnd = animationEnd <= 0 ? ticks : Math.min(animationEnd, ticks);
        power = power == null ? 1F : power;
        if (!(power >= 0 && power <= 20)) throw new IllegalArgumentException("Invalid power");
        sounds = sounds == null ? List.of() : List.copyOf(sounds);
        bursts = bursts == null ? List.of() : List.copyOf(bursts);
        onHit = onHit == null ? List.of() : List.copyOf(onHit);
        boolean ready = switch (move) {
            case "dash" -> dash != null;
            case "bite" -> bite != null;
            case "sweep" -> sweep != null;
            case "strike" -> strike != null;
            default -> wave != null;
        };
        if (!ready) throw new IllegalArgumentException("Move '" + move + "' needs its own block");
    }

    private static String clip(String name) {
        if (!name.matches("[a-z0-9_.]{1,64}")) throw new IllegalArgumentException("Invalid animation: " + name);
        return name;
    }

    /** Every sound this attack plays, so loading can check they exist. */
    public List<Sound> allSounds() {
        var all = new java.util.ArrayList<>(sounds);
        if (dash != null) for (var s : new Sound[] { dash.sound, dash.windowSound, dash.endSound }) if (s != null) all.add(s);
        if (bite != null && bite.sound != null) all.add(bite.sound);
        if (wave != null && wave.sound != null) all.add(wave.sound);
        return all;
    }

    /** Every particle burst, so loading can check the particle names. */
    public List<Burst> allBursts() {
        var all = new java.util.ArrayList<>(bursts);
        all.addAll(onHit);
        if (dash != null) for (var list : List.of(dash.release, dash.windowBursts, dash.trail, dash.end)) all.addAll(list);
        if (bite != null) {
            all.addAll(bite.trail);
            all.addAll(bite.bursts);
        }
        return all;
    }

    public record Cry(int tick, float pitch) {
        public Cry {
            tick = Math.max(1, tick);
        }
    }

    /**
     * A sound by its sfx name ({@code spectrobe.swing}). Inside a dash or a wave, {@code volume_step} and
     * {@code pitch_step} grow it with the step of the dash or the number of the wave.
     */
    public record Sound(
        int tick,
        String sound,
        Float volume,
        Float pitch,
        @SerializedName("volume_step") float volumeStep,
        @SerializedName("pitch_step") float pitchStep
    ) {
        public Sound {
            if (sound == null || sound.isBlank()) throw new IllegalArgumentException("Missing sound name");
            volume = volume == null ? 1F : volume;
            pitch = pitch == null ? 1F : pitch;
        }

        public float volume(int step) {
            return volume + volumeStep * step;
        }

        public float pitch(int step) {
            return pitch + pitchStep * step;
        }
    }

    /**
     * Particles sent at once. {@code at} is {@code self} (the Spectrobe's feet), {@code origin} (where the attack
     * started) or {@code target} (the Krawl hit, at 60% of its height); {@code forward} and {@code up} move it from
     * there. The particle {@code block} uses the block under the Spectrobe. On its own a burst plays on {@code tick},
     * or every {@code every} ticks from {@code from} to {@code to}; {@code shrink} narrows its spread as ticks pass.
     */
    public record Burst(
        String particle,
        int count,
        double[] spread,
        double speed,
        String at,
        double forward,
        double up,
        int tick,
        int from,
        int to,
        int every,
        float shrink
    ) {
        public Burst {
            if (particle == null || particle.isBlank()) throw new IllegalArgumentException("Missing particle");
            count = Math.max(1, count);
            spread = spread == null ? new double[3] : spread;
            if (spread.length != 3) throw new IllegalArgumentException("Spread needs three numbers");
            at = at == null ? "self" : at;
            if (!Set.of("self", "origin", "target").contains(at)) throw new IllegalArgumentException("Unknown anchor: " + at);
            every = Math.max(1, every);
        }

        /** Whether it plays on this tick of the attack. */
        public boolean on(int frame) {
            if (tick > 0) return frame == tick;
            return from > 0 && frame >= from && frame <= to && (frame - from) % every == 0;
        }
    }

    /**
     * Sparks spinning in toward a point in front of it, every {@code every} ticks before {@code until}, tightening as
     * they go; with {@code aim_every} a line also runs from that point toward the attack's reach.
     */
    public record Windup(
        int until,
        int every,
        String particle,
        double forward,
        double up,
        @SerializedName("aim_every") int aimEvery
    ) {
        public Windup {
            if (until < 2 || particle == null) throw new IllegalArgumentException("Invalid windup");
            every = Math.max(1, every);
        }
    }

    /**
     * It rushes forward for {@code steps} ticks from tick {@code from}, hitting each Krawl in its path once; with
     * {@code window} it may hit them again every that many steps (a spin). Stops at walls and ledges.
     */
    public record Dash(
        int from,
        int steps,
        double speed,
        int window,
        Sound sound,
        @SerializedName("window_sound") Sound windowSound,
        @SerializedName("end_sound") Sound endSound,
        List<Burst> release,
        @SerializedName("window_bursts") List<Burst> windowBursts,
        List<Burst> trail,
        List<Burst> end
    ) {
        public Dash {
            if (from < 1 || steps < 1 || !(speed > 0 && speed <= 2)) throw new IllegalArgumentException("Invalid dash");
            release = release == null ? List.of() : List.copyOf(release);
            windowBursts = windowBursts == null ? List.of() : List.copyOf(windowBursts);
            trail = trail == null ? List.of() : List.copyOf(trail);
            end = end == null ? List.of() : List.copyOf(end);
        }
    }

    /**
     * It lunges from tick {@code from} to {@code to} (stopping once a Krawl is in its jaws' reach), then on
     * {@code tick} its jaws shut on everything up to {@code range} blocks in front of it, {@code width} to each side.
     */
    public record Bite(
        int from,
        int to,
        double speed,
        int tick,
        double range,
        double width,
        Sound sound,
        List<Burst> trail,
        List<Burst> bursts
    ) {
        public Bite {
            if (tick < 1 || !(range > 0 && range <= 8)) throw new IllegalArgumentException("Invalid bite");
            trail = trail == null ? List.of() : List.copyOf(trail);
            bursts = bursts == null ? List.of() : List.copyOf(bursts);
        }
    }

    /**
     * One hit on {@code tick} to every Krawl within {@code radius}: all around it for a sweep, in front of it for a
     * strike. {@code ring} draws a shock ring at that radius.
     */
    public record Area(int tick, double radius, boolean ring) {
        public Area {
            if (tick < 1 || !(radius > 0 && radius <= 16)) throw new IllegalArgumentException("Invalid area");
        }
    }

    /**
     * {@code count} shock waves, one every {@code interval} ticks from tick {@code from}, each travelling
     * {@code steps} blocks along the ground. A wave hits what is within {@code depth} blocks of its front,
     * {@code width} to each side and {@code height} up or down.
     */
    public record Wave(
        int from,
        int count,
        int interval,
        int steps,
        double width,
        double depth,
        double height,
        Sound sound
    ) {
        public Wave {
            if (from < 1 || count < 1 || interval < 1 || steps < 1 || steps > interval) throw new IllegalArgumentException("Invalid wave");
        }

        /** Which wave (from 0) travels on this tick, or -1 between waves and outside them. */
        public int index(int frame) {
            return step(frame) < 0 ? -1 : (frame - from) / interval;
        }

        /** How far (from 0) the current wave has travelled on this tick, or -1 when none is travelling. */
        public int step(int frame) {
            if (frame < from || (frame - from) / interval >= count) return -1;
            int step = (frame - from) % interval;
            return step < steps ? step : -1;
        }
    }
}
