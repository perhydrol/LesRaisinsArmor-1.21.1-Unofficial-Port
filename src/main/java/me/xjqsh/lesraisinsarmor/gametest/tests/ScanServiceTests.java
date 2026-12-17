package me.xjqsh.lesraisinsarmor.gametest.tests;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.gametest.GameTestGroup;
import me.xjqsh.lesraisinsarmor.gametest.ModGameTestHelper;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import me.xjqsh.lesraisinsarmor.equipment.ScanAbility;
import me.xjqsh.lesraisinsarmor.scan.ScanFailure;
import me.xjqsh.lesraisinsarmor.scan.ScanOutput;
import me.xjqsh.lesraisinsarmor.scan.ScanResult;
import me.xjqsh.lesraisinsarmor.scan.ScanService;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Server scan transaction regressions with a recording output. No real connection channels are
 * needed because the output adapter is injected; real handshake negotiation stays an online
 * acceptance item.
 */
@GameTestGroup(path = "scan")
public class ScanServiceTests {
    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    @SuppressWarnings("deprecation")
    public static void resultAndFeedbackChannelsCommitOnce(ModGameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            equipIrs(player);
            RecordingOutput output = new RecordingOutput();
            ScanService.request(player, output);
            helper.assertTrue(output.acceptedSession >= 1, "request should be accepted");
            helper.assertTrue(output.rejectedReason == null, "request should not be rejected");
            EquipmentSlot costSlot = costSlot(player);
            int damageBefore = damage(player, costSlot);
            ScanService.request(player, output);
            helper.assertTrue(output.events.size() == 1, "rate-limited duplicate must be silent");
            runUntilTerminal(helper, player, output);
            helper.assertTrue(output.succeeded, "scan should finish");
            helper.assertTrue(output.prepared != null, "a successful result must be prepared");
            helper.assertTrue(output.successCount == 1, "success result must be sent once");
            helper.assertTrue(output.cancelledSession == -1, "success must not cancel");
            helper.assertTrue(damage(player, costSlot) > damageBefore,
                    "successful commit should charge durability");
            int damageAfter = damage(player, costSlot);
            advanceTicks(helper, player, output, 12);
            helper.assertTrue(output.successCount == 1, "finished job must not send again");
            helper.assertTrue(damage(player, costSlot) == damageAfter,
                    "finished job must not charge again");
        } finally {
            cleanup(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    @SuppressWarnings("deprecation")
    public static void missingResultChannelRejectsWithoutCharge(ModGameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            equipIrs(player);
            EquipmentSlot costSlot = costSlot(player);
            int damageBefore = damage(player, costSlot);
            RecordingOutput output = new RecordingOutput();
            output.resultSupported = false;
            ScanService.request(player, output);
            helper.assertTrue(output.rejectedReason == ScanFailure.INCOMPATIBLE,
                    "missing result channel should reject");
            helper.assertTrue(output.acceptedSession == -1, "rejected request must not be accepted");
            runUntilTerminal(helper, player, output);
            helper.assertTrue(!output.succeeded, "rejected request must not produce a result");
            helper.assertTrue(damage(player, costSlot) == damageBefore,
                    "rejected request must not charge");
        } finally {
            cleanup(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    @SuppressWarnings("deprecation")
    public static void settlementWithoutResultChannelOrEncodableResultChargesNothing(ModGameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            equipIrs(player);
            RecordingOutput missingChannel = new RecordingOutput();
            ScanService.request(player, missingChannel);
            helper.assertTrue(missingChannel.acceptedSession >= 1, "request should be accepted");
            EquipmentSlot costSlot = costSlot(player);
            int damageBefore = damage(player, costSlot);
            missingChannel.resultSupported = false;
            runUntilTerminal(helper, player, missingChannel);
            helper.assertTrue(missingChannel.cancelledReason == ScanFailure.INCOMPATIBLE,
                    "settlement without result channel should fail");
            helper.assertTrue(!missingChannel.succeeded, "no result should be sent");
            helper.assertTrue(damage(player, costSlot) == damageBefore,
                    "failed settlement must not charge");

            ScanService.cancel(player.getUUID());
            RecordingOutput unencodable = new RecordingOutput();
            unencodable.failPrepare = true;
            ScanService.request(player, unencodable);
            helper.assertTrue(unencodable.acceptedSession >= 1, "second request should be accepted");
            runUntilTerminal(helper, player, unencodable);
            helper.assertTrue(unencodable.cancelledReason == ScanFailure.RESULT_UNAVAILABLE,
                    "unencodable result should fail before charging");
            helper.assertTrue(!unencodable.succeeded, "no result should be sent");
            helper.assertTrue(damage(player, costSlot) == damageBefore,
                    "unencodable result must not charge");
        } finally {
            cleanup(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    @SuppressWarnings("deprecation")
    public static void onlineCancelUsesTheAcceptedSessionAndChargesNothing(ModGameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            equipIrs(player);
            RecordingOutput output = new RecordingOutput();
            ScanService.request(player, output);
            helper.assertTrue(output.acceptedSession >= 1, "request should be accepted");
            EquipmentSlot costSlot = costSlot(player);
            int damageBefore = damage(player, costSlot);
            ScanService.cancel(player, ScanFailure.CANCELLED, output);
            helper.assertTrue(output.cancelledSession == output.acceptedSession,
                    "cancel must use the accepted session");
            helper.assertTrue(!output.succeeded, "cancel must not send a result");
            helper.assertTrue(damage(player, costSlot) == damageBefore,
                    "cancel must not charge");
        } finally {
            cleanup(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    @SuppressWarnings("deprecation")
    public static void cooldownWriteFailureRestoresDurabilityAndDropsResult(ModGameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            equipIrs(player);
            EquipmentSlot costSlot = costSlot(player);
            EquipmentSlot otherSlot = costSlot == EquipmentSlot.HEAD
                    ? EquipmentSlot.CHEST : EquipmentSlot.HEAD;
            int damageBefore = damage(player, costSlot);
            RecordingOutput output = new RecordingOutput();
            output.onPrepare = () -> player.setItemSlot(otherSlot, ItemStack.EMPTY);
            ScanService.request(player, output);
            helper.assertTrue(output.acceptedSession >= 1, "request should be accepted");
            runUntilTerminal(helper, player, output);
            helper.assertTrue(output.cancelledReason == ScanFailure.STATE_FAILED,
                    "cooldown write failure should report state failure");
            helper.assertTrue(!output.succeeded, "prepared result must be dropped on commit failure");
            helper.assertTrue(!player.getItemBySlot(costSlot).isEmpty(),
                    "carrier should still be equipped while cooldown failed");
            helper.assertTrue(damage(player, costSlot) == damageBefore,
                    "durability must be restored after cooldown write failure");
        } finally {
            cleanup(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    @SuppressWarnings("deprecation")
    public static void resultOnlyLegacyPeerNeverGetsFeedback(ModGameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            equipIrs(player);
            RecordingOutput output = new RecordingOutput();
            output.feedbackSupported = false;
            ScanService.request(player, output);
            helper.assertTrue(output.acceptedSession == -1, "legacy peer must not get started feedback");
            runUntilTerminal(helper, player, output);
            helper.assertTrue(output.succeeded, "legacy peer should still get the result");
            helper.assertTrue(output.cancelledSession == -1, "legacy peer must not get cancel feedback");
            helper.assertTrue(output.rejectedReason == null, "legacy peer must not get denial feedback");
        } finally {
            cleanup(helper, player);
        }
        helper.succeed();
    }

    private static void runUntilTerminal(ModGameTestHelper helper, ServerPlayer player,
            RecordingOutput output) {
        for (int i = 0; i < 20 && !output.succeeded && output.cancelledSession == -1; i++) {
            tick(helper, player, output);
        }
    }

    private static void advanceTicks(ModGameTestHelper helper, ServerPlayer player,
            RecordingOutput output, int ticks) {
        for (int i = 0; i < ticks; i++) {
            tick(helper, player, output);
        }
    }

    private static void tick(ModGameTestHelper helper, ServerPlayer player, RecordingOutput output) {
        ScanService.tick(helper.getLevel().getServer(),
                candidate -> candidate.getUUID().equals(player.getUUID())
                        ? output : new RecordingOutput());
    }

    private static void equipIrs(ServerPlayer player) {
        List<String> parts = List.of("helmet", "chestplate", "leggings", "boots");
        List<EquipmentSlot> slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET);
        for (int i = 0; i < parts.size(); i++) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(
                    LesRaisinsArmor.MOD_ID, "irs_" + parts.get(i)));
            player.setItemSlot(slots.get(i), new ItemStack(item));
        }
        player.getAbilities().instabuild = false;
    }

    private static int damage(ServerPlayer player, EquipmentSlot slot) {
        return player.getItemBySlot(slot).getDamageValue();
    }

    private static EquipmentSlot costSlot(ServerPlayer player) {
        ScanAbility ability = ScanAbility.first(EquipmentService.resolve(player).contributions());
        if (ability == null) {
            throw new IllegalStateException("test player has no scan ability");
        }
        return ability.source().armorSlot().getSlot();
    }

    @SuppressWarnings("deprecation")
    private static void cleanup(ModGameTestHelper helper, ServerPlayer player) {
        ScanService.cancel(player.getUUID());
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    private static final class RecordingOutput implements ScanOutput {
        private final List<String> events = new ArrayList<>();
        private boolean resultSupported = true;
        private boolean feedbackSupported = true;
        private boolean failPrepare;
        private int acceptedSession = -1;
        private ScanFailure rejectedReason;
        private int cancelledSession = -1;
        private ScanFailure cancelledReason;
        private ScanResult prepared;
        private Runnable onPrepare = () -> {
        };
        private boolean succeeded;
        private int successCount;

        @Override
        public boolean canReceiveResult() {
            return resultSupported;
        }

        @Override
        public boolean canReceiveFeedback() {
            return feedbackSupported;
        }

        @Override
        public void accepted(int session, ResourceLocation dimension, int waitTicks) {
            events.add("accepted");
            acceptedSession = session;
        }

        @Override
        public void rejected(ScanFailure reason) {
            events.add("rejected");
            rejectedReason = reason;
        }

        @Override
        public void cancelled(int session, ScanFailure reason, boolean notifyLegacyClients) {
            events.add("cancelled");
            cancelledSession = session;
            cancelledReason = reason;
        }

        @Override
        public Prepared prepare(ScanResult result) {
            events.add("prepare");
            if (failPrepare) {
                return null;
            }
            prepared = result;
            onPrepare.run();
            return new Prepared() {
            };
        }

        @Override
        public void succeeded(Prepared prepared, boolean empty) {
            events.add("succeeded");
            succeeded = true;
            successCount++;
        }
    }
}
