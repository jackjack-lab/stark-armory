package com.starksolution.acheron;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.entity.MicroMissileEntity;
import com.starksolution.network.HudMessagePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModSounds;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Files every ability used against it and gives back the last one. Whoever repeats an ability hits it with
 * something already on file: hardly any damage until they use another.
 */
public class AcheronAuditor extends AcheronBoss {
    public static final float FILED = 0.25F;
    private static final int TELL = 18;
    private static final int CAST_TICKS = 260;
    private static final int DASH = 14;
    private static final int GUARD_TICKS = 60;
    private static final double PULSE = 6.5;
    private static final double BEAM = 30.0;
    private final Map<UUID, Entry> files = new HashMap<>();
    /** The latest abilities, the newest first. */
    private final Deque<CopyStyle> memory = new ArrayDeque<>();
    private final Deque<CopyStyle> queue = new ArrayDeque<>();
    @Nullable
    private Ability last;
    @Nullable
    private CopyStyle acting;
    private int act;
    private int next = 60;
    private int guard;
    private int nextCast;
    /** Which side of the target a shade takes, counted from the original. */
    private int place;
    private boolean hit;
    private Vec3 aim = Vec3.ZERO;

    private record Entry(Ability ability, int times) {
    }

    public AcheronAuditor(EntityType<? extends AcheronAuditor> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.AUDITOR;
    }

    @Override
    protected Feat feat() {
        return Feat.AUDITOR;
    }

    @Override
    protected boolean flies() {
        return true;
    }

    @Override
    protected void registerGoals() {
        this.seekPlayers();
    }

    /** Every ability a player uses passes from here. */
    public static void witness(ServerPlayer player, Ability ability) {
        for (AcheronAuditor auditor : player.level().getEntitiesOfClass(AcheronAuditor.class, player.getBoundingBox().inflate(ARENA))) {
            auditor.file(player, ability);
        }
    }

    public void file(ServerPlayer player, Ability ability) {
        if (this.servant()) {
            return;
        }

        Entry before = this.files.get(player.getUUID());
        int times = before != null && before.ability == ability ? before.times + 1 : 1;
        this.files.put(player.getUUID(), new Entry(ability, times));
        this.last = ability;
        this.memory.addFirst(CopyStyle.of(ability));
        while (this.memory.size() > 3) {
            this.memory.removeLast();
        }

        if (times == 2) {
            ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.filed", ability.displayName()), true));
        }
    }

    public boolean onFile(@Nullable UUID player) {
        Entry entry = player == null ? null : this.files.get(player);
        return entry != null && entry.times > 1;
    }

    public java.util.List<AcheronAuditor> shades() {
        return this.level().getEntitiesOfClass(AcheronAuditor.class, this.getBoundingBox().inflate(40.0), other -> other != this && other.isAlive() && other.serves(this));
    }

