package com.jvprz.spectrobesreforged.client.feature.scanner;

import com.jvprz.spectrobesreforged.client.render.SpectrobeRangeRenderer;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.content.block.FossilOreBlock;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import com.jvprz.spectrobesreforged.common.feature.scanner.ScanTargets;
import com.jvprz.spectrobesreforged.common.registry.ModEffects;
import com.jvprz.spectrobesreforged.common.registry.ModParticles;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * What a companion's scanner has found: the fossils and minerals under its range, the ping when a wave reaches one,
 * and the glowing marker left on the ground above it for a few seconds. Client only, one entry per companion.
 */
public final class FossilHints {

    private static final int SCAN_DEPTH = 64;
    private static final int MAX_POSITIONS = 12;
    private static final int TRIGGER_COOLDOWN_TICKS = 100;
    private static final int HINT_HOLD_TICKS = 90;

    private static final Vector3f FOSSIL_COLOR = new Vector3f(1.0f, 0.55f, 0.1f);
    private static final Vector3f MINERAL_COLOR = new Vector3f(0.45f, 0.85f, 1.0f);
    private static final Vector3f SPARK_CORE_COLOR = new Vector3f(1F, .97F, .88F);
    private static final Vector3f CORONA_COLOR = new Vector3f(1.0f, 0.32f, 0.12f),
        AURORA_COLOR = new Vector3f(0.35f, 1.0f, 0.42f),
        FLASH_COLOR = new Vector3f(0.2f, 0.6f, 1.0f);

    private enum Target {
        FOSSIL,
        MINERAL,
    }

    private static final Map<UUID, FossilScan> SCANS = new HashMap<>();
    /** Per companion, what its last scan found, highest first. */
    private static final Map<UUID, List<BlockPos>> FOUND = new HashMap<>();
    private static final Map<UUID, Map<BlockPos, Integer>> LAST_TRIGGER_TICK = new HashMap<>();
    /** Per companion, the markers showing and the ticks each has left. */
    private static final Map<UUID, Map<BlockPos, Integer>> ACTIVE = new HashMap<>();
    private static final Map<UUID, Integer> LAST_COUNTDOWN_TICK = new HashMap<>();

    private FossilHints() {}

    public static void clear() {
        SCANS.clear();
        FOUND.clear();
        LAST_TRIGGER_TICK.clear();
        ACTIVE.clear();
        LAST_COUNTDOWN_TICK.clear();
    }

    /** Forgets the companions that stopped scanning. */
    public static void retain(Set<UUID> scanning) {
        SCANS.keySet().retainAll(scanning);
        FOUND.keySet().retainAll(scanning);
        LAST_TRIGGER_TICK.keySet().retainAll(scanning);
        ACTIVE.keySet().retainAll(scanning);
        LAST_COUNTDOWN_TICK.keySet().retainAll(scanning);
    }

