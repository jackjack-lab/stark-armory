package com.starksolution.client.render;

import com.mojang.logging.LogUtils;
import com.starksolution.client.fx.Fx;
import com.starksolution.config.ClientConfig;
import it.unimi.dsi.fastutil.objects.Object2IntFunction;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * With a shader pack, Oculus tells the pack what is being drawn, and the pack gives the things it knows a material. It does
 * not know the suits of the mod, which would look like matt cloth. While a suit is drawn, the pack is told something it
 * knows as metal:
 * - packs that give armour trims a material (Complementary) are told it is the iron trim of an armour: glossy, with bright
 *   highlights, and its own colours (iron armour itself would turn the paint grey in the shade);
 * - packs that take the material of a dropped item from the item (Photon) are told it is a dropped block of iron: real metal,
 *   whose reflections take the colour of the paint.
 * Nothing changes without shaders, with packs that know neither, or when Oculus is not there or works differently.
 */
public final class ShaderLook {
    /** Nothing was changed: nothing to give back. */
    public static final long NONE = Long.MIN_VALUE;
    private static boolean tried;
    private static boolean told;
    private static MethodHandle getItem;
    private static MethodHandle setItem;
    private static MethodHandle getEntity;
    private static MethodHandle setEntity;
    private static MethodHandle itemIds;
    private static MethodHandle entityIds;
    private static MethodHandle blockIds;
    private static MethodHandle name;
    /** The item whose material the suits borrow from the packs that know trims. */
    private static String metal = "trim_iron";

    private ShaderLook() {
    }

    private static boolean ready() {
        if (!tried) {
            tried = true;
            try {
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                Class<?> state = Class.forName("net.irisshaders.iris.uniforms.CapturedRenderingState");
                Object stateNow = state.getField("INSTANCE").get(null);
                getItem = lookup.findVirtual(state, "getCurrentRenderedItem", MethodType.methodType(int.class)).bindTo(stateNow);
                setItem = lookup.findVirtual(state, "setCurrentRenderedItem", MethodType.methodType(void.class, int.class)).bindTo(stateNow);
                getEntity = lookup.findVirtual(state, "getCurrentRenderedEntity", MethodType.methodType(int.class)).bindTo(stateNow);
                setEntity = lookup.findVirtual(state, "setCurrentEntity", MethodType.methodType(void.class, int.class)).bindTo(stateNow);
                Class<?> settings = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
                Object settingsNow = settings.getField("INSTANCE").get(null);
                itemIds = lookup.findVirtual(settings, "getItemIds", MethodType.methodType(Object2IntFunction.class)).bindTo(settingsNow);
                entityIds = lookup.findVirtual(settings, "getEntityIds", MethodType.methodType(Object2IntFunction.class)).bindTo(settingsNow);
                blockIds = lookup.findVirtual(settings, "getBlockStateIds", MethodType.methodType(Object2IntMap.class)).bindTo(settingsNow);
                Class<?> id = Class.forName("net.irisshaders.iris.shaderpack.materialmap.NamespacedId");
                name = lookup.findConstructor(id, MethodType.methodType(void.class, String.class, String.class));
            } catch (Throwable e) {
                getItem = null;
                LogUtils.getLogger().info("Suits keep their own look with shaders: {}", e.toString());
            }
        }

        return getItem != null;
    }

    /** For the visual checks, which put the materials side by side. */
    public static void lookLike(String item) {
        metal = item;
        told = false;
    }

    /** Before a piece of suit is drawn: what was there, to give back afterwards. */
    @SuppressWarnings("unchecked")
    public static long asMetal() {
        if (!ClientConfig.SUIT_SHINE.get() || !Fx.shaders() || !ready()) {
            return NONE;
        }

        try {
            Object2IntFunction<Object> items = (Object2IntFunction<Object>)itemIds.invoke();
            Object2IntFunction<Object> entities = (Object2IntFunction<Object>)entityIds.invoke();
            Object2IntMap<BlockState> blocks = (Object2IntMap<BlockState>)blockIds.invoke();
            int entityBefore = (int)getEntity.invoke();
            int itemBefore = (int)getItem.invoke();
            int item = items == null ? -1 : items.getInt(name.invoke("minecraft", metal));
            int entity = entityBefore;
            if (item <= 0) {
                // No trims in this pack: a dropped block, if the pack knows both. A gem first: it keeps the colour of the paint and
                // adds a clear shine on top (a metal takes its reflection from the colour, and dark red plates came out dull); iron otherwise.
                int dropped = entities == null ? -1 : entities.getInt(name.invoke("minecraft", "item"));
                int shine = blockId(blocks, Blocks.DIAMOND_BLOCK);
                int iron = shine > 0 ? shine : blockId(blocks, Blocks.IRON_BLOCK);
                if (dropped <= 0 || iron <= 0) {
                    return NONE;
                }

                entity = dropped;
                item = iron;
            }

            setEntity.invoke(entity);
            setItem.invoke(item);
            if (!told) {
                told = true;
                LogUtils.getLogger().info("Suits drawn as polished metal for the shader pack (item {}, entity {})", item, entity);
            }

            return (long)entityBefore << 32 | itemBefore & 0xFFFFFFFFL;
        } catch (Throwable e) {
            getItem = null;
            LogUtils.getLogger().info("Suits keep their own look with shaders: {}", e.toString());
            return NONE;
        }
    }

    private static int blockId(Object2IntMap<BlockState> blocks, net.minecraft.world.level.block.Block block) {
        return blocks == null || !blocks.containsKey(block.defaultBlockState()) ? -1 : blocks.getInt(block.defaultBlockState());
    }

    public static void giveBack(long before) {
        if (before == NONE || getItem == null) {
            return;
        }

        try {
            setEntity.invoke((int)(before >> 32));
            setItem.invoke((int)before);
        } catch (Throwable e) {
            getItem = null;
        }
    }
}
