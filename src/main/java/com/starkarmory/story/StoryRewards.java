package com.starkarmory.story;

import com.starkarmory.energy.ChestReactor;
import com.starkarmory.gadget.Gadget;
import com.starkarmory.item.BlueprintItem;
import com.starkarmory.registry.ModItems;
import com.starkarmory.research.Research;
import com.starkarmory.research.ResearchProject;
import com.starkarmory.research.ResearchProjects;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** What each chapter pays: blueprints, materials for the reactor, gadgets. */
public final class StoryRewards {
    private StoryRewards() {
    }

    public static List<ItemStack> of(ServerPlayer player, Chapter chapter) {
        List<ItemStack> pay = new ArrayList<>();
        switch (chapter) {
            case REACTOR -> {
                pay.add(new ItemStack(ModItems.PALLADIUM_INGOT.get(), 6));
                pay.add(new ItemStack(ModItems.HUD_CHIP.get()));
            }
            case THEFT -> {
                pay.add(Gadget.SCAN_GLASSES.result());
                pay.add(new ItemStack(ModItems.GOLD_TITANIUM_ALLOY.get(), 6));
            }
            case OUTPOST -> {
                pay.add(blueprint(player));
                pay.add(new ItemStack(ModItems.ARC_REACTOR_CORE.get(), 2));
                pay.add(Gadget.PULSE_GRENADE.result());
            }
            case FACTORY -> {
                pay.add(upgrade(player, 2));
                pay.add(new ItemStack(ModItems.PALLADIUM_INGOT.get(), 16));
                pay.add(Gadget.PORTABLE_BATTERY.result());
            }
            case DUEL -> {
                pay.add(blueprint(player));
                pay.add(new ItemStack(ModItems.NANITES.get(), 8));
                pay.add(Gadget.HELPER_DRONE.result());
            }
            case AUDIT -> {
                pay.add(blueprint(player));
                pay.add(new ItemStack(ModItems.NEW_ELEMENT.get(), 2));
                pay.add(upgrade(player, ChestReactor.UPGRADE_TIERS));
            }
        }

        return pay;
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
