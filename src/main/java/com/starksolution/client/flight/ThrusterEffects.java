package com.starksolution.client.flight;

import com.starksolution.client.ability.ActionPoses;
import com.starksolution.flight.FlightModifiers;
import com.starksolution.client.particle.ThrusterFlame;
import com.starksolution.flight.Jet;
import com.starksolution.flight.BodyFrame;
import com.starksolution.client.fx.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.client.ParticleStatus;
import com.starksolution.suit.SuitPoints;
import com.starksolution.entity.SuitShellEntity;
import net.minecraft.world.entity.LivingEntity;
import com.starksolution.config.ClientConfig;
import com.starksolution.flight.FlightState;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.SuitIntegrity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ThrusterEffects {
    private static final double EFFECT_RANGE_SQR = 9216.0;
    private static final double SPARK_RANGE_SQR = 1024.0;
    private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final double[] SLOT_HEIGHT = new double[]{1.6, 1.1, 0.6, 0.15};

    private ThrusterEffects() {
    }

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        Player viewer = mc.player;
        if (level != null && viewer != null) {
            boolean reduced = Fx.reduced();
            FlightVisuals.forEach(level, (playerx, entry) -> {
                ThrusterDetails.watch(level, playerx, entry);
                if (entry.state().thrusting() && !(playerx.distanceToSqr(viewer) > 9216.0)) {
                    if (!playerx.isInvisible()) {
                        boolean far = playerx instanceof SuitShellEntity && playerx.distanceToSqr(viewer) > 256.0;
                        spawnThrust(level, playerx, entry, reduced || far);
                    }
                }
            });
            FlightSoundController.tick(mc, level, viewer);
            ThrusterDetails.tick(level);
            SuitWater.tick(level, viewer);

            for (Player player : level.players()) {
                if (player.distanceToSqr(viewer) <= 1024.0 && !player.isInvisible()) {
                    spawnDamageSparks(level, player, reduced);
                }
            }
        }
    }

    public static void clear() {
        FlightSoundController.clear();
        ThrusterDetails.clear();
        SuitWater.clear();
    }

    /** One flame per nozzle, renewed every tick: a tick without it would be a flicker. */
    private static void spawnThrust(ClientLevel level, LivingEntity player, FlightVisuals.Entry entry, boolean reduced) {
        if (!allowed(player.position())) {
            return;
        }

        FlightState state = entry.state();
        WaterWash.tick(level, player, reduced || Fx.reduced(), state == FlightState.BOOST);
        boolean braking = state == FlightState.BRAKE;
        // The brake burns harder than anything else.
        float push = braking ? 1.5F : state == FlightState.BOOST ? 1.0F : 0.35F + 0.65F * entry.charge(1.0F);
        float speed = (float)Math.min(1.0, player.position().distanceTo(new Vec3(player.xo, player.yo, player.zo)));
        boolean single = FlightModifiers.megaThruster(player);
        float brake = entry.brake(1.0F);
        if (braking) {
            BrakeEffects.dust(level, player, level.random);
        }

        ThrusterDetails.thrust(level, player, state, push);
        boolean details = ClientConfig.THRUSTER_DETAILS.get();
        float heat = details && state == FlightState.BOOST ? 1.0F : 0.0F;
        BodyFrame body = FlightVisuals.frame(player, 1.0F);

        for (Jet jet : Jet.of(SuitPoints.of(player), ActionPoses.burning(player), single, entry.stretch(1.0F), brake)) {
            float length;
            float radius;
            switch (jet.nozzle()) {
                case BOOT -> {
                    length = (0.4F + 1.5F * push + 0.4F * speed) * (single ? 1.4F : 1.0F);
                    radius = single ? 0.21F : 0.135F;
                }
                case BACK -> {
                    length = 0.25F + 0.75F * push;
                    radius = 0.09F;
                }
                default -> {
                    length = 0.25F + 0.4F * push * (1.0F + brake);
                    radius = 0.085F;
                }
            }

            if (underWater(level, body, jet, length)) {
                continue;
            }

            Minecraft.getInstance().particleEngine.add(new ThrusterFlame(level, player, jet, length, radius, reduced ? 0.12F : 0.035F, heat, details));
        }
    }

    /** Under water the jets make bubbles and boil it instead of burning. */
    private static boolean underWater(ClientLevel level, BodyFrame body, Jet jet, float length) {
        if (!ClientConfig.WATER_DETAILS.get()) {
            return false;
        }

        Vec3 from = body.point(jet.at());
        if (!level.getFluidState(BlockPos.containing(from)).is(FluidTags.WATER)) {
            return false;
        }

        Vec3 way = body.direction(jet.out());
        RandomSource random = level.random;
        int count = Fx.reduced() ? 1 : 3;
        for (int i = 0; i < count; i++) {
            double along = random.nextDouble() * length;
            Vec3 at = from.add(way.scale(along));
            Vec3 speed = way.scale(0.12 + random.nextDouble() * 0.1);
            level.addParticle(ParticleTypes.BUBBLE, at.x, at.y, at.z, speed.x, speed.y + 0.04, speed.z);
        }

        if (random.nextInt(Fx.reduced() ? 8 : 3) == 0) {
            level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, from.x, from.y, from.z, 0.0, 0.05, 0.0);
        }

        return true;
    }

    /** What the game asks before showing a particle: the settings, and the distance. */
    private static boolean allowed(Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        return mc.options.particles().get() != ParticleStatus.MINIMAL && mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(at) <= EFFECT_RANGE_SQR;
    }

    private static void spawnDamageSparks(ClientLevel level, Player player, boolean reduced) {
        RandomSource random = level.random;
        int chance = reduced ? 30 : 10;

        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            ItemStack stack = player.getItemBySlot(ARMOR_SLOTS[i]);
            if (stack.getItem() instanceof SuitArmorItem && !(SuitIntegrity.ratio(stack) >= 0.2F) && random.nextInt(chance) == 0) {
                double x = player.getX() + (random.nextDouble() - 0.5) * 0.6;
                double y = player.getY() + SLOT_HEIGHT[i] + (random.nextDouble() - 0.5) * 0.3;
                double z = player.getZ() + (random.nextDouble() - 0.5) * 0.6;
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, random.nextGaussian() * 0.1, random.nextDouble() * 0.1, random.nextGaussian() * 0.1);
                if (random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.02, 0.0);
                }
            }
        }
    }
}
