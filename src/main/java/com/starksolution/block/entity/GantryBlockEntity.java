package com.starksolution.block.entity;

import com.starksolution.ability.AbilityTuning;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public class GantryBlockEntity extends StarkBlockEntity implements DropsContents {
    public static final int EVENT_STEP = 1;
    public static final int STEP_TICKS = 14;
    private static final EquipmentSlot[] DRESS_ORDER = new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    private static final EquipmentSlot[] UNDRESS_ORDER = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int STAND_TICKS = 20;
    private static final int CROUCH_TICKS = 30;
    private final SuitRack rack = new SuitRack(this::sync);
    @Nullable
    private UUID occupant;
    @Nullable
    private UUID served;
    private int standTicks;
    private double lastX;
    private double lastZ;
    private int step = -1;
    private int stepTicks;
    private boolean undressing;
    @Nullable
    private SuitDefinition undressSuit;
    private long lastStepTime = -100L;
    private int lastStepSlot;

    public GantryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GANTRY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GantryBlockEntity gantry) {
        gantry.tick(level);
    }

    private void tick(Level level) {
        Player player = this.playerOnPlatform(level);
        if (player == null) {
            this.served = null;
        }

        if (this.step >= 0) {
            if (player == null || !player.getUUID().equals(this.occupant)) {
                this.stop();
            } else if (--this.stepTicks <= 0) {
                this.advance(level, player);
            }
        } else if (player != null && !player.getUUID().equals(this.served)) {
            boolean still = Math.abs(player.getX() - this.lastX) < 0.02 && Math.abs(player.getZ() - this.lastZ) < 0.02;
            this.lastX = player.getX();
            this.lastZ = player.getZ();
            this.standTicks = still ? this.standTicks + 1 : 0;
            if (this.rack.isComplete() && this.standTicks >= 20) {
                this.start(player, false);
            } else if (this.rack.isEmpty() && player.isShiftKeyDown() && this.standTicks >= 30 && SuitCapabilities.wornSuit(player) != null) {
                this.start(player, true);
            }
        } else {
            this.standTicks = 0;
        }
    }

    @Nullable
    private Player playerOnPlatform(Level level) {
        AABB area = new AABB(this.worldPosition).deflate(0.15, 0.0, 0.15).move(0.0, 0.1, 0.0);
        List<Player> players = level.getEntitiesOfClass(Player.class, area, p -> p.isAlive() && !p.isSpectator());
        return players.isEmpty() ? null : players.get(0);
    }

    private void start(Player player, boolean undress) {
        this.occupant = player.getUUID();
        this.undressing = undress;
        this.undressSuit = undress ? SuitCapabilities.wornSuit(player) : null;
        this.step = 0;
        this.stepTicks = 10;
        player.displayClientMessage(Component.translatable(undress ? "message.starkarmory.gantry_undress" : "message.starkarmory.gantry_dress"), true);
    }

    private void advance(Level level, Player player) {
        EquipmentSlot slot = (this.undressing ? UNDRESS_ORDER : DRESS_ORDER)[this.step];
        boolean moved = this.undressing
            ? this.undressSuit != null && this.rack.undressPiece(player, slot, this.undressSuit)
            : this.rack.dressPiece(player, slot);
        if (moved) {
            level.playSound((Player)null, this.worldPosition, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 1.0F, 0.9F + this.step * 0.05F);
            level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 1, SuitRack.index(slot));
            if (level instanceof ServerLevel server) {
                double y = player.getY() + switch (slot) {
                    case HEAD -> 1.7;
                    case CHEST -> 1.2;
                    case LEGS -> 0.7;
                    default -> 0.2;
                };
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), y, player.getZ(), 12, 0.3, 0.1, 0.3, 0.05);
            }
        }

        this.step++;
        SuitDefinition worn = SuitArmorItem.suitIn(player, slot);
        this.stepTicks = worn == null ? STEP_TICKS : Math.round(STEP_TICKS * AbilityTuning.passive(worn, "assembly_time", 1.0F));
        if (this.step >= DRESS_ORDER.length) {
            this.served = this.occupant;
            this.stop();
        }
    }

    private void stop() {
        this.step = -1;
        this.occupant = null;
        this.undressSuit = null;
        this.standTicks = 0;
    }

    public InteractionResult use(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof SuitArmorItem) {
            if (this.rack.insert(held)) {
                this.level.playSound((Player)null, this.worldPosition, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 0.8F, 1.1F);
            } else {
                player.displayClientMessage(Component.translatable("message.starkarmory.case_mismatch"), true);
            }

            return InteractionResult.SUCCESS;
        } else {
            if (!held.isEmpty()) {
                return InteractionResult.PASS;
            }

            if (player.isShiftKeyDown() && !this.rack.isEmpty() && this.step < 0) {
                for (ItemStack piece : this.rack.takeAll()) {
                    SuitDamage.giveOrDrop(player, piece);
                }

                return InteractionResult.SUCCESS;
            } else {
                player.displayClientMessage(
                    Component.translatable(this.rack.isComplete() ? "message.starkarmory.gantry_step_on" : "message.starkarmory.gantry_load"), true
                );
                return InteractionResult.SUCCESS;
            }
        }
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == 1) {
            if (this.level != null && this.level.isClientSide) {
                this.lastStepTime = this.level.getGameTime();
                this.lastStepSlot = param;
            }

            return true;
        } else {
            return super.triggerEvent(id, param);
        }
    }

    public SuitRack rack() {
        return this.rack;
    }

    public long lastStepTime() {
        return this.lastStepTime;
    }

    public int lastStepSlot() {
        return this.lastStepSlot;
    }

    @Override
    public void dropContents(Level level, BlockPos pos) {
        for (ItemStack stack : this.rack.takeAll()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag suit = new CompoundTag();
        this.rack.save(suit);
        tag.put("Suit", suit);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.rack.load(tag.getCompound("Suit"));
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        CompoundTag suit = new CompoundTag();
        this.rack.save(suit);
        tag.put("Suit", suit);
    }

    @Override
    protected void readClient(CompoundTag tag) {
        this.rack.load(tag.getCompound("Suit"));
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(1.0, 0.0, 1.0).expandTowards(0.0, 2.0, 0.0);
    }
}
