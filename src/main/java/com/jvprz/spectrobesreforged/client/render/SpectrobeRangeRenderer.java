package com.jvprz.spectrobesreforged.client.render;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.scanner.FossilScan;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class SpectrobeRangeRenderer {

    private static final int SCAN_CYCLE_TICKS = 140;
    private static final int WAVE_TRAVEL_TICKS = 24;
    private static final int WAVE_SPACING_TICKS = 8;
    private static final int BORDER_HOLD_TICKS = 20;

    private static final float OPEN_DURATION_TICKS = 6.0f;

    private static final int FOSSIL_SCAN_DEPTH = 64;
    private static final int MAX_FOSSIL_HINT_POSITIONS = 12;

    /** How often the 64-block search for nearby companions runs. */
    private static final int NEARBY_REFRESH_TICKS = 10;

    private static final int FOSSIL_TRIGGER_COOLDOWN_TICKS = 100;
    private static final int ACTIVE_HINT_HOLD_TICKS = 90;

    private static final Vector3f FOSSIL_HINT_COLOR = new Vector3f(1.0f, 0.55f, 0.1f);
    private static final Vector3f MINERAL_HINT_COLOR = new Vector3f(0.45f, 0.85f, 1.0f);
    /** Ring colors, shared instead of allocated per ring per frame. */
    private static final Vector3f WAVE_COLOR = new Vector3f(1F, .83F, .35F),
        GROUND_RING_COLOR = new Vector3f(1F, .60F, .08F),
        SPARK_CORE_COLOR = new Vector3f(1F, .97F, .88F);
    /** The border tint changes with each wave's impact; reused on the render thread. */
    private static final Vector3f BORDER_COLOR = new Vector3f();
    private static final Vector3f CORONA_HINT_COLOR = new Vector3f(1.0f, 0.32f, 0.12f),
        AURORA_HINT_COLOR = new Vector3f(0.35f, 1.0f, 0.42f),
        FLASH_HINT_COLOR = new Vector3f(1.0f, 0.93f, 0.3f);

    /** Lambda cube: fossil hints show their property (Corona red, Aurora green, Flash yellow). */
    private static Vector3f hintColor(ClientLevel level, BlockPos pos, ScanTargetType type) {
        if (type == ScanTargetType.MINERAL) return MINERAL_HINT_COLOR;
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (com.jvprz.spectrobesreforged.common.registry.ModEffects.has(player, com.jvprz.spectrobesreforged.common.feature.cube.PrismCube.LAMBDA) &&
            level.getBlockState(pos).getBlock() instanceof com.jvprz.spectrobesreforged.common.content.block.FossilOreBlock fossil)
            return switch (fossil.type()) {
                case CORONA -> CORONA_HINT_COLOR;
                case AURORA -> AURORA_HINT_COLOR;
                case FLASH -> FLASH_HINT_COLOR;
            };
        return FOSSIL_HINT_COLOR;
    }

    private static final Map<UUID, Integer> RANGE_START_TICK = new HashMap<>();
    private static final Map<UUID, FossilScan> SCANS = new HashMap<>();
    private static ClientLevel activeLevel;
    private static List<SpectrobeEntity> nearbySpectrobes = List.of();
    private static final Map<UUID, List<BlockPos>> DETECTED_FOSSILS = new HashMap<>();
    private static final Map<UUID, Map<BlockPos, ScanTargetType>> DETECTED_TARGET_TYPES = new HashMap<>();
    private static final Map<UUID, Map<BlockPos, Integer>> LAST_FOSSIL_TRIGGER_TICK = new HashMap<>();
    private static final Map<UUID, Map<BlockPos, Integer>> ACTIVE_FOSSIL_HINT_TICKS = new HashMap<>();
    private static final Map<UUID, Integer> LAST_ACTIVE_HINT_TICK = new HashMap<>();

    private SpectrobeRangeRenderer() {}

    private enum ScanTargetType {
        FOSSIL,
        MINERAL,
    }

    @SubscribeEvent
    public static void renderRange(RenderLevelStageEvent event) {
        if (!ClientConfig.scanVisuals() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        var pose = event.getPoseStack();
        var camera = mc.gameRenderer.getMainCamera().getPosition();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        var buffers = mc.renderBuffers().bufferSource();
        var lines = buffers.getBuffer(RenderType.lightning());
        float partial = mc.isPaused() ? 0 : event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (var companion : nearbySpectrobes) {
            Integer started = RANGE_START_TICK.get(companion.getUUID());
            if (started == null || companion.isRemoved() || !companion.shouldRenderRangeCircle()) continue;
            double radius = SyncedGameData.range(companion.getSpeciesKey()) * 2.0;
            if (radius <= 0) continue;
            float age = companion.tickCount - started + partial;
            float cycleAge = age % SCAN_CYCLE_TICKS;
            int lastArrival = WAVE_TRAVEL_TICKS + 2 * WAVE_SPACING_TICKS;
            if (!ClientConfig.reducedMotion()) {
                for (int wave = 0; wave < 3; wave++) {
                    float waveAge = cycleAge - wave * WAVE_SPACING_TICKS;
                    if (waveAge >= 0 && waveAge < WAVE_TRAVEL_TICKS) {
                        float progress = waveAge / WAVE_TRAVEL_TICKS;
                        // A bright leading edge with a short amber afterglow.
                        // Ease slightly as the pulse approaches its maximum range.
                        double front = snapToPixel(radius * (1 - Math.pow(1 - progress, 1.35)));
                        float appear = Mth.clamp(waveAge / 3F, 0, 1);
                        for (int trail = 3; trail >= 1; trail--) {
                            double trailing = front - trail * .0625;
                            if (trailing > .05) drawGroundRing(
                                mc.level,
                                pose,
                                lines,
                                companion,
                                trailing,
                                (int) ((55 - trail * 12) * appear)
                            );
                        }
                        pixelRing(
                            mc.level,
                            pose,
                            lines,
                            companion,
                            companion.getX(),
                            companion.getZ(),
                            front,
                            .0625,
                            WAVE_COLOR,
                            .78F * appear
                        );
                    }
                }
            }
            if (cycleAge >= WAVE_TRAVEL_TICKS && cycleAge < lastArrival + BORDER_HOLD_TICKS) {
                float fade = Mth.clamp((lastArrival + BORDER_HOLD_TICKS - cycleAge) / 6F, 0, 1);
                float sinceArrival = (cycleAge - WAVE_TRAVEL_TICKS) % WAVE_SPACING_TICKS;
                float impact = cycleAge <= lastArrival ? 1F - sinceArrival / WAVE_SPACING_TICKS : 0;
                drawGroundRing(mc.level, pose, lines, companion, radius - .0625, (int) (20 * fade));
                pixelRing(
                    mc.level,
                    pose,
                    lines,
                    companion,
                    companion.getX(),
                    companion.getZ(),
                    radius,
                    .0625,
                    BORDER_COLOR.set(1F, .68F + .15F * impact, .12F + .2F * impact),
                    (.34F + .10F * impact) * fade
                );
            }
        }
        // Signals share the rings' batch: same render type, same draw order.
        for (var companion : nearbySpectrobes) {
            if (companion.isRemoved() || !companion.shouldRenderRangeCircle()) continue;
            drawSignals(mc.level, pose, lines, companion, partial);
        }
        buffers.endBatch(RenderType.lightning());
        pose.popPose();
    }

    /** Per companion: one height per block column, or {@link #VARIES} when the top shape is partial. */
    private static final Map<UUID,it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap> SURFACES=new HashMap<>();
    /** Exact heights at 1/8 block, only for columns whose surface depends on the position inside the block. */
    private static final Map<UUID,it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap> FINE_SURFACES=new HashMap<>();
    private static final double VARIES=Double.POSITIVE_INFINITY;
    private static final com.jvprz.spectrobesreforged.client.feature.scanner.PixelRingOutline OUTLINES=
            new com.jvprz.spectrobesreforged.client.feature.scanner.PixelRingOutline();
    /** Surface heights are kept for this many ticks, or until the companion changes block. */
    private static final int SURFACE_REFRESH_TICKS = 100;
    private static final Map<UUID, Long> SURFACE_TICKS = new HashMap<>();

    private static it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap heights(Map<UUID,it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap> maps,UUID id) {
        return maps.computeIfAbsent(id,key->{
            var map=new it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap();
            map.defaultReturnValue(Double.NEGATIVE_INFINITY);return map;
        });
    }

    private static double surfaceHeight(ClientLevel level,SpectrobeEntity companion,double x,double z) {
        var id=companion.getUUID();
        var columns=heights(SURFACES,id);
        // Terrain under a paused companion rarely changes; refresh every few seconds or when it moves.
        long stamp=companion.blockPosition().asLong()*31+companion.tickCount/SURFACE_REFRESH_TICKS;
        Long previous=SURFACE_TICKS.put(id,stamp);
        if(previous==null ||previous!=stamp) {
            columns.clear();
            heights(FINE_SURFACES,id).clear();
        }
        int bx=Mth.floor(x),bz=Mth.floor(z);
        long column=((long)bx<<32)^(bz&0xffffffffL);
        double height=columns.get(column);
        if(height==Double.NEGATIVE_INFINITY) {
            // A full-width top face gives the same height anywhere in the column: one clip serves all its pixels.
            height=uniformColumn(level,bx,bz,companion.getY())
                    ?exactHeight(level,bx+.5,bz+.5,companion.getY()):VARIES;
            columns.put(column,height);
        }
        if(height!=VARIES)return height;
        var fine=heights(FINE_SURFACES,id);
        long key=((long)(int)Math.floor(x*8)<<32)^((int)Math.floor(z*8)&0xffffffffL);
        height=fine.get(key);
        if(height!=Double.NEGATIVE_INFINITY)return height;
        height=exactHeight(level,x,z,companion.getY());
        fine.put(key,height);return height;
    }

    private static double exactHeight(ClientLevel level,double x,double z,double referenceY) {
        return com.jvprz.spectrobesreforged.common.feature.scanner.ScanSurface.at(level,x,z,referenceY)
                .map(point->point.y).orElse(Double.NaN);
    }

    /**
     * Whether {@code ScanSurface.at} returns the same height for every point of the column: every block it
     * would test before stopping is skipped for reasons that do not depend on x/z, or is one full-width box.
     */
    private static boolean uniformColumn(ClientLevel level,int x,int z,double referenceY) {
        int high=Math.min(level.getMaxBuildHeight()-1,(int)Math.floor(referenceY)+2);
        int low=Math.max(level.getMinBuildHeight(),(int)Math.floor(referenceY)-6);
        var pos=new BlockPos.MutableBlockPos();
        for(int y=high;y>=low;y--) {
            pos.set(x,y,z);
            if(!level.hasChunkAt(pos))return true;
            var state=level.getBlockState(pos);
            if(state.is(net.minecraft.tags.BlockTags.LEAVES) ||state.getFluidState().isSource())continue;
            if(state.getCollisionShape(level,pos).isEmpty() &&!state.is(net.minecraft.world.level.block.Blocks.SNOW)
                    &&!state.is(net.minecraft.tags.BlockTags.WOOL_CARPETS))continue;
            var shape=state.getShape(level,pos);
            if(shape.isEmpty())continue;
            var boxes=shape.toAabbs();
            if(boxes.size()!=1)return false;
            var box=boxes.getFirst();
            if(box.minX>0 ||box.minZ>0 ||box.maxX<1 ||box.maxZ<1 ||box.maxY>1.01)return false;
            // Same exposure test as ScanSurface, which is also column-wide for a full-width box.
            var above=BlockPos.containing(x+.5,y+box.maxY+.025,z+.5);
            if(above.getY()!=y &&!level.getBlockState(above).getCollisionShape(level,above).isEmpty())continue;
            return true;
        }
        return true;
    }
    private static java.util.Optional<Vec3> surface(ClientLevel level,SpectrobeEntity companion,double x,double z) {
        double height=surfaceHeight(level,companion,x,z);
        return Double.isNaN(height)?java.util.Optional.empty():java.util.Optional.of(new Vec3(x,height,z));
    }

    /**
     * Snaps an animated wave radius to the 1/16-block pixel grid. The outline is drawn in whole
     * pixels anyway, and snapped radii let the expanding waves reuse cached outlines across frames
     * and cycles instead of resampling thousands of points every frame.
     */
    private static double snapToPixel(double radius) {
        return Math.round(radius / .0625) * .0625;
    }

    private static void drawGroundRing(
        ClientLevel level,
        PoseStack pose,
        VertexConsumer lines,
        SpectrobeEntity companion,
        double radius,
        int alpha
    ) {
        if (radius < .05) return;
        pixelRing(
            level,
            pose,
            lines,
            companion,
            companion.getX(),
            companion.getZ(),
            radius,
            .0625,
            GROUND_RING_COLOR,
            alpha / 255F
        );
    }

    // A one-pixel-wide staircase outline, sampled on a fixed world-space grid.
    // Independent tiles never stretch into triangles across changes in terrain height.
    private static void pixelRing(
        ClientLevel level,
        PoseStack pose,
        VertexConsumer out,
        SpectrobeEntity companion,
        double x,
        double z,
        double radius,
        double pixel,
        Vector3f color,
        float alpha
    ) {
        float opacity=Mth.clamp(alpha,0,1);
        double h=pixel*.5;
        for(long position:OUTLINES.points(x,z,radius,pixel)) {
            double px=((int)(position>>32)+.5)*pixel,pz=((int)position+.5)*pixel;
            double height=surfaceHeight(level,companion,px,pz);
            if(Double.isNaN(height))continue;
            var matrix=pose.last().pose();
            // Preserve the same eight vertices and winding, without temporary vectors/lists.
            ringVertex(out,matrix,px-h,height,pz-h,color,opacity);
            ringVertex(out,matrix,px-h,height,pz+h,color,opacity);
            ringVertex(out,matrix,px+h,height,pz+h,color,opacity);
            ringVertex(out,matrix,px+h,height,pz-h,color,opacity);
            ringVertex(out,matrix,px+h,height,pz-h,color,opacity);
            ringVertex(out,matrix,px+h,height,pz+h,color,opacity);
            ringVertex(out,matrix,px-h,height,pz+h,color,opacity);
            ringVertex(out,matrix,px-h,height,pz-h,color,opacity);
        }
    }
    private static void ringVertex(VertexConsumer out,Matrix4f matrix,double x,double y,double z,Vector3f color,float alpha) {
        out.addVertex(matrix,(float)x,(float)y,(float)z).setColor(color.x,color.y,color.z,alpha);
    }

    private static void drawSignals(
        ClientLevel level,
        PoseStack pose,
        VertexConsumer light,
        SpectrobeEntity companion,
        float partial
    ) {
        var active = ACTIVE_FOSSIL_HINT_TICKS.get(companion.getUUID());
        if (active == null) return;
        for (var hint : active.entrySet()) {
            var type = getTrackedTargetType(level.getBlockState(hint.getKey()));
            if (type == null) continue;
            var color = hintColor(level, hint.getKey(), type);
            float fade = Mth.clamp((hint.getValue() - partial) / 18F, 0, 1);
            float pulse = ClientConfig.reducedMotion()
                ? 1F
                : .78F + .22F * (float) Math.sin((companion.tickCount + partial) * .22 + hint.getKey().getX());
            pixelRing(
                level,
                pose,
                light,
                companion,
                hint.getKey().getX() + .5,
                hint.getKey().getZ() + .5,
                .17,
                .03125,
                color,
                fade * pulse * .18F
            );
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != activeLevel || mc.player == null) {
            clearState();
            activeLevel = mc.level;
        }
        if (mc.level == null || mc.player == null || mc.isPaused()) return;

        // A 64-block entity search is not needed every tick; a new companion appears within half a second.
        if (mc.player.tickCount % NEARBY_REFRESH_TICKS == 0 || nearbySpectrobes.stream().anyMatch(Entity::isRemoved))
            nearbySpectrobes = mc.level.getEntitiesOfClass(SpectrobeEntity.class, mc.player.getBoundingBox().inflate(64.0));
        Set<UUID> active = new HashSet<>();
        for (var e : nearbySpectrobes)
            if (e.shouldRenderRangeCircle() && !e.isRemoved() && SyncedGameData.range(e.getSpeciesKey()) > 0)
                active.add(e.getUUID());
        cleanupOldEntries(active);

        for (SpectrobeEntity spectrobe : nearbySpectrobes) {
            UUID uuid = spectrobe.getUUID();
            if (!active.contains(uuid)) {
                spectrobe.setClientScanHasTarget(false);
                continue;
            }
            int start = RANGE_START_TICK.computeIfAbsent(uuid, id -> {
                mc.level.playLocalSound(
                    spectrobe.getX(),
                    spectrobe.getY(),
                    spectrobe.getZ(),
                    ModSounds.SCANNER_OPEN.get(),
                    SoundSource.PLAYERS,
                    0.25F,
                    0.55F,
                    false
                );
                return spectrobe.tickCount;
            });
            tickActiveHints(spectrobe);
            int age = spectrobe.tickCount - start;
            if (age < OPEN_DURATION_TICKS) {
                spectrobe.setClientScanHasTarget(false);
                continue;
            }
            double radius = SyncedGameData.range(spectrobe.getSpeciesKey()) * 2.0;
            updateDetectedFossils(mc.level, spectrobe, radius);
            spectrobe.setClientScanHasTarget(hasDetectedFossils(spectrobe));
            detectFossilsOnSweep(mc.level, spectrobe, age % SCAN_CYCLE_TICKS);
            if (ClientConfig.scanVisuals()) renderActiveFossilHints(mc.level, spectrobe);
        }
    }

    private static void clearState() {
        nearbySpectrobes.forEach(e -> e.setClientScanHasTarget(false));
        nearbySpectrobes = List.of();
        OUTLINES.clear();
        SURFACES.clear();
        FINE_SURFACES.clear();
        SURFACE_TICKS.clear();
        RANGE_START_TICK.clear();
        SCANS.clear();
        DETECTED_FOSSILS.clear();
        DETECTED_TARGET_TYPES.clear();
        LAST_FOSSIL_TRIGGER_TICK.clear();
        ACTIVE_FOSSIL_HINT_TICKS.clear();
        LAST_ACTIVE_HINT_TICK.clear();
    }

    private static void cleanupOldEntries(Set<UUID> active) {
        SURFACES.keySet().retainAll(active);
        FINE_SURFACES.keySet().retainAll(active);
        SURFACE_TICKS.keySet().retainAll(active);
        RANGE_START_TICK.keySet().retainAll(active);
        SCANS.keySet().retainAll(active);
        DETECTED_FOSSILS.keySet().retainAll(active);
        DETECTED_TARGET_TYPES.keySet().retainAll(active);
        LAST_FOSSIL_TRIGGER_TICK.keySet().retainAll(active);
        ACTIVE_FOSSIL_HINT_TICKS.keySet().retainAll(active);
        LAST_ACTIVE_HINT_TICK.keySet().retainAll(active);
    }

    private static void tickActiveHints(SpectrobeEntity spectrobe) {
        UUID uuid = spectrobe.getUUID();
        int tick = spectrobe.tickCount;

        Integer lastTick = LAST_ACTIVE_HINT_TICK.get(uuid);
        if (lastTick != null && lastTick == tick) {
            return;
        }
        LAST_ACTIVE_HINT_TICK.put(uuid, tick);

        Map<BlockPos, Integer> active = ACTIVE_FOSSIL_HINT_TICKS.get(uuid);
        if (active == null || active.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<BlockPos, Integer>> it = active.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Integer> entry = it.next();
            int ticks = entry.getValue() - 1;
            if (ticks <= 0) {
                it.remove();
            } else {
                entry.setValue(ticks);
            }
        }
    }

    private static void updateDetectedFossils(ClientLevel level, SpectrobeEntity spectrobe, double radius) {
        UUID uuid = spectrobe.getUUID();
        FossilScan scan = SCANS.computeIfAbsent(uuid, id -> new FossilScan());
        if (!scan.tick(level, spectrobe.blockPosition(), radius, FOSSIL_SCAN_DEPTH, MAX_FOSSIL_HINT_POSITIONS)) return;
        List<BlockPos> found = scan.results();
        Map<BlockPos, ScanTargetType> types = new HashMap<>();
        for (BlockPos pos : found) {
            ScanTargetType type = getTrackedTargetType(level.getBlockState(pos));
            if (type != null) types.put(pos, type);
        }
        boolean firstResult = !DETECTED_FOSSILS.containsKey(uuid);
        // Sorted once per scan result (highest first) instead of on every tick of the sweep.
        var sorted = new ArrayList<>(types.keySet());
        sorted.sort(java.util.Comparator.<BlockPos>comparingInt(BlockPos::getY).reversed());
        DETECTED_FOSSILS.put(uuid, sorted);
        if (firstResult && types.isEmpty()) {
            level.playLocalSound(
                spectrobe.getX(),
                spectrobe.getY(),
                spectrobe.getZ(),
                ModSounds.SCANNER_EMPTY.get(),
                SoundSource.PLAYERS,
                .24F,
                1F,
                false
            );
        }
        DETECTED_TARGET_TYPES.put(uuid, types);
        var hints = ACTIVE_FOSSIL_HINT_TICKS.get(uuid);
        if (hints != null) hints.keySet().retainAll(types.keySet());
        Map<BlockPos, Integer> cooldowns = LAST_FOSSIL_TRIGGER_TICK.get(uuid);
        if (cooldowns != null) cooldowns
            .entrySet()
            .removeIf(entry -> spectrobe.tickCount - entry.getValue() >= FOSSIL_TRIGGER_COOLDOWN_TICKS);
    }

    private static boolean hasDetectedFossils(SpectrobeEntity spectrobe) {
        List<BlockPos> fossils = DETECTED_FOSSILS.get(spectrobe.getUUID());
        return fossils != null && !fossils.isEmpty();
    }

    private static ScanTargetType getTrackedTargetType(BlockState state) {
        var kind = com.jvprz.spectrobesreforged.common.feature.scanner.ScanTargets.kind(state);
        return kind == null
            ? null
            : kind == com.jvprz.spectrobesreforged.common.feature.scanner.ScanTargets.Kind.FOSSIL
              ? ScanTargetType.FOSSIL
              : ScanTargetType.MINERAL;
    }

    private static void detectFossilsOnSweep(ClientLevel level, SpectrobeEntity companion, float angle) {
        var targets = DETECTED_FOSSILS.get(companion.getUUID());
        if (targets == null) return;
        var cooldowns = LAST_FOSSIL_TRIGGER_TICK.computeIfAbsent(companion.getUUID(), id -> new HashMap<>());
        var active = ACTIVE_FOSSIL_HINT_TICKS.computeIfAbsent(companion.getUUID(), id -> new HashMap<>());
        var columns = new java.util.HashSet<Long>();
        double scanRadius = SyncedGameData.range(companion.getSpeciesKey()) * 2.0;
        for (BlockPos target : targets) {
            if (getTrackedTargetType(level.getBlockState(target)) == null) continue;
            double dx = target.getX() + .5 - companion.getX(),
                dz = target.getZ() + .5 - companion.getZ();
            double distanceFraction = Math.min(1, Math.sqrt(dx * dx + dz * dz) / scanRadius);
            double arrival = (1 - Math.pow(1 - distanceFraction, 1 / 1.35)) * WAVE_TRAVEL_TICKS;
            boolean reached = false;
            for (int wave = 0; wave < 3; wave++) {
                double elapsed = angle - wave * WAVE_SPACING_TICKS - arrival;
                if (elapsed >= 0 && elapsed < 4) reached = true;
            }
            if (!reached) continue;
            long column = ((long) target.getX() << 32) ^ (target.getZ() & 0xffffffffL);
            if (!columns.add(column)) continue;
            var point = surface(level, companion, target.getX() + .5, target.getZ() + .5).orElse(null);
            if (point == null) continue;
            Integer last = cooldowns.get(target);
            if (last != null && companion.tickCount - last < FOSSIL_TRIGGER_COOLDOWN_TICKS) continue;
            cooldowns.put(target, companion.tickCount);
            active
                .keySet()
                .removeIf(
                    other -> other.getX() == target.getX() && other.getZ() == target.getZ() && !other.equals(target)
                );
            active.put(target, ACTIVE_HINT_HOLD_TICKS);
            // One ping per marker: fossils and minerals sound different, and nearer markers ring higher.
            boolean mineral = getTrackedTargetType(level.getBlockState(target)) == ScanTargetType.MINERAL;
            float pitch = (float) (1.1 - distanceFraction * 0.2);
            level.playLocalSound(
                point.x,
                point.y,
                point.z,
                ModSounds.sfx(mineral ? "scanner.mineral" : "scanner.fossil"),
                SoundSource.PLAYERS,
                .75F,
                pitch,
                false
            );
        }
    }

    private static void renderActiveFossilHints(ClientLevel level, SpectrobeEntity companion) {
        var hints = ACTIVE_FOSSIL_HINT_TICKS.get(companion.getUUID());
        if (hints == null || ClientConfig.reducedMotion()) return;
        for (var entry : hints.entrySet()) {
            var type = getTrackedTargetType(level.getBlockState(entry.getKey()));
            if (type == null) continue;
            var point = surface(level, companion, entry.getKey().getX() + .5, entry.getKey().getZ() + .5).orElse(null);
            if (point == null) continue;
            var color = hintColor(level, entry.getKey(), type);
            for (int i = 0; i < 4; i++) {
                // Only an occasional small spark breaks away from the main glow.
                if (i == 3 && companion.tickCount % 6 != 0) continue;
                double angle = level.random.nextDouble() * Math.PI * 2;
                double pulse = .75 + .25 * Math.sin(companion.tickCount * .24 + entry.getKey().getX());
                double radius = (i == 0 ? .01 : Math.sqrt(level.random.nextDouble()) * .065 * pulse) * 1.35;
                var particle = Minecraft.getInstance().particleEngine.createParticle(
                    com.jvprz.spectrobesreforged.common.registry.ModParticles.SCAN_SPARK.get(),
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
