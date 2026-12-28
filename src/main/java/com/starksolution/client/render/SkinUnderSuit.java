package com.starksolution.client.render;

import com.starksolution.item.SuitArmorItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderPlayerEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Under a suit the arms and legs of the skin are a little thinner, only while the skin itself is drawn: the plates are not much
 * wider than the skin, and with the arms or legs apart (hovering) its sleeves and trousers would come out on the inner side.
 * The items in the hands do not change, because they are placed after the skin is drawn.
 */
public final class SkinUnderSuit {
    private static final float ARM_WIDE = 0.76F;
    private static final float ARM_LONG = 0.8F;
    private static final float LEG_WIDE = 0.76F;
    @Nullable
    private static PlayerModel<?> model;
    private static boolean arms;
    private static boolean legs;

    private SkinUnderSuit() {
    }

    public static void pre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        arms = suit(player, EquipmentSlot.CHEST);
        legs = suit(player, EquipmentSlot.LEGS) && suit(player, EquipmentSlot.FEET);
        model = arms || legs ? event.getRenderer().getModel() : null;
    }

    public static void post() {
        model = null;
    }

    private static boolean suit(Player player, EquipmentSlot slot) {
        return player.getItemBySlot(slot).getItem() instanceof SuitArmorItem;
    }

    /** Called just before and after a model draws itself. */
    public static void drawing(Object drawn, boolean start) {
        if (drawn != model || model == null) {
            return;
        }

        if (arms) {
            float wide = start ? ARM_WIDE : 1.0F;
            float length = start ? ARM_LONG : 1.0F;
            scale(model.rightArm, wide, length);
            scale(model.leftArm, wide, length);
            scale(model.rightSleeve, wide, length);
            scale(model.leftSleeve, wide, length);
        }

        if (legs) {
            float wide = start ? LEG_WIDE : 1.0F;
            scale(model.rightLeg, wide, 1.0F);
            scale(model.leftLeg, wide, 1.0F);
            scale(model.rightPants, wide, 1.0F);
            scale(model.leftPants, wide, 1.0F);
        }
    }

    private static void scale(ModelPart part, float wide, float length) {
        part.xScale = wide;
        part.zScale = wide;
        part.yScale = length;
    }
}