    /** One tick off every marker this companion shows (once per companion tick). */
    public static void countDown(SpectrobeEntity spectrobe) {
        UUID uuid = spectrobe.getUUID();
        int tick = spectrobe.tickCount;
        Integer lastTick = LAST_COUNTDOWN_TICK.put(uuid, tick);
        if (lastTick != null && lastTick == tick) return;
        var active = ACTIVE.get(uuid);
        if (active == null || active.isEmpty()) return;
        var it = active.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            int ticks = entry.getValue() - 1;
            if (ticks <= 0) it.remove();
            else entry.setValue(ticks);
        }
    }

    /**
     * Advances this companion's scan and lights up what the current waves reach.
     *
     * @param cycleAge ticks into the scan cycle
     * @return whether it has found anything
     */
    public static boolean update(ClientLevel level, SpectrobeEntity spectrobe, double radius, float cycleAge) {
        refresh(level, spectrobe, radius);
        var found = FOUND.get(spectrobe.getUUID());
        sweep(level, spectrobe, radius, cycleAge);
        return found != null && !found.isEmpty();
    }

    private static void refresh(ClientLevel level, SpectrobeEntity spectrobe, double radius) {
        UUID uuid = spectrobe.getUUID();
        var scan = SCANS.computeIfAbsent(uuid, id -> new FossilScan());
        if (!scan.tick(level, spectrobe.blockPosition(), radius, SCAN_DEPTH, MAX_POSITIONS)) return;
        var targets = new ArrayList<BlockPos>();
        for (BlockPos pos : scan.results()) if (target(level.getBlockState(pos)) != null) targets.add(pos);
        boolean firstResult = !FOUND.containsKey(uuid);
        // Sorted once per scan result (highest first) instead of on every tick of the sweep.
        targets.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY).reversed());
        FOUND.put(uuid, targets);
        if (firstResult && targets.isEmpty()) level.playLocalSound(
            spectrobe.getX(), spectrobe.getY(), spectrobe.getZ(),
            ModSounds.SCANNER_EMPTY.get(), SoundSource.PLAYERS, .24F, 1F, false
        );
        var hints = ACTIVE.get(uuid);
        if (hints != null) hints.keySet().retainAll(new HashSet<>(targets));
        var cooldowns = LAST_TRIGGER_TICK.get(uuid);
        if (cooldowns != null) cooldowns
            .entrySet()
            .removeIf(entry -> spectrobe.tickCount - entry.getValue() >= TRIGGER_COOLDOWN_TICKS);
    }

    private static Target target(BlockState state) {
        var kind = ScanTargets.kind(state);
        return kind == null ? null : kind == ScanTargets.Kind.FOSSIL ? Target.FOSSIL : Target.MINERAL;
    }

    /** Pings and marks each target a wave front is passing over right now. */
    private static void sweep(ClientLevel level, SpectrobeEntity companion, double scanRadius, float cycleAge) {
        var targets = FOUND.get(companion.getUUID());
        if (targets == null) return;
        var cooldowns = LAST_TRIGGER_TICK.computeIfAbsent(companion.getUUID(), id -> new HashMap<>());
        var active = ACTIVE.computeIfAbsent(companion.getUUID(), id -> new HashMap<>());
        var columns = new HashSet<Long>();
        for (BlockPos target : targets) {
            var type = target(level.getBlockState(target));
            if (type == null) continue;
            double dx = target.getX() + .5 - companion.getX(),
                dz = target.getZ() + .5 - companion.getZ();
            double distanceFraction = Math.min(1, Math.sqrt(dx * dx + dz * dz) / scanRadius);
            double arrival = (1 - Math.pow(1 - distanceFraction, 1 / 1.35)) * SpectrobeRangeRenderer.WAVE_TRAVEL_TICKS;
            boolean reached = false;
            for (int wave = 0; wave < 3; wave++) {
                double elapsed = cycleAge - wave * SpectrobeRangeRenderer.WAVE_SPACING_TICKS - arrival;
                if (elapsed >= 0 && elapsed < 4) reached = true;
            }
            if (!reached) continue;
            long column = ((long) target.getX() << 32) ^ (target.getZ() & 0xffffffffL);
            if (!columns.add(column)) continue;
            var point = SpectrobeRangeRenderer.surface(level, companion, target.getX() + .5, target.getZ() + .5).orElse(null);
            if (point == null) continue;
            Integer last = cooldowns.get(target);
            if (last != null && companion.tickCount - last < TRIGGER_COOLDOWN_TICKS) continue;
            cooldowns.put(target, companion.tickCount);
            active
                .keySet()
                .removeIf(other -> other.getX() == target.getX() && other.getZ() == target.getZ() && !other.equals(target));
            active.put(target, HINT_HOLD_TICKS);
            // One ping per marker: fossils and minerals sound different, and nearer markers ring higher.
            float pitch = (float) (1.1 - distanceFraction * 0.2);
            level.playLocalSound(
                point.x, point.y, point.z,
                ModSounds.sfx(type == Target.MINERAL ? "scanner.mineral" : "scanner.fossil"),
                SoundSource.PLAYERS, .75F, pitch, false
            );
        }
    }

    /** The markers this companion shows, with the ticks each has left. */
    public static Map<BlockPos, Integer> markers(SpectrobeEntity companion) {
        var active = ACTIVE.get(companion.getUUID());
        return active == null ? Map.of() : Collections.unmodifiableMap(active);
    }

    /** The colour of the marker over this block, or null if it is no longer a fossil or mineral. */
    @Nullable
    public static Vector3f color(ClientLevel level, BlockPos pos) {
        var type = target(level.getBlockState(pos));
        return type == null ? null : color(level, pos, type);
    }

    /** Lambda cube: fossil hints show their property (Corona red, Aurora green, Flash blue, as their fossil ores). */
    private static Vector3f color(ClientLevel level, BlockPos pos, Target type) {
        if (type == Target.MINERAL) return MINERAL_COLOR;
        var player = Minecraft.getInstance().player;
        if (ModEffects.has(player, PrismCube.LAMBDA) && level.getBlockState(pos).getBlock() instanceof FossilOreBlock fossil)
            return switch (fossil.type()) {
                case CORONA -> CORONA_COLOR;
                case AURORA -> AURORA_COLOR;
                case FLASH -> FLASH_COLOR;
            };
        return FOSSIL_COLOR;
    }

    /** The glowing sparks over each marker this companion shows. */
    public static void render(ClientLevel level, SpectrobeEntity companion) {
        var hints = ACTIVE.get(companion.getUUID());
        if (hints == null || ClientConfig.reducedMotion()) return;
        for (var entry : hints.entrySet()) {
            var type = target(level.getBlockState(entry.getKey()));
            if (type == null) continue;
            var point = SpectrobeRangeRenderer.surface(level, companion, entry.getKey().getX() + .5, entry.getKey().getZ() + .5).orElse(null);
            if (point == null) continue;
            var color = color(level, entry.getKey(), type);
            for (int i = 0; i < 4; i++) {
                // Only an occasional small spark breaks away from the main glow.
                if (i == 3 && companion.tickCount % 6 != 0) continue;
                double angle = level.random.nextDouble() * Math.PI * 2;
                double pulse = .75 + .25 * Math.sin(companion.tickCount * .24 + entry.getKey().getX());
                double radius = (i == 0 ? .01 : Math.sqrt(level.random.nextDouble()) * .065 * pulse) * 1.35;
                var particle = Minecraft.getInstance().particleEngine.createParticle(
                    ModParticles.SCAN_SPARK.get(),
                    point.x + Math.cos(angle) * radius,
                    point.y + .04,
                    point.z + Math.sin(angle) * radius,
                    Math.cos(angle) * .001,
                    (.025 + level.random.nextDouble() * .012) * 1.35,
                    Math.sin(angle) * .001
                );
                if (particle != null) {
                    var tint = i == 0 ? SPARK_CORE_COLOR : color;
                    particle.setColor(tint.x, tint.y, tint.z);
                    if (i == 3) {
                        particle.scale(.28F);
                        particle.setParticleSpeed(Math.cos(angle) * .008, .04, Math.sin(angle) * .008);
                        particle.setLifetime(15);
                    }
                    if (entry.getValue() < 18) particle.setLifetime(Math.max(1, entry.getValue()));
                }
            }
        }
    }
}
