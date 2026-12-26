package com.starksolution.registry;

import com.starksolution.acheron.base.AcheronStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModStructures {
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, "starkarmory");
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, "starkarmory");
    public static final RegistryObject<StructureType<AcheronStructure>> ACHERON_BASE = TYPES.register("acheron_base", () -> () -> AcheronStructure.CODEC);
    public static final RegistryObject<StructurePieceType> ACHERON_PIECE = PIECES.register("acheron_base", () -> AcheronStructure.Piece::new);

    private ModStructures() {
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        PIECES.register(modBus);
    }
}
