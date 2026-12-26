package com.starksolution.registry;

import com.starksolution.menu.RepairStationMenu;
import com.starksolution.menu.StarkWorkbenchMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "starkarmory");
    public static final RegistryObject<MenuType<StarkWorkbenchMenu>> STARK_WORKBENCH = MENUS.register(
        "stark_workbench", () -> IForgeMenuType.create(StarkWorkbenchMenu::new)
    );
    public static final RegistryObject<MenuType<RepairStationMenu>> REPAIR_STATION = MENUS.register(
        "repair_station", () -> IForgeMenuType.create(RepairStationMenu::new)
    );

    private ModMenus() {
    }

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }
}
