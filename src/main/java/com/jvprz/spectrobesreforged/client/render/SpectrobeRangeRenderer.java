package com.jvprz.spectrobesreforged.client.render;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.scanner.FossilHints;
import com.jvprz.spectrobesreforged.client.feature.scanner.PixelRingOutline;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.scanner.ScanSurface;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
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
    /** Ticks a wave takes to reach the edge of the range, and between the three waves of a cycle. */
    public static final int WAVE_TRAVEL_TICKS = 24;
    public static final int WAVE_SPACING_TICKS = 8;
    private static final int BORDER_HOLD_TICKS = 20;

    private static final float OPEN_DURATION_TICKS = 6.0f;

    /** How often the 64-block search for nearby companions runs. */
    private static final int NEARBY_REFRESH_TICKS = 10;

    /** Ring colors, shared instead of allocated per ring per frame. */
    private static final Vector3f WAVE_COLOR = new Vector3f(1F, .83F, .35F),
        GROUND_RING_COLOR = new Vector3f(1F, .60F, .08F);
    /** The border tint changes with each wave's impact; reused on the render thread. */
    private static final Vector3f BORDER_COLOR = new Vector3f();
    private static final Map<UUID, Integer> RANGE_START_TICK = new HashMap<>();
    private static ClientLevel activeLevel;
    private static List<SpectrobeEntity> nearbySpectrobes = List.of();

    private SpectrobeRangeRenderer() {}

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
    private static final PixelRingOutline OUTLINES=
            new PixelRingOutline();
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
        return ScanSurface.at(level,x,z,referenceY)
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
    /** The point on the ground at this column where a companion's scan draws, if any. */
    public static java.util.Optional<Vec3> surface(ClientLevel level,SpectrobeEntity companion,double x,double z) {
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
        for (var hint : FossilHints.markers(companion).entrySet()) {
            var color = FossilHints.color(level, hint.getKey());
            if (color == null) continue;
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
            FossilHints.countDown(spectrobe);
            int age = spectrobe.tickCount - start;
            if (age < OPEN_DURATION_TICKS) {
                spectrobe.setClientScanHasTarget(false);
                continue;
            }
            double radius = SyncedGameData.range(spectrobe.getSpeciesKey()) * 2.0;
            spectrobe.setClientScanHasTarget(FossilHints.update(mc.level, spectrobe, radius, age % SCAN_CYCLE_TICKS));
            if (ClientConfig.scanVisuals()) FossilHints.render(mc.level, spectrobe);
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
        FossilHints.clear();
    }

    private static void cleanupOldEntries(Set<UUID> active) {
        SURFACES.keySet().retainAll(active);
        FINE_SURFACES.keySet().retainAll(active);
        SURFACE_TICKS.keySet().retainAll(active);
        RANGE_START_TICK.keySet().retainAll(active);
        FossilHints.retain(active);
    }
}
