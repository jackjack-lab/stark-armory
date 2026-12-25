package com.starkarmory.block.entity;

import com.starkarmory.acheron.Feat;
import com.starkarmory.acheron.AcheronBoss;
import com.starkarmory.acheron.AcheronKind;
import com.starkarmory.acheron.AcheronMob;
import com.starkarmory.acheron.base.BaseKind;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.registry.ModBlockEntities;
import com.starkarmory.registry.ModEntities;
import com.starkarmory.registry.ModSounds;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class AcheronConsoleBlockEntity extends BlockEntity {
    /** From the console to the farthest guard of the largest plan, with some room to walk. */
    private static final double GUARDED = 36.0;
    private BaseKind base = BaseKind.OUTPOST;
    private int arena = 8;
    @Nullable
    private UUID boss;
    private long readyAt;

    public AcheronConsoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ACHERON_CONSOLE.get(), pos, state);
    }

    public void setup(BaseKind base, int arena) {
        this.base = base;
        this.arena = arena;
        this.setChanged();
    }

    /** Guards still standing around it. */
    public int guards() {
        return this.level == null
            ? 0
            : this.level.getEntitiesOfClass(AcheronMob.class, new AABB(this.worldPosition).inflate(GUARDED, 22.0, GUARDED), mob -> mob.isAlive() && mob.defends()).size();
    }

    public void use(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int guards = this.guards();
        if (guards > 0) {
            this.tell(player, Component.translatable("message.starkarmory.console.guarded", guards));
        } else if (this.base == BaseKind.OUTPOST && level.getDifficulty() == Difficulty.PEACEFUL) {
            // Nobody to beat, and nobody to keep the archives closed.
            this.tell(player, Component.translatable("message.starkarmory.console.copied"));
            level.playSound(null, this.worldPosition, ModSounds.DRONE_LINK.get(), SoundSource.BLOCKS, 1.0F, 0.9F);
            Feat.record(level, player.position(), Feat.OUTPOST, player.getUUID());
        } else {
            this.wake(player);
        }
    }

    /** The boss of this base, awake; null when it can not be woken now. */
    @Nullable
    public AcheronBoss wake(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            this.tell(player, Component.translatable("message.starkarmory.console.peaceful"));
        } else if (this.boss != null && level.getEntity(this.boss) != null) {
            this.tell(player, Component.translatable("message.starkarmory.console.awake"));
        } else if (now < this.readyAt) {
            this.tell(player, Component.translatable("message.starkarmory.console.resting", (this.readyAt - now + 1199L) / 1200L));
        } else {
            BlockPos at = this.worldPosition.offset(0, 0, this.arena);
            if (ModEntities.acheron(this.next(player)).create(level) instanceof AcheronBoss woken) {
                woken.moveTo(at.getX() + 0.5, at.getY() + (woken.isNoGravity() ? 4.0 : 0.0), at.getZ() + 0.5, 0.0F, 0.0F);
                woken.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
                woken.setPersistenceRequired();
                woken.wake(at, this.worldPosition, (int)level.players().stream().filter(other -> !other.isSpectator() && other.position().distanceTo(at.getCenter()) < AcheronBoss.ARENA).count());
                level.addFreshEntity(woken);
                level.playSound(null, at, ModSounds.BOSS_PHASE.get(), SoundSource.HOSTILE, 2.0F, 0.8F);
                this.boss = woken.getUUID();
                this.setChanged();
                return woken;
            }
        }

        return null;
    }

    /** The platform has two masters: the Auditor shows up only for whoever has beaten Flock. */
    private AcheronKind next(ServerPlayer player) {
        if (this.base == BaseKind.OUTPOST) {
            return AcheronKind.CASTELLAN;
        }

        if (this.base == BaseKind.FACTORY) {
            return AcheronKind.SMELTER;
        }

        if (!Feat.has(player, Feat.FLOCK)) {
            return AcheronKind.FLOCK;
        }

        return !Feat.has(player, Feat.AUDITOR) || player.getRandom().nextBoolean() ? AcheronKind.AUDITOR : AcheronKind.FLOCK;
    }

    public void asleep(boolean beaten) {
        this.boss = null;
        if (beaten && this.level != null) {
            this.level.playSound(null, this.worldPosition, ModSounds.DRONE_LINK.get(), SoundSource.BLOCKS, 1.0F, 0.9F);
            this.readyAt = this.level.getGameTime() + CommonConfig.BOSS_REST_MINUTES.get() * 1200L;
        }

        this.setChanged();
    }

    private void tell(ServerPlayer player, Component text) {
        player.displayClientMessage(text, true);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("Base", this.base.name());
        tag.putInt("Arena", this.arena);
        tag.putLong("ReadyAt", this.readyAt);
        if (this.boss != null) {
            tag.putUUID("Boss", this.boss);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        try {
            this.base = BaseKind.valueOf(tag.getString("Base"));
        } catch (IllegalArgumentException unknown) {
            this.base = BaseKind.OUTPOST;
        }

        this.arena = tag.getInt("Arena");
        this.readyAt = tag.getLong("ReadyAt");
        this.boss = tag.hasUUID("Boss") ? tag.getUUID("Boss") : null;
    }
}
