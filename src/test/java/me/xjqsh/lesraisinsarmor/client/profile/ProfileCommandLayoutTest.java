package me.xjqsh.lesraisinsarmor.client.profile;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileCommandLayoutTest {
    @Test
    void commandTreeAcceptsAllDocumentedForms() {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        ProfileClientEvents.onRegisterCommands(new RegisterClientCommandsEvent(dispatcher,
                CommandBuildContext.simple(RegistryAccess.EMPTY, FeatureFlags.VANILLA_SET)));

        var root = dispatcher.getRoot();
        assertNotNull(root.getChild("lrarprofile"));
        CommandSourceStack source = new CommandSourceStack(CommandSource.NULL, Vec3.ZERO,
                Vec2.ZERO, null, 0, "test", Component.literal("test"), null, null);
        assertTrue(dispatcher.parse("lrarprofile start frame 60", source) != null);
        assertTrue(dispatcher.parse("lrarprofile start detail 60", source) != null);
        assertTrue(dispatcher.parse("lrarprofile start cold 30", source) != null);
        assertTrue(dispatcher.parse("lrarprofile status", source) != null);
        assertTrue(dispatcher.parse("lrarprofile stop", source) != null);
        assertTrue(dispatcher.parse("lrarprofile cancel", source) != null);
    }
}
