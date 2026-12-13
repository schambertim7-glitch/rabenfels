package de.rabenfels.flut.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.rabenfels.flut.RabenfelsMod;
import de.rabenfels.flut.TsunamiGeometry;
import de.rabenfels.flut.TsunamiType;
import de.rabenfels.flut.network.SpawnTsunamiPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Zeichnet die Tsunami-Wellen als animiertes 3D-Mesh und erzeugt das Bildschirmwackeln. */
@EventBusSubscriber(modid = RabenfelsMod.MODID, value = Dist.CLIENT)
public final class TsunamiClientEvents {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(RabenfelsMod.MODID, "textures/entity/tsunami.png");
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final TsunamiType[] TYPES = TsunamiType.values();

    private static final Map<UUID, float[][]> GROUND = new HashMap<>();
    private static long lastTickNanos = System.nanoTime();

    private static float[] vx = new float[0];
    private static float[] vy = new float[0];
    private static float[] vz = new float[0];
    private static float[] vu = new float[0];
    private static float[] vv = new float[0];
    private static int[] vr = new int[0];
    private static int[] vg = new int[0];
    private static int[] vb = new int[0];
    private static int[] va = new int[0];

    private TsunamiClientEvents() {}

    // ------------------------------------------------------------------ Zeit

    private static float partial() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return 1.0F;
        float p = (System.nanoTime() - lastTickNanos) / 50_000_000.0F;
        return Mth.clamp(p, 0.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        lastTickNanos = System.nanoTime();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientTsunamiState.clear();
        GROUND.clear();
    }

