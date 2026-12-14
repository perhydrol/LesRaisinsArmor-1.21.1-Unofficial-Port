package me.xjqsh.lesraisinsarmor;

import com.mojang.logging.LogUtils;
import me.xjqsh.lesraisinsarmor.config.ClientConfig;
import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.init.ModArmorMaterials;
import me.xjqsh.lesraisinsarmor.init.ModAttachments;
import me.xjqsh.lesraisinsarmor.init.ModCreativeTabs;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import me.xjqsh.lesraisinsarmor.init.ModEffects;
import me.xjqsh.lesraisinsarmor.init.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;


@Mod(LesRaisinsArmor.MOD_ID)
public class LesRaisinsArmor {
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final String MOD_ID = "lrarmor";

    public LesRaisinsArmor(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("LesRaisinsArmor {} ({})", BuildInfo.VERSION, BuildInfo.GIT_COMMIT);

        modContainer.registerConfig(ModConfig.Type.COMMON, CommonConfig.init());
        if (FMLEnvironment.dist.isClient()) {
            modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.init());
        }

        ModArmorMaterials.REGISTER.register(modEventBus);
        ModAttachments.REGISTER.register(modEventBus);
        ModDataComponents.REGISTER.register(modEventBus);
        ModItems.REGISTER.register(modEventBus);
        ModEffects.REGISTER.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
    }
}