    /** Two copies on paper, and nobody knows where the original stands. */
    private void cast(ServerLevel level) {
        this.shades().forEach(AcheronMob::discard);
        this.nextCast = CAST_TICKS;
        Vec3 center = this.position();
        int own = this.random.nextInt(3);
        for (int i = 0; i < 3; i++) {
            Vec3 at = center.add(Vec3.directionFromRotation(0.0F, i * 120.0F).scale(4.0));
            boolean free = level.noCollision(this, this.getDimensions(this.getPose()).makeBoundingBox(at));
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.4, at.z, 20, 0.4, 1.0, 0.4, 0.04);
            if (i == own) {
                if (free) {
                    this.teleportTo(at.x, at.y, at.z);
                }

                continue;
            }

            AcheronAuditor shade = ModEntities.ACHERON_AUDITOR.get().create(level);
            shade.moveTo(free ? at : center);
            shade.place = i < own ? i + 1 : i;
            shade.serve(this);
            shade.memory.addAll(this.memory);
            shade.last = this.last;
            shade.bar.setVisible(false);
            level.addFreshEntity(shade);
        }
    }

    /** Paper cuts less deep. */
    @Override
    protected float power(float base) {
        return super.power(base) * (this.servant() ? 0.4F : 1.0F);
    }

    @Override
    protected void arrive(ServerLevel level, int left) {
        double radius = 0.6 + 5.0 * left / ENTRANCE;
        for (int i = 0; i < 4; i++) {
            double turn = left * 0.25 + i * Math.PI / 2.0;
            level.sendParticles(ParticleTypes.END_ROD, this.getX() + Math.cos(turn) * radius, this.getY() + 2.8 * left / ENTRANCE, this.getZ() + Math.sin(turn) * radius, 1, 0.0, 0.0, 0.0, 0.0);
        }

        if (left == 0) {
            this.playSound(ModSounds.SHIELD_BREAK.get(), 1.4F, 1.3F);
        }
    }

    /** Page after page, until nothing is left of it. */
    @Override
    protected void fall(ServerLevel level, int age) {
        level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(0.5), this.getZ(), 5, 0.4, 0.9, 0.4, 0.06);
        level.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY(0.5), this.getZ(), 5, 0.4, 0.9, 0.4, 0.0);
        this.setDeltaMovement(0.0, 0.03, 0.0);
    }

    /** Its seal comes down three times, always where one stands. */
    @Override
    public void heavy(ServerLevel level, LivingEntity target) {
        this.barrage(target, 1 + this.phase(), 13, () -> this.drop(target.position(), 22, 14.0, 2.8, 8.0F, ParticleTypes.ENCHANTED_HIT));
    }

    @Override
    protected boolean busy() {
        return this.acting != null;
    }

    @Nullable
    public CopyStyle copying() {
        return this.memory.peekFirst();
    }

    @Override
    protected void entered(ServerLevel level, int phase) {
        this.acting = null;
        this.queue.clear();
        if (phase == PHASES && !this.servant()) {
            this.cast(level);
        }
    }

    @Override
    protected void fight(ServerLevel level, LivingEntity target) {
        if (this.guard > 0) {
            this.guard--;
        }

        if (this.phase() == PHASES && !this.servant() && this.acting == null && this.shades().isEmpty() && --this.nextCast <= 0) {
            this.cast(level);
        }

        if (this.acting != null) {
            this.perform(level, target);
            return;
        }

        this.stance(this.guard > 0 ? OPEN : REST);
        AcheronBoss original = this.master();
        Vec3 side = (original == null ? this : original).position().subtract(target.position()).multiply(1.0, 0.0, 1.0).yRot(this.place * Mth.TWO_PI / 3.0F);
        Vec3 around = side.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : side.normalize().yRot(0.25F);
        double height = Math.max(this.post().getY() + 0.4, target.getY() - 0.5);
        this.steer(new Vec3(target.getX() + around.x * 7.0, height, target.getZ() + around.z * 7.0), 0.3 + 0.04 * this.phase(), 0.12);
        this.face(middle(target));
        if (--this.next > 0) {
            return;
        }

        if (this.queue.isEmpty()) {
            CopyStyle copy = this.memory.peekFirst();
            if (copy == null) {
                this.queue.add(CopyStyle.BOLT);
            } else if (this.phase() == 3) {
                // The whole file, one page after the other.
                this.queue.addAll(this.memory);
            } else {
                for (int i = 0; i < this.phase(); i++) {
                    this.queue.add(copy);
                }
            }
        }

        this.acting = this.queue.poll();
        this.act = 0;
        this.hit = false;
        this.next = this.queue.isEmpty() ? 75 - 12 * this.phase() : 10;
        this.stance(this.acting == CopyStyle.PULSE ? RAISE : AIM);
        this.playSound(ModSounds.ACHERON_ALARM.get(), 0.8F, 1.7F);
    }

    private void perform(ServerLevel level, LivingEntity target) {
        this.act++;
        boolean telling = this.act < TELL;
        if (this.acting != CopyStyle.RAM || telling) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.75));
        }

        Vec3 chest = this.position().add(0.0, this.getBbHeight() * 0.65, 0.0);
        if (this.act < TELL - 5) {
            // From here to the blow there are five ticks to move away.
            this.aim = middle(target).subtract(chest).normalize();
            this.face(middle(target));
        }

        switch (this.acting) {
            case BOLT -> {
                if (this.act >= 6 && this.act % 5 == 0) {
                    this.bolt(this.muzzle(), middle(target), 4.0F, 0.3F, 0.04);
                }

                this.done(this.act >= 10 + 5 * this.phase());
            }
            case BEAM -> {
                Vec3 end = AbilityTargets.beamEnd(level, this, chest, this.aim, BEAM);
                if (telling) {
                    if (this.act % 3 == 0) {
                        line(level, ParticleTypes.WITCH, chest, end, 1.2);
                    }
                } else if (this.act % 2 == 0) {
                    line(level, ParticleTypes.END_ROD, chest, end, 0.5);
                    if (this.act == TELL) {
                        this.playSound(ModSounds.UNIBEAM.get(), 1.4F, 0.8F);
                        for (LivingEntity victim : AbilityTargets.alongBeam(level, this, chest, end, 0.5)) {
                            this.strike(victim, ModDamageTypes.source(level, ModDamageTypes.UNIBEAM, this, this), 11.0F);
                        }
                    }
                }

                this.done(this.act >= TELL + 8);
            }
            case MISSILES -> {
                if (this.act >= 8 && this.act % 4 == 0) {
                    double turn = this.random.nextDouble() * Math.PI * 2.0;
                    level.addFreshEntity(
                        MicroMissileEntity.create(level, this, chest.add(0.0, 0.8, 0.0), new Vec3(Math.cos(turn) * 0.4, 0.5, Math.sin(turn) * 0.4), target, middle(target), this.power(4.0F), 1.4F)
                            .flight(8, 0.16F, 1.1F, 0.09F)
                    );
                    this.playSound(ModSounds.MISSILE_LAUNCH.get(), 1.0F, 0.9F);
                }

                this.done(this.act >= 8 + 4 * (2 + this.phase()));
            }
            case RAM -> {
                if (telling) {
                    if (this.act % 3 == 0) {
                        line(level, ParticleTypes.WITCH, chest, chest.add(this.aim.scale(14.0)), 1.0);
                    }
                } else {
                    this.setDeltaMovement(this.aim.scale(1.1));
                    if (!this.hit) {
                        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.8))) {
                            if (this.foe(victim)) {
                                this.hit = true;
                                this.strike(victim, this.damageSources().mobAttack(this), 9.0F);
                                fling(victim, this.aim.x * 0.9, 0.35, this.aim.z * 0.9);
                            }
                        }
                    }
                }

                this.done(this.act >= TELL + DASH);
            }
            case PULSE -> {
                ring(level, telling ? ParticleTypes.WITCH : ParticleTypes.END_ROD, this.position(), telling ? PULSE : PULSE * Math.min(1.0, (this.act - TELL + 1) / 4.0));
                if (this.act == TELL) {
                    this.playSound(ModSounds.SHIELD_BREAK.get(), 1.4F, 0.7F);
                    this.quake(this.position(), PULSE, PULSE * 0.7, 8.0F);
                }

                this.done(this.act >= TELL + 5);
            }
            case GUARD -> {
                this.guard = GUARD_TICKS;
                ring(level, ParticleTypes.END_ROD, this.position().add(0.0, 1.0, 0.0), 1.6);
                this.done(true);
            }
        }
    }

    private void done(boolean over) {
        if (over) {
            this.acting = null;
            this.stance(REST);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level() instanceof ServerLevel level && this.servant()) {
            if (source.getEntity() instanceof AcheronMob || amount <= 0.0F) {
                return false;
            }

            level.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY(0.5), this.getZ(), 40, 0.4, 1.0, 0.4, 0.0);
            this.playSound(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 2.0F, 0.6F);
            this.discard();
            return true;
        }

        if (!this.level().isClientSide) {
            if (this.guard > 0) {
                amount *= 0.4F;
            }

            if (source.getEntity() != null && this.onFile(source.getEntity().getUUID())) {
                amount *= FILED;
                this.playSound(ModSounds.SHIELD_HIT.get(), 0.7F, 1.4F);
            }
        }

        return super.hurt(source, amount);
    }

    @Override
    protected Component title() {
        return this.last == null ? this.getDisplayName() : Component.translatable("boss.starkarmory.copying", this.getDisplayName(), this.last.displayName());
    }
}