    // ------------------------------------------------------------------ Bildschirmwackeln

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || ClientTsunamiState.all().isEmpty()) return;
        double gameTime = mc.level.getGameTime() + partial();
        float amp = shakeDegrees(mc, gameTime);
        if (amp < 0.001F) return;
        double t = gameTime / 20.0;
        event.setPitch(event.getPitch() + (float) (Math.sin(t * 41.0) + Math.sin(t * 23.0 + 1.7)) * 0.5F * amp);
        event.setYaw(event.getYaw() + (float) (Math.sin(t * 37.0 + 0.4) + Math.sin(t * 19.0 + 2.9)) * 0.5F * amp);
        event.setRoll(event.getRoll() + (float) Math.sin(t * 29.0 + 2.1) * amp * 1.2F);
    }

    private static float shakeDegrees(Minecraft mc, double gameTime) {
        String dim = mc.level.dimension().location().toString();
        Vec3 pp = mc.player.position();
        float best = 0.0F;
        for (SpawnTsunamiPayload w : ClientTsunamiState.all()) {
            if (!w.dimension().equals(dim)) continue;
            double ticks = gameTime - w.startTick();
            if (ticks < 0) continue;
            double dist = w.speed() * ticks / 20.0;
            if (dist > w.travel()) continue;

            double rx = pp.x - (w.startX() + w.dirX() * dist);
            double rz = pp.z - (w.startZ() + w.dirZ() * dist);
            double along = rx * w.dirX() + rz * w.dirZ();
            double lat = rx * (-w.dirZ()) + rz * w.dirX();
            double s = -along;
            double rear = TsunamiGeometry.S_MAX * w.height();
            double alongDist;
            if (s < 0) alongDist = -s;
            else if (s > rear) alongDist = s - rear;
            else alongDist = 0.0;
            double latDist = Math.max(0.0, Math.abs(lat) - w.width() * 0.5);
            double d = Math.hypot(alongDist, latDist);

            double f = Mth.clamp(1.0 - d / w.shakeRange(), 0.0, 1.0);
            f = f * f * (3.0 - 2.0 * f);
            float base = TYPES[Mth.clamp(w.type(), 0, TYPES.length - 1)].shakeDegrees;
            float amp = base * (float) f;

            // Beben beim Auftauchen der Welle, fuer alle Spieler
            if (ticks < 100.0) {
                float rumble = base * 0.45F * (float) (1.0 - ticks / 100.0);
                amp = Math.max(amp, rumble);
            }
            best = Math.max(best, amp);
        }
        return best;
    }

    // ------------------------------------------------------------------ Rendering

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || ClientTsunamiState.all().isEmpty()) return;

        String dim = level.dimension().location().toString();
        Vec3 cam = event.getCamera().getPosition();
        double gameTime = level.getGameTime() + partial();
        double timeSec = gameTime / 20.0;
        double far = mc.options.getEffectiveRenderDistance() * 16.0 * 4.0;

        PoseStack poseStack = event.getPoseStack();
        Matrix4f matrix = poseStack.last().pose();

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType renderType = RenderType.entityTranslucent(TEXTURE);
        VertexConsumer consumer = null;
        boolean drew = false;

        for (SpawnTsunamiPayload w : ClientTsunamiState.all()) {
            if (!w.dimension().equals(dim)) continue;
            double ticks = Math.max(0.0, gameTime - w.startTick());
            double dist = w.speed() * ticks / 20.0;
            if (dist > w.travel() + 50.0) {
                ClientTsunamiState.remove(w.id());
                GROUND.remove(w.id());
                continue;
            }

            // grobes Culling: Welle weit ausserhalb der Sichtweite
            double rx = cam.x - (w.startX() + w.dirX() * dist);
            double rz = cam.z - (w.startZ() + w.dirZ() * dist);
            double along = rx * w.dirX() + rz * w.dirZ();
            double lat = rx * (-w.dirZ()) + rz * w.dirX();
            double rear = TsunamiGeometry.S_MAX * w.height();
            if (along > far + rear || -along > far) continue;
            if (Math.abs(lat) - w.width() * 0.5 > far) continue;

            if (consumer == null) consumer = buffers.getBuffer(renderType);
            drawWave(consumer, matrix, level, w, dist, cam, timeSec);
            drew = true;
        }

        if (drew) {
            float oldStart = RenderSystem.getShaderFogStart();
            float oldEnd = RenderSystem.getShaderFogEnd();
            // Nebel nach hinten schieben, damit die Welle auch aus grosser Entfernung sichtbar bleibt
            RenderSystem.setShaderFogStart(Math.max(oldStart, (float) (far * 0.55)));
            RenderSystem.setShaderFogEnd(Math.max(oldEnd, (float) (far * 0.95)));
            buffers.endBatch(renderType);
            RenderSystem.setShaderFogStart(oldStart);
            RenderSystem.setShaderFogEnd(oldEnd);
        }
    }

    private static void ensureCapacity(int n) {
        if (vx.length >= n) return;
        vx = new float[n];
        vy = new float[n];
        vz = new float[n];
        vu = new float[n];
        vv = new float[n];
        vr = new int[n];
        vg = new int[n];
        vb = new int[n];
        va = new int[n];
    }

    private static float sampleGround(ClientLevel level, double x, double z, float fallback) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        if (!level.hasChunk(bx >> 4, bz >> 4)) return fallback;
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
    }

    private static void drawWave(VertexConsumer vc, Matrix4f matrix, ClientLevel level, SpawnTsunamiPayload w,
                                 double dist, Vec3 cam, double timeSec) {
        final double[] PS = TsunamiGeometry.PS;
        final double[] PY = TsunamiGeometry.PY;
        final double[] PA = TsunamiGeometry.PA;
        final int m = PS.length;
        final double h = w.height();
        final double width = w.width();
        final int n = Mth.clamp((int) (width / 5.0), 24, 100);
        ensureCapacity((n + 1) * m);

        final double dx = w.dirX();
        final double dz = w.dirZ();
        final double px = -dz;
        final double pz = dx;
        final double fx = w.startX() + dx * dist;
        final double fz = w.startZ() + dz * dist;
        final double rear = TsunamiGeometry.S_MAX * h;

        float[][] ground = GROUND.get(w.id());
        boolean fresh = ground == null || ground[0].length != n + 1;
        if (fresh) {
            ground = new float[2][n + 1];
            GROUND.put(w.id(), ground);
        }

        for (int c = 0; c <= n; c++) {
            double lat = ((double) c / n - 0.5) * width;
            double bx = fx + px * lat;
            double bz = fz + pz * lat;
            float targetA = sampleGround(level, bx, bz, (float) w.baseY());
            float targetB = sampleGround(level, bx - dx * rear, bz - dz * rear, (float) w.baseY());
            if (fresh) {
                ground[0][c] = targetA;
                ground[1][c] = targetB;
            } else {
                ground[0][c] += (targetA - ground[0][c]) * 0.12F;
                ground[1][c] += (targetB - ground[1][c]) * 0.12F;
            }
            double gA = ground[0][c];
            double gB = ground[1][c];

            double latFrac = Math.abs(lat) / (width * 0.5);
            double taper = TsunamiGeometry.taper(latFrac);
            double var = TsunamiGeometry.variation(lat, timeSec);
            double sScale = 0.35 + 0.65 * taper;

            for (int j = 0; j < m; j++) {
                double sNorm = PS[j];
                double yNorm = PY[j];
                double wob = 0.012 * Math.sin(lat * 0.09 + timeSec * 1.3 + sNorm * 3.0);
                double s = (sNorm + wob) * h * sScale;
                double y = yNorm * h * taper * var;
                double sf = Mth.clamp(s / rear, 0.0, 1.0);
                double gy = gA + (gB - gA) * sf;

                int idx = c * m + j;
                vx[idx] = (float) (bx - dx * s - cam.x);
                vy[idx] = (float) (gy + y - cam.y);
                vz[idx] = (float) (bz - dz * s - cam.z);
                vu[idx] = (float) (lat / 20.0 + timeSec * 0.05);
                vv[idx] = (float) (PA[j] * h / 20.0 - timeSec * 0.35);

                // Farbe: tiefes Blau, hellere Oberflaeche, weisser Schaum an Kamm und Fuss
                double top = TsunamiGeometry.smooth((yNorm - 0.78) / 0.22);
                double frontFade = sNorm < 0.35 ? 1.0 : Math.max(0.0, 1.0 - (sNorm - 0.35) / 0.8);
                double foam = Math.max(top * frontFade, TsunamiGeometry.smooth((0.10 - yNorm) / 0.10) * 0.7);
                foam += 0.10 * Math.sin(lat * 0.21 + timeSec * 3.1 + sNorm * 9.0);
                foam = Mth.clamp(foam, 0.0, 1.0);
                double r = Mth.lerp(yNorm, 28.0, 70.0);
                double g = Mth.lerp(yNorm, 88.0, 150.0);
                double b = Mth.lerp(yNorm, 160.0, 215.0);
                r = Mth.lerp(foam, r, 240.0);
                g = Mth.lerp(foam, g, 248.0);
                b = Mth.lerp(foam, b, 255.0);
                vr[idx] = (int) r;
                vg[idx] = (int) g;
                vb[idx] = (int) b;
                va[idx] = (int) Mth.lerp(foam, 205.0, 245.0);
            }
        }

        for (int c = 0; c < n; c++) {
            for (int j = 0; j < m - 1; j++) {
                int i00 = c * m + j;
                int i10 = (c + 1) * m + j;
                int i11 = (c + 1) * m + j + 1;
                int i01 = c * m + j + 1;
                emit(vc, matrix, i00);
                emit(vc, matrix, i10);
                emit(vc, matrix, i11);
                emit(vc, matrix, i01);
            }
        }
    }

    private static void emit(VertexConsumer vc, Matrix4f matrix, int i) {
        vc.addVertex(matrix, vx[i], vy[i], vz[i])
                .setColor(vr[i], vg[i], vb[i], va[i])
                .setUv(vu[i], vv[i])
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(0.0F, 1.0F, 0.0F);
    }
}
