package com.starksolution.block.entity;

import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.Level;
import com.starksolution.registry.ModBlocks;
import com.starksolution.block.AcheronLampBlock;
import com.starksolution.block.AcheronVaultBlock;
import com.starksolution.acheron.Feat;
import com.starksolution.acheron.AcheronBoss;
import com.starksolution.acheron.AcheronKind;
import com.starksolution.acheron.AcheronMob;
import com.starksolution.acheron.base.BaseKind;
import com.starksolution.config.CommonConfig;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModSounds;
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
    private static final int HIGH = 24;
    private BaseKind base = BaseKind.OUTPOST;
    private int arena = 8;
    @Nullable
    private UUID boss;
    private long readyAt;
    /** What the lamps show, and whether some were out of reach when it changed. */
    private boolean red;
    private boolean behind;
    /** Beaten, but the vault still has to open somewhere. */
    private boolean unsealing;

    public AcheronConsoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ACHERON_CONSOLE.get(), pos, state);
    }

    public void setup(BaseKind base, int arena) {
        this.base = base;
        this.arena = arena;
        this.setChanged();
    }

    /** Once a second: red lamps for as long as somebody here is looking for an intruder. */
    public static void tick(Level level, BlockPos pos, BlockState state, AcheronConsoleBlockEntity console) {
        if (level instanceof ServerLevel server && (server.getGameTime() + pos.hashCode()) % 20L == 0L) {
            boolean alarm = !server.getEntitiesOfClass(AcheronMob.class, console.around(), mob -> mob.isAlive() && mob.alerted()).isEmpty();
            if (alarm != console.red || console.behind) {
                console.red = alarm;
                console.behind = !change(server, pos, console.base.guarded(), ModBlocks.ACHERON_LAMP.get(), lamp -> lamp.setValue(AcheronLampBlock.ALARM, alarm));
                console.setChanged();
            }

            if (console.unsealing) {
                console.unseal(server);
            }
        }
    }

    /** And whoever is in the base hears of it. */
    private void open() {
        this.unsealing = true;
        for (ServerPlayer player : this.level.getEntitiesOfClass(ServerPlayer.class, this.around())) {
            player.displayClientMessage(Component.translatable("message.starkarmory.vault.open"), false);
        }
    }

    private AABB around() {
        return new AABB(this.worldPosition).inflate(this.base.guarded(), 22.0, this.base.guarded());
    }

    /** The boss has fallen: armour and doors of the vault are blocks like others from now on. What is not loaded yet follows later. */
    private void unseal(ServerLevel level) {
        boolean all = true;
        for (AcheronVaultBlock block : new AcheronVaultBlock[]{ModBlocks.ACHERON_VAULT.get(), ModBlocks.ACHERON_VAULT_DOOR.get()}) {
            all &= change(level, this.worldPosition, this.base.guarded(), block, state -> state.getValue(AcheronVaultBlock.SEALED) ? block.unsealed(state) : state);
        }

        if (all) {
            this.unsealing = false;
            this.setChanged();
        }
    }

    /** Every block of this kind around, where it is different from what it should be. False when part of the base is not loaded: that is for another time. */
    private static boolean change(ServerLevel level, BlockPos center, int reach, Block block, java.util.function.UnaryOperator<BlockState> to) {
        boolean all = true;
        BlockPos low = center.offset(-reach, -HIGH, -reach);
        BlockPos high = center.offset(reach, HIGH, reach);
        for (int cx = low.getX() >> 4; cx <= high.getX() >> 4; cx++) {
            for (int cz = low.getZ() >> 4; cz <= high.getZ() >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    all = false;
                    continue;
                }

                for (int cy = Math.max(level.getMinSection(), low.getY() >> 4); cy <= Math.min(level.getMaxSection() - 1, high.getY() >> 4); cy++) {
                    if (chunk.getSection(chunk.getSectionIndexFromSectionY(cy)).maybeHas(state -> state.is(block))) {
                        for (BlockPos at : BlockPos.betweenClosed(cx << 4, cy << 4, cz << 4, (cx << 4) + 15, (cy << 4) + 15, (cz << 4) + 15)) {
                            BlockState state = chunk.getBlockState(at);
                            if (state.is(block) && to.apply(state) != state) {
                                level.setBlock(at, to.apply(state), Block.UPDATE_CLIENTS);
                            }
                        }
                    }
                }
            }
        }

        return all;
    }

    /** Guards still standing around it. */
    public int guards() {
        return this.level == null
            ? 0
            : this.level.getEntitiesOfClass(AcheronMob.class, this.around(), mob -> mob.isAlive() && mob.defends()).size();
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
            this.open();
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

        if (this.base == BaseKind.STATION) {
            return AcheronKind.AUDITOR;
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
            this.open();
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
        tag.putBoolean("Red", this.red);
        tag.putBoolean("Behind", this.behind);
        tag.putBoolean("Unsealing", this.unsealing);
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
        this.red = tag.getBoolean("Red");
        this.behind = tag.getBoolean("Behind");
        this.unsealing = tag.getBoolean("Unsealing");
        this.boss = tag.hasUUID("Boss") ? tag.getUUID("Boss") : null;
    }
}
