package com.starksolution.block.entity;

import com.starksolution.config.CommonConfig;
import com.starksolution.dressing.Fitter;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Dresses and undresses with the Mark I only, a turn of the crank at a time. Anybody can turn it for whoever stands in the frame. */
public class CrudeFrameBlockEntity extends StarkBlockEntity implements DropsContents {
    private static final int TICKS_PER_TURN = 8;
    private final SuitRack rack = new SuitRack(this::sync);
    private boolean undressing;
    private int turns;
    private long lastTurn = Long.MIN_VALUE / 2;

    public CrudeFrameBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRUDE_FRAME.get(), pos, state);
    }

    public InteractionResult use(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof SuitArmorItem item) {
            if (item.definition() != ModSuits.MARK_1) {
                this.say(player, "frame_only_mark_1");
            } else if (this.rack.insert(held)) {
                this.level.playSound(null, this.worldPosition, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 0.8F, 0.8F);
            } else {
                this.say(player, "case_mismatch");
            }

            return InteractionResult.SUCCESS;
        }

        if (!held.isEmpty()) {
            return InteractionResult.PASS;
        }

        Player pilot = this.pilot();
        if (player.isShiftKeyDown() && !this.rack.isEmpty()) {
            this.rack.takeAll().forEach(piece -> SuitDamage.giveOrDrop(player, piece));
        } else if (pilot == null) {
            this.say(player, "frame_step_in");
        } else {
            this.turn(player, pilot);
        }

        return InteractionResult.SUCCESS;
    }

    private void turn(Player player, Player pilot) {
        long now = this.level.getGameTime();
        if (now - this.lastTurn < TICKS_PER_TURN) {
            return;
        }

        SuitDefinition suit = ModSuits.MARK_1;
        int on = Fitter.on(pilot, suit);
        int missing = Fitter.missing(pilot, this.rack, suit);
        SuitDefinition worn = Fitter.suitOn(pilot);
        if (worn != null && worn != suit) {
            this.say(player, "platform_to_remove");
            return;
        }

        // Whole one way or the other: the next turn starts the opposite work.
        if (missing == 0) {
            this.undressing = true;
        } else if (on == 0) {
            this.undressing = false;
        }

        SuitPiece piece = next(this.undressing ? on : missing, this.undressing);
        if (piece == null) {
            this.say(player, "frame_load");
            return;
        }

        this.lastTurn = now;
        this.turns++;
        this.level.playSound(null, this.worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7F, 0.6F + 0.1F * (this.turns % 4));
        if (this.turns % CommonConfig.FRAME_TURNS.get() == 0) {
            boolean moved = this.undressing ? Fitter.detach(pilot, piece, this.rack::insert) : Fitter.attach(pilot, this.rack, suit, piece);
            if (moved) {
                Vec3 at = piece.anchor(pilot);
                ((ServerLevel)this.level).sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.15, 0.1, 0.15, 0.1);
                this.level.playSound(null, this.worldPosition, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 0.9F, 0.75F);
            }
        }

        this.sync();
    }

    @Nullable
    private static SuitPiece next(int mask, boolean last) {
        SuitPiece found = null;
        for (List<SuitPiece> step : Fitter.ORDER) {
            for (SuitPiece piece : step) {
                if ((mask & piece.bit()) != 0) {
                    if (!last) {
                        return piece;
                    }

                    found = piece;
                }
            }
        }

        return found;
    }

    @Nullable
    private Player pilot() {
        AABB area = new AABB(this.worldPosition).deflate(0.1, 0.0, 0.1);
        for (Player player : this.level.players()) {
            if (player.isAlive() && !player.isSpectator() && area.contains(player.position())) {
                return player;
            }
        }

        return null;
    }

    private void say(Player player, String key) {
        player.displayClientMessage(Component.translatable("message.starkarmory." + key), true);
    }

    public SuitRack rack() {
        return this.rack;
    }

    /** Angle of the crank in degrees. */
    public float crank(float partialTick) {
        float since = Math.min(1.0F, (this.level.getGameTime() - this.lastTurn + partialTick) / TICKS_PER_TURN);
        return (this.turns - 1 + since) * 90.0F;
    }

    @Override
    public void dropContents(Level level, BlockPos pos) {
        this.rack.takeAll().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.write(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.readClient(tag);
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        this.write(tag);
        tag.putLong("LastTurn", this.lastTurn);
    }

    private void write(CompoundTag tag) {
        CompoundTag suit = new CompoundTag();
        this.rack.save(suit);
        tag.put("Suit", suit);
        tag.putBoolean("Undressing", this.undressing);
        tag.putInt("Turns", this.turns);
    }

    @Override
    protected void readClient(CompoundTag tag) {
        this.rack.load(tag.getCompound("Suit"));
        this.undressing = tag.getBoolean("Undressing");
        this.turns = tag.getInt("Turns");
        this.lastTurn = tag.contains("LastTurn") ? tag.getLong("LastTurn") : Long.MIN_VALUE / 2;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).expandTowards(0.0, 1.5, 0.0).inflate(0.5, 0.0, 0.5);
    }
}
