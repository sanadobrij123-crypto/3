package maceshock;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class MaceShockClient implements ClientModInitializer {

    private static final List<Wave> WAVES = new ArrayList<>();

    private static class Wave {
        final double x, y, z;
        final boolean main;
        final BlockState ground;
        int age;
        Wave(double x, double y, double z, int delay, boolean main, BlockState ground) {
            this.x = x; this.y = y; this.z = z;
            this.age = -delay; this.main = main; this.ground = ground;
        }
    }

    static void spawnWaves(double x, double y, double z, BlockState ground) {
        MaceShockConfig c = MaceShockConfig.get();
        if (!c.enabled) return;
        for (int i = 0; i < c.waves; i++) {
            WAVES.add(new Wave(x, y, z, i * c.waveDelay, i == 0, ground));
        }
    }

    @Override
    public void onInitializeClient() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            MaceShockConfig c = MaceShockConfig.get();
            if (level.isClientSide()
                    && player == Minecraft.getInstance().player
                    && (!c.onlyMace || player.getMainHandItem().is(Items.MACE))
                    && player.fallDistance > c.minFall
                    && !player.onGround()) {
                BlockState ground = level.getBlockState(
                        BlockPos.containing(entity.getX(), entity.getY() - 0.5, entity.getZ()));
                spawnWaves(entity.getX(), entity.getY(), entity.getZ(), ground);
            }
            return InteractionResult.PASS;
        });

        // /maceshock test - волна перед собой, чтобы настраивать без булавы
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("maceshock")
                        .then(ClientCommandManager.literal("test").executes(ctx -> {
                            Minecraft mc = Minecraft.getInstance();
                            if (mc.player != null && mc.level != null) {
                                var look = mc.player.getLookAngle();
                                double x = mc.player.getX() + look.x * 4;
                                double z = mc.player.getZ() + look.z * 4;
                                double y = mc.player.getY();
                                BlockState g = mc.level.getBlockState(BlockPos.containing(x, y - 0.5, z));
                                spawnWaves(x, y, z, g);
                            }
                            return 1;
                        }))));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            ClientLevel level = mc.level;
            if (level == null) { WAVES.clear(); return; }

            int maxAge = MaceShockConfig.get().maxAge;
            Iterator<Wave> it = WAVES.iterator();
            while (it.hasNext()) {
                Wave w = it.next();
                if (w.age >= 0) tickWave(level, w);
                if (++w.age > maxAge) it.remove();
            }
        });
    }

    private static void tickWave(ClientLevel level, Wave w) {
        MaceShockConfig c = MaceShockConfig.get();

        double r = c.startRadius + w.age * c.speed;
        float t = Math.min(1f, (float) w.age / c.maxAge);
        float fade = 1f - t;

        int colA = MaceShockConfig.hue(c.hueA, c.saturation, c.brightness);
        int colB = MaceShockConfig.hue(c.hueB, c.saturation, c.brightness);
        int colC = MaceShockConfig.hue(c.hueC, c.saturation, c.brightness);
        int color;
        if (c.rainbow) {
            color = MaceShockConfig.hue((int) (c.hueA + w.age * c.rainbowSpeed), c.saturation, c.brightness);
        } else {
            color = t < 0.5f ? lerp(colA, colB, t * 2f) : lerp(colB, colC, (t - 0.5f) * 2f);
        }

        float size = (float) Math.max(0.3, Math.min(4.0, 1.9 * c.size * (1.0 - t * c.shrink)));
        DustParticleOptions dust = new DustParticleOptions(color, size);

        // --- кольцо ---
        for (int b = 0; b < c.thickness; b++) {
            double base = r - b * c.bandGap;
            if (base < 0.3) continue;

            int points = Math.max(24, (int) (2 * Math.PI * base * c.density));
            int step = (c.thin && t > 0.6f && b > 0) ? 2 : 1;

            for (int i = 0; i < points; i += step) {
                double a = (2 * Math.PI * i) / points;
                double cos = Math.cos(a), sin = Math.sin(a);

                // фаза: гребни по углу + бег по времени + закрутка по радиусу
                double phase = a * c.lobes + w.age * c.spin + base * c.twist * 3.0;
                double rr = base + Math.sin(phase) * c.radial * fade;
                double lift = (Math.sin(phase + 1.3) + 1.0) * 0.5 * c.amplitude * fade;

                double px = w.x + cos * rr;
                double pz = w.z + sin * rr;
                double py = w.y + 0.12 + lift;

                DustParticleOptions d = dust;
                if (c.rainbow) {
                    int hh = (int) (c.hueA + Math.toDegrees(a) + w.age * c.rainbowSpeed);
                    d = new DustParticleOptions(MaceShockConfig.hue(hh, c.saturation, c.brightness), size);
                }
                level.addParticle(d, px, py, pz, 0, 0.012, 0);

                if (b == 0) {
                    if (c.glow && i % 4 == 0) {
                        level.addParticle(ParticleTypes.END_ROD, px, py + 0.05, pz,
                                cos * 0.05, 0.02, sin * 0.05);
                    }
                    if (c.smoke && i % 3 == 0) {
                        level.addParticle(ParticleTypes.CLOUD, px, py, pz,
                                cos * 0.07, 0.03, sin * 0.07);
                    }
                    if (c.sparks && i % 5 == 0) {
                        level.addParticle(ParticleTypes.ELECTRIC_SPARK, px, py, pz,
                                cos * 0.12, 0.08, sin * 0.12);
                    }
                    if (c.debris && i % 6 == 0 && !w.ground.isAir()) {
                        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, w.ground),
                                px, w.y + 0.2, pz,
                                cos * 0.1, 0.18 + Math.random() * 0.15, sin * 0.1);
                    }
                }
            }
        }

        // --- лучи-трещины по земле ---
        if (c.rays > 0) {
            DustParticleOptions rd = new DustParticleOptions(color, Math.max(0.6f, size * 0.7f));
            for (int k = 0; k < c.rays; k++) {
                double ang = (2 * Math.PI * k) / c.rays + r * c.twist * 0.5;
                double cos = Math.cos(ang), sin = Math.sin(ang);
                for (double dd = Math.max(0.3, r - 1.0); dd <= r; dd += 0.25) {
                    level.addParticle(rd, w.x + cos * dd, w.y + 0.1, w.z + sin * dd, 0, 0.01, 0);
                }
            }
        }

        // --- центр: вспышка и столб ---
        if (w.main && w.age == 0 && c.center) {
            for (int i = 0; i < c.burst; i++) {
                double a = Math.random() * Math.PI * 2;
                double sp = 0.2 + Math.random() * 0.35;
                level.addParticle(ParticleTypes.CRIT, w.x, w.y + 0.2, w.z,
                        Math.cos(a) * sp, 0.2 + Math.random() * 0.3, Math.sin(a) * sp);
            }
            if (c.pillar) {
                DustParticleOptions pillar = new DustParticleOptions(colA,
                        (float) Math.max(0.5, Math.min(4.0, 2.2 * c.size)));
                int n = (int) (c.pillarHeight / 0.25);
                for (int k = 0; k < n; k++) {
                    level.addParticle(pillar,
                            w.x + (Math.random() - 0.5) * 0.5, w.y + k * 0.25, w.z + (Math.random() - 0.5) * 0.5,
                            0, 0.05, 0);
                }
            }
            if (c.smoke) {
                for (int i = 0; i < 10; i++) {
                    level.addParticle(ParticleTypes.POOF, w.x, w.y + 0.15, w.z,
                            (Math.random() - 0.5) * 0.4, 0.05, (Math.random() - 0.5) * 0.4);
                }
            }
        }
    }

    private static int lerp(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
