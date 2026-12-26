package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.StarkSolution;
import com.starksolution.client.render.Boxes.Skin;
import com.starksolution.gadget.Glasses;
import com.starksolution.item.SuitArmorItem;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** A brow bar, two lenses cut at the corners, a small projector on one temple and three lights on the other. Gone under a closed helmet. */
public final class GlassesRenderer implements ICurioRenderer {
    private static final RenderType TYPE = RenderType.entityTranslucent(StarkSolution.id("textures/entity/glasses.png"));
    private static final Skin METAL = new Skin(0.0F, 0.0F, 0.5F, 1.0F);
    private static final Skin LENS = new Skin(0.5F, 0.0F, 1.0F, 0.5F);
    private static final Skin LAMP = new Skin(0.5F, 0.5F, 1.0F, 1.0F);
    private static final int DARK = 0x5C6A74;
    private static final int LIT = 0x7FE6FF;
    /** How lit each pair is, and when it was last drawn. */
    private final Map<LivingEntity, float[]> glow = new WeakHashMap<>();

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
        ItemStack stack, SlotContext slot, PoseStack pose, RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light,
        float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch
    ) {
        LivingEntity wearer = slot.entity();
        ItemStack helmet = wearer.getItemBySlot(EquipmentSlot.HEAD);
        if (wearer.isInvisible() || helmet.getItem() instanceof SuitArmorItem && !SuitArmorItem.isFaceplateOpen(helmet) || !(parent.getModel() instanceof HumanoidModel<?> model)) {
            return;
        }

        float[] state = this.glow.computeIfAbsent(wearer, key -> new float[]{Glasses.lit(stack) ? 1.0F : 0.0F, age});
        float step = Mth.clamp((age - state[1]) / 8.0F, 0.0F, 1.0F);
        state[0] = Mth.clamp(state[0] + (Glasses.lit(stack) ? step : -step), 0.0F, 1.0F);
        state[1] = age;
        pose.pushPose();
        model.head.translateAndRotate(pose);
        pose.scale(0.0625F, 0.0625F, 0.0625F);
        draw(pose, buffers.getBuffer(TYPE), light, state[0]);
        pose.popPose();
    }

    /** In pixels of the head: the face is at z = -4. */
    private static void draw(PoseStack pose, VertexConsumer buffer, int light, float lit) {
        Boxes.box(pose, buffer, -4.8F, -5.4F, -5.0F, 4.8F, -4.8F, -4.55F, METAL, light);
        Boxes.box(pose, buffer, -0.5F, -4.8F, -4.95F, 0.5F, -4.2F, -4.6F, METAL, light);
        Boxes.box(pose, buffer, 4.52F, -5.3F, -4.6F, 4.85F, -4.7F, 1.6F, METAL, light);
        Boxes.box(pose, buffer, -4.85F, -5.3F, -4.6F, -4.52F, -4.7F, 1.6F, METAL, light);
        Boxes.box(pose, buffer, 4.85F, -5.7F, -3.8F, 5.45F, -4.1F, -1.4F, METAL.tint(0xB8C4CE), light);
        int shine = lit > 0.02F ? LightTexture.FULL_BRIGHT : light;
        int tint = mix(DARK, LIT, lit);
        Boxes.box(pose, buffer, 5.45F, -5.2F, -3.1F, 5.52F, -4.6F, -2.1F, LAMP.tint(tint), shine);
        for (int i = 0; i < 3; i++) {
            float z = -3.8F + i * 0.9F;
            Boxes.box(pose, buffer, -4.92F, -5.1F, z, -4.85F, -4.85F, z + 0.5F, LAMP.tint(mix(DARK, LIT, Mth.clamp(lit * 3.0F - i, 0.0F, 1.0F))), shine);
        }

        for (int side = -1; side <= 1; side += 2) {
            lens(pose, buffer, side, 0.5F, 4.1F, -4.8F, -3.3F, tint, shine);
            lens(pose, buffer, side, 1.0F, 3.5F, -3.3F, -2.7F, tint, shine);
        }
    }

    private static void lens(PoseStack pose, VertexConsumer buffer, int side, float in, float out, float top, float bottom, int tint, int light) {
        Boxes.box(pose, buffer, side < 0 ? -out : in, top, -4.8F, side < 0 ? -in : out, bottom, -4.68F, LENS.tint(tint), light);
    }

    private static int mix(int from, int to, float t) {
        int rgb = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            rgb |= Math.round(Mth.lerp(t, from >> shift & 0xFF, to >> shift & 0xFF)) << shift;
        }

        return rgb;
    }
}
