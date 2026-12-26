package com.starksolution.block.entity;

import net.minecraftforge.items.ItemHandlerHelper;
import java.util.List;
import java.util.ArrayList;
import com.starksolution.research.MaterialCost;
import com.starksolution.block.StarkWorkbenchBlock;
import com.starksolution.menu.StarkWorkbenchMenu;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.research.Fabrication;
import com.starksolution.research.Materials;
import com.starksolution.research.Research;
import com.starksolution.research.ResearchProject;
import com.starksolution.research.ResearchProjects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class StarkWorkbenchBlockEntity extends StarkBlockEntity implements MenuProvider, DropsContents {
    public static final int INPUTS = 9;
    public static final int OUTPUT = 9;
    public static final int DATA_PROGRESS = 0;
    public static final int DATA_SECONDS = 1;
    public static final int DATA_PROJECT = 2;
    public static final int DATA_COUNT = 3;
    public static final int ACTION_SELECT = 0;
    public static final int ACTION_RESEARCH = 1;
    public static final int ACTION_FABRICATE = 2;
    private final ItemStackHandler items = new ItemStackHandler(10) {
        @Override
        protected void onContentsChanged(int slot) {
            StarkWorkbenchBlockEntity.this.setChanged();
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot != 9;
        }
    };
    private final LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> this.items);
    @Nullable
    private ResourceLocation active;
    @Nullable
    private UUID researcher;
    private int progress;
    private int total;
    private String hologram = "";
    private boolean researchingOnClient;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> StarkWorkbenchBlockEntity.this.total == 0
                    ? 0
                    : (int)(1000L * StarkWorkbenchBlockEntity.this.progress / StarkWorkbenchBlockEntity.this.total);
                case 1 -> Math.min(32767, Math.max(0, StarkWorkbenchBlockEntity.this.total - StarkWorkbenchBlockEntity.this.progress) / 20);
                case 2 -> StarkWorkbenchBlockEntity.this.active == null ? 0 : StarkWorkbenchBlockEntity.this.activeIndex() + 1;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public StarkWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STARK_WORKBENCH.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StarkWorkbenchBlockEntity bench) {
        bench.tick();
    }

    private void tick() {
        if (this.active != null) {
            if (++this.progress >= this.total) {
                this.complete();
            } else if (this.progress % 20 == 0) {
                this.setChanged();
            }
        }
    }

    private void complete() {
        ResearchProject project = ResearchProjects.get(this.active);
        if (project != null && this.researcher != null && this.level != null && this.level.getServer() != null) {
            Research.unlock(this.level.getServer(), this.researcher, project);
        }

        if (this.level != null) {
            this.level.playSound((Player)null, this.worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.8F, 1.3F);
        }

        this.active = null;
        this.researcher = null;
        this.progress = 0;
        this.total = 0;
        this.sync();
    }

    public boolean crude() {
        return this.getBlockState().getBlock() instanceof StarkWorkbenchBlock block && block.crude();
    }

    public ItemStackHandler items() {
        return this.items;
    }

    public ContainerData data() {
        return this.data;
    }

    public String hologram() {
        return this.hologram;
    }

    public boolean researching() {
        return this.active != null || this.researchingOnClient;
    }

    private int activeIndex() {
        ResearchProject project = this.active == null ? null : ResearchProjects.get(this.active);
        return project == null ? -1 : ResearchProjects.index(project);
    }

    public void handleButton(ServerPlayer player, ResearchProject project, int action) {
        if (!this.crude() || project.crude()) {
            if (action == 0) {
                this.select(project);
            } else if (action == 1) {
                this.startResearch(player, project);
            } else {
                this.fabricate(player, project, action - 2);
            }
        }
    }

    private void select(ResearchProject project) {
        String suit = project.suit() == null ? "" : project.suit().id();
        if (!suit.equals(this.hologram)) {
            this.hologram = suit;
            this.sync();
        }
    }

    private void startResearch(ServerPlayer player, ResearchProject project) {
        if (this.active != null) {
            tell(player, "message.starkarmory.bench_busy");
        } else if (!Research.canResearch(Research.unlocked(player), project)) {
            tell(player, "message.starkarmory.research_locked");
        } else if (!player.getAbilities().instabuild && (this.gather(player, project.cost()) < 0 || !Materials.consume(this.items, 0, 9, project.cost()))) {
            return;
        } else {
            this.active = project.id();
            this.researcher = player.getUUID();
            this.progress = 0;
            this.total = project.ticks();
            this.select(project);
            player.level().playSound((Player)null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.5F);
            this.sync();
        }
    }

    private void fabricate(ServerPlayer player, ResearchProject project, int index) {
        if (index >= 0 && index < project.fabrications().size()) {
            boolean creative = player.getAbilities().instabuild;
            if (!creative && !Research.isUnlocked(player, project)) {
                tell(player, "message.starkarmory.not_researched");
            } else {
                Fabrication fabrication = project.fabrications().get(index);
                ItemStack result = fabrication.create();
                ItemStack output = this.items.getStackInSlot(9);
                boolean fits = output.isEmpty()
                    || ItemStack.isSameItemSameTags(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize();
                if (!fits) {
                    tell(player, "message.starkarmory.output_full");
                } else {
                    if (!creative) {
                        int moved = this.gather(player, fabrication.cost().get());
                        if (moved > 0) {
                            // First they are seen on the bench, the next click builds.
                            player.displayClientMessage(Component.translatable("message.starkarmory.materials_ready", fabrication.name()), true);
                        }

                        if (moved != 0 || !Materials.consume(this.items, 0, 9, fabrication.cost().get())) {
                            return;
                        }
                    }

                    if (!output.isEmpty()) {
                        result.grow(output.getCount());
                    }

                    this.items.setStackInSlot(9, result);
                    player.level().playSound((Player)null, this.worldPosition, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8F, 1.2F);
                }
            }
        }
    }

    /**
     * Brings what is missing on the bench from the bag, all of it or nothing, and says what there is not.
     *
     * @return how many items moved, or -1 if they are not all there
     */
    private int gather(ServerPlayer player, List<MaterialCost> costs) {
        Inventory bag = player.getInventory();
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < INPUTS; i++) {
            stacks.add(this.items.getStackInSlot(i));
        }

        stacks.addAll(bag.items);
        int[] taken = Materials.allocate(stacks, costs);
        if (taken == null) {
            player.displayClientMessage(Component.translatable("message.starkarmory.missing_list", Materials.missing(stacks, costs)), true);
            return -1;
        }

        List<ItemStack> coming = new ArrayList<>();
        int moved = 0;
        for (int i = 0; i < bag.items.size(); i++) {
            if (taken[INPUTS + i] > 0) {
                coming.add(bag.removeItem(i, taken[INPUTS + i]));
                moved += taken[INPUTS + i];
            }
        }

        if (moved == 0) {
            return 0;
        }

        // What this piece does not need makes room, back into the bag.
        for (int i = 0; i < INPUTS; i++) {
            if (taken[i] == 0 && !this.items.getStackInSlot(i).isEmpty()) {
                bag.placeItemBackInInventory(this.items.extractItem(i, 64, false));
            }
        }

        for (ItemStack stack : coming) {
            ItemStack left = ItemHandlerHelper.insertItemStacked(this.items, stack, false);
            if (!left.isEmpty()) {
                bag.placeItemBackInInventory(left);
                tell(player, "message.starkarmory.bench_full");
                moved = -1;
            }
        }

        this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.4F);
        return moved;
    }

    private static void tell(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new StarkWorkbenchMenu(id, inventory, this);
    }

    @Override
    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < this.items.getSlots(); i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.items.getStackInSlot(i));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", this.items.serializeNBT());
        if (this.active != null) {
            tag.putString("Active", this.active.toString());
        }

        if (this.researcher != null) {
            tag.putUUID("Researcher", this.researcher);
        }

        tag.putInt("Progress", this.progress);
        tag.putInt("Total", this.total);
        tag.putString("Hologram", this.hologram);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.items.deserializeNBT(tag.getCompound("Items"));
        this.active = tag.contains("Active") ? ResourceLocation.tryParse(tag.getString("Active")) : null;
        this.researcher = tag.hasUUID("Researcher") ? tag.getUUID("Researcher") : null;
        this.progress = tag.getInt("Progress");
        this.total = tag.getInt("Total");
        this.hologram = tag.getString("Hologram");
        if (this.active != null && this.total <= 0) {
            this.active = null;
        }
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        tag.putString("Hologram", this.hologram);
        tag.putBoolean("Researching", this.active != null);
    }

    @Override
    protected void readClient(CompoundTag tag) {
        this.hologram = tag.getString("Hologram");
        this.researchingOnClient = tag.getBoolean("Researching");
    }

    @NotNull
    @Override
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.ITEM_HANDLER ? this.itemCapability.cast() : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.itemCapability.invalidate();
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).expandTowards(0.0, 2.0, 0.0);
    }
}
