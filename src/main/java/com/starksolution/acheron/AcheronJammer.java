package com.starksolution.acheron;

import com.starksolution.config.CommonConfig;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.network.HudMessagePacket;
import com.starksolution.network.ModNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** A mast that drinks the power of every suit around while the base is on the alert. Flock uses it to feed the swarm. */
public class AcheronJammer extends AcheronMob implements AcheronMachine {
    public static final double RADIUS = 14.0;
    private int off;

    public AcheronJammer(EntityType<? extends AcheronJammer> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.JAMMER;
    }

    @Override
    protected void registerGoals() {
        this.seekPlayers();
    }

    @Override
    protected boolean inView(LivingEntity who) {
        return false;
    }

    @Override
    public void disrupt(int ticks) {
        this.off = ticks;
    }

    @Override
    public boolean disrupted() {
        return this.off > 0;
    }

    /** Both sides know: whether it works shows. */
    public boolean jamming() {
        return this.isAlive() && this.stance() == OPEN;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.setDeltaMovement(0.0, Math.min(0.0, this.getDeltaMovement().y), 0.0);
        if (this.off > 0) {
            this.off--;
        }

        this.stance(this.off == 0 && (this.alerted() || this.servant()) ? OPEN : REST);
        if (!this.jamming()) {
            return;
        }

        ServerLevel level = (ServerLevel)this.level();
        if (this.tickCount % 30 == 0) {
            AcheronBoss.ring(level, ParticleTypes.ELECTRIC_SPARK, this.position(), 3.0);
        }

        if (this.tickCount % 10 == 0 && !this.servant()) {
            for (ServerPlayer player : level.getPlayers(other -> other.isAlive() && other.distanceToSqr(this) < RADIUS * RADIUS && this.foe(other))) {
                this.drain(level, player);
            }
        }
    }

    private void drain(ServerLevel level, ServerPlayer player) {
        int power = SuitEnergy.get(player);
        float ratio = SuitEnergy.ratio(player);
        if (power <= 0 || ratio <= 0.0F) {
            return;
        }

        SuitEnergy.extract(player, (int)Math.ceil(power / ratio * CommonConfig.ACHERON_JAMMER_DRAIN.get() / 200.0), false);
        if (this.tickCount % 60 == 0) {
            AcheronBoss.line(level, ParticleTypes.ELECTRIC_SPARK, player.position().add(0.0, 1.0, 0.0), this.position().add(0.0, 2.6, 0.0), 0.8);
            ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.jammed"), true));
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }
}
