package com.starkarmory.gametest;

import static com.starkarmory.gametest.TestSuits.check;

import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilityManager;
import com.starkarmory.ability.ArmAim;
import com.starkarmory.ability.ModAbilities;
import com.starkarmory.ability.impl.RepulsorAbility;
import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.energy.SuitEnergy;
import com.starkarmory.entity.RepulsorBlastEntity;
import com.starkarmory.flight.BodyLean;
import com.starkarmory.recall.SuitPiece;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class RepulsorTests {
    private static ServerPlayer shooter(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        TestSuits.wear(player, TestSuits.suit("mark_3"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        return player;
    }

    private static void key(ServerPlayer player, boolean down) {
        ResourceLocation id = ModAbilities.REPULSOR.get().id();
        AbilityManager.onInput(player, id, down, AbilityContext.NO_TARGETS);
    }

    private static int energy(ServerPlayer player) {
        return SuitEnergy.get(player.getItemBySlot(EquipmentSlot.CHEST));
    }

    private static int shots(ServerPlayer player) {
        return player.level().getEntitiesOfClass(RepulsorBlastEntity.class, player.getBoundingBox().inflate(4.0)).size();
    }

    /** Letting go without a click: no shot, no energy spent, and a later click does nothing. */
    @GameTest(template = "empty")
    public static void releasingCancels(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        int before = energy(player);
        key(player, true);
        helper.runAfterDelay(15, () -> {
            key(player, false);
            check(shots(player) == 0, "fired on release");
            check(energy(player) == before, "energy spent on release");
            check(!AbilityManager.fireAimed(player), "fired without aiming");
            player.discard();
            helper.succeed();
        });
    }

    /** Full charge after 24 ticks costs the full price; the next shot starts again from the minimum. */
    @GameTest(template = "empty")
    public static void clickFiresAndChargeRestarts(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        RepulsorAbility repulsor = (RepulsorAbility)ModAbilities.REPULSOR.get();
        int before = energy(player);
        key(player, true);
        helper.runAfterDelay(30, () -> {
            check(AbilityManager.fireAimed(player), "click did not fire");
            check(shots(player) == 1, "expected one blast");
            int first = before - energy(player);
            check(first == repulsor.energyCost(1.0F), "full shot cost " + first);
            check(!AbilityManager.fireAimed(player), "no pause between shots");
            helper.runAfterDelay(6, () -> {
                int middle = energy(player);
                check(AbilityManager.fireAimed(player), "the arm did not stay in aim");
                int second = middle - energy(player);
                check(second < first && second == repulsor.energyCost(6.0F / 24.0F), "second shot cost " + second);
                player.discard();
                helper.succeed();
            });
        });
    }

    /** Standing, crouching and leaning in flight: the arm points along the sight and the shot crosses the crosshair. */
    @GameTest(template = "empty")
    public static void palmFollowsTheBody(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        player.setPos(player.getX(), player.getY() + 60.0, player.getZ());
        BodyLean[] leans = {BodyLean.NONE, new BodyLean(90.0F, 0.0F), new BodyLean(60.0F, 35.0F), new BodyLean(150.0F, -20.0F)};
        for (BodyLean lean : leans) {
            for (float pitch : new float[]{-89.0F, -40.0F, 0.0F, 35.0F, 89.0F}) {
                for (float yaw : new float[]{0.0F, 77.0F, -160.0F}) {
                    player.setYRot(yaw);
                    player.setYHeadRot(yaw);
                    player.setXRot(pitch);
                    StarkPlayerData.get(player).orElseThrow().setLean(lean);
                    String where = lean + " pitch " + pitch + " yaw " + yaw;
                    Vector3f arm = ArmAim.pose(player, 1.0F).transform(new Vector3f(0.0F, 1.0F, 0.0F));
                    arm.rotateZ((float)Math.PI);
                    arm.rotateY((float)Math.toRadians(180.0F - yaw));
                    arm.rotateY((float)Math.toRadians(yaw)).rotateX((float)Math.toRadians(lean.tilt()));
                    arm.rotateZ((float)Math.toRadians(lean.roll())).rotateY((float)Math.toRadians(-yaw));
                    check(arm.distance(player.getLookAngle().toVector3f()) < 0.01F, "arm off the sight: " + where);
                    ArmAim.Shot shot = ArmAim.shot(player, false, 64.0);
                    Vec3 aim = ArmAim.crosshair(player, 64.0);
                    Vec3 end = shot.from().add(shot.direction().scale(shot.from().distanceTo(aim)));
                    check(end.distanceTo(aim) < 0.05, "shot misses the crosshair by " + end.distanceTo(aim) + ": " + where);
                    check(shot.from().distanceTo(player.getEyePosition()) < 2.2, "palm too far: " + where);
                }
            }
        }

        StarkPlayerData.get(player).orElseThrow().setLean(BodyLean.NONE);
        player.setXRot(0.0F);
        double standing = ArmAim.palm(player, 1.0F, false).y;
        player.setPose(Pose.CROUCHING);
        double crouched = ArmAim.palm(player, 1.0F, false).y;
        check(standing - crouched > 0.2 && standing - crouched < 0.4, "crouching lowers the palm by " + (standing - crouched));
        player.discard();
        helper.succeed();
    }

    /** A wall between the eyes and the hand: the shot must not start behind it. */
    @GameTest(template = "empty")
    public static void palmDoesNotShootThroughWalls(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.7)));
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 3; y++) {
                helper.setBlock(x, y, 3, Blocks.STONE);
            }
        }

        Vec3 from = ArmAim.shot(player, false, 64.0).from();
        check(from.z < helper.absoluteVec(new Vec3(0.0, 0.0, 3.0)).z, "shot starts inside the wall");
        player.discard();
        helper.succeed();
    }
}
