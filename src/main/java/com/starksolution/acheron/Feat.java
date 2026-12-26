package com.starksolution.acheron;

import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.gadget.Gadget;
import com.starksolution.item.BlueprintItem;
import com.starksolution.registry.ModItems;
import com.starksolution.research.Research;
import com.starksolution.research.ResearchProject;
import com.starksolution.research.ResearchProjects;
import com.starksolution.suit.SuitDamage;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What a player can win against the Consortium. Nobody orders it: each one pays once, the first time. */
public enum Feat {
    OUTPOST,
    SMELTER,
    FLOCK,
    AUDITOR;

    /** Worlds up to 1.1 kept these as chapters of a story, after two that are gone. */
    private static final int OLD_CHAPTERS = 2;

    private int bit() {
        return 1 << this.ordinal();
    }

    public static boolean has(ServerPlayer player, Feat feat) {
        return StarkPlayerData.get(player).map(data -> (data.feats() & feat.bit()) != 0).orElse(false);
    }

    /** It counts for everybody who is around, and for whoever did it. */
    public static void record(ServerLevel level, Vec3 at, Feat feat, @Nullable UUID by) {
        double range = CommonConfig.COOP_RANGE.get();
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (player.getUUID().equals(by) || !player.isSpectator() && player.position().distanceTo(at) <= range) {
                record(player, feat);
            }
        }
    }

    public static void record(ServerPlayer player, Feat feat) {
        StarkPlayerData.get(player).ifPresent(data -> {
            if ((data.feats() & feat.bit()) == 0) {
                data.setFeats(data.feats() | feat.bit());
                feat.spoils(player).forEach(stack -> SuitDamage.giveOrDrop(player, stack));
            }
        });
    }

    public static int load(CompoundTag tag) {
        if (tag.contains("Feats")) {
            return tag.getInt("Feats");
        }

        int closed = Math.max(0, Math.min(tag.getCompound("Story").getInt("Closed"), OLD_CHAPTERS + values().length));
        return (1 << closed) - 1 >> OLD_CHAPTERS;
    }

    private List<ItemStack> spoils(ServerPlayer player) {
        return switch (this) {
            case OUTPOST -> List.of(blueprint(player), new ItemStack(ModItems.ARC_REACTOR_CORE.get(), 2), Gadget.PULSE_GRENADE.result());
            case SMELTER -> List.of(upgrade(player, 2), new ItemStack(ModItems.PALLADIUM_INGOT.get(), 16), Gadget.PORTABLE_BATTERY.result());
            case FLOCK -> List.of(blueprint(player), new ItemStack(ModItems.NANITES.get(), 8), Gadget.HELPER_DRONE.result());
            case AUDITOR -> List.of(blueprint(player), new ItemStack(ModItems.NEW_ELEMENT.get(), 2), upgrade(player, ChestReactor.UPGRADE_TIERS));
        };
    }

    /** Something this player does not know yet and could build on; nanites for whoever knows it all. */
    private static ItemStack blueprint(ServerPlayer player) {
        Set<ResourceLocation> known = Research.unlocked(player);
        for (ResearchProject project : ResearchProjects.all()) {
            if (!known.contains(project.id()) && known.containsAll(project.requires())) {
                return BlueprintItem.of(project);
            }
        }

        return new ItemStack(ModItems.NANITES.get(), 6);
    }

    private static ItemStack upgrade(ServerPlayer player, int tier) {
        int kind = player.getRandom().nextInt(ChestReactor.Upgrade.values().length);
        return new ItemStack(ModItems.REACTOR_UPGRADES.get(kind * ChestReactor.UPGRADE_TIERS + tier - 1).get());
    }
}
