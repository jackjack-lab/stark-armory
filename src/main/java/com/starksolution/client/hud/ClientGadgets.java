package com.starksolution.client.hud;

import com.starksolution.config.ClientConfig;
import com.starksolution.config.CommonConfig;
import com.starksolution.gadget.Gadget;
import com.starksolution.item.GadgetItem;
import com.starksolution.item.ScanGlassesItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** What the client knows of the gadgets, and the note the glasses write beside the crosshair. */
public final class ClientGadgets {
    private static final double RANGE = 32.0;
    private static final int NONSENSE = 8;
    private static int[] trials = new int[Gadget.values().length];
    private static long scrambledUntil;

    private ClientGadgets() {
    }

    public static void accept(int[] known, int scramble) {
        trials = known;
        if (scramble > 0) {
            scrambledUntil = Util.getMillis() + scramble * 50L;
        }
    }

    public static int trials(Gadget gadget) {
        return gadget.ordinal() < trials.length ? trials[gadget.ordinal()] : 0;
    }

    public static Component status(Gadget gadget) {
        int needed = CommonConfig.GADGET_TRIALS.get();
        return trials(gadget) >= needed
            ? Component.translatable("tooltip.starkarmory.gadget_definitive").withStyle(ChatFormatting.GREEN)
            : Component.translatable("tooltip.starkarmory.gadget_prototype", trials(gadget), needed).withStyle(ChatFormatting.GOLD);
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }

        if (GlassesHud.speaks(player)) {
            List<Component> lines = describe(mc, player, partialTick);
            int x = width / 2 + 16;
            int y = height / 2 - 4;
            int widest = 0;
            for (Component line : lines) {
                widest = Math.max(widest, mc.font.width(line));
            }

            if (!lines.isEmpty()) {
                graphics.fill(x - 4, y - 4, x + widest + 4, y + lines.size() * 10 + 2, 0x70101820);
                graphics.fill(x - 4, y - 4, x - 3, y + lines.size() * 10 + 2, 0xFFFFC26A);
                graphics.fill(width / 2 + 5, height / 2, x - 4, height / 2 + 1, 0xA0FFC26A);
                for (int i = 0; i < lines.size(); i++) {
                    graphics.drawString(mc.font, lines.get(i), x, y + i * 10, i == 0 ? 0xFFFFD9A0 : 0xFFD8E2EA, false);
                }
            }
        }
    }

    /** What is written there now, line by line. */
    public static List<Component> describe(Minecraft mc, LocalPlayer player, float partialTick) {
        List<Component> lines = new ArrayList<>();
        HitResult block = player.pick(RANGE, partialTick, false);
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 look = player.getViewVector(partialTick);
        double range = block.getType() == HitResult.Type.MISS ? RANGE : block.getLocation().distanceTo(eye);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(
            mc.level, player, eye, eye.add(look.scale(range)), player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0), e -> e instanceof LivingEntity && !e.isInvisibleTo(player)
        );
        boolean scrambled = Util.getMillis() < scrambledUntil;
        if (entity != null && entity.getEntity() instanceof LivingEntity target) {
            lines.add(scrambled ? nonsense(target.getId()) : target.getDisplayName());
            lines.add(Component.translatable("hud.starkarmory.scan.health", Mth.ceil(target.getHealth()), Mth.ceil(target.getMaxHealth())));
            lines.add(Component.translatable("hud.starkarmory.scan.armor", target.getArmorValue(), Math.round(player.distanceTo(target))));
            if (target instanceof com.starksolution.acheron.AcheronMob troop && !scrambled) {
                lines.add(TroopMarks.weakness(troop.kind()));
            }

            if (!target.getMainHandItem().isEmpty()) {
                lines.add(Component.translatable("hud.starkarmory.scan.holds", target.getMainHandItem().getHoverName()));
            }
        } else if (ClientConfig.BLOCK_NOTE.get() && block instanceof BlockHitResult hit && block.getType() == HitResult.Type.BLOCK) {
            BlockState state = mc.level.getBlockState(hit.getBlockPos());
            float hardness = state.getDestroySpeed(mc.level, hit.getBlockPos());
            lines.add(scrambled ? nonsense(hit.getBlockPos().hashCode()) : state.getBlock().getName());
            lines.add(
                hardness < 0.0F
                    ? Component.translatable("hud.starkarmory.scan.unbreakable")
                    : Component.translatable("hud.starkarmory.scan.hardness", String.format(java.util.Locale.ROOT, "%.1f", hardness))
            );
            if (hardness >= 0.0F) {
                lines.add(Component.translatable(player.hasCorrectToolForDrops(state) ? "hud.starkarmory.scan.tool_ok" : "hud.starkarmory.scan.tool_no"));
            }
        }

        return lines;
    }

    private static Component nonsense(int seed) {
        return Component.translatable("hud.starkarmory.scan.nonsense." + Math.floorMod(seed * 31 + 7, NONSENSE));
    }
}
