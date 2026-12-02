package labs.cosmic.easyfind;

import com.mojang.blaze3d.platform.InputConstants;
import labs.cosmic.easyfind.config.EasyConfigBuilder;
import labs.cosmic.easyfind.screens.Spotlight;
import labs.cosmic.easyfind.utils.ContainerMemory;
import labs.cosmic.easyfind.utils.ItemHistory;
import labs.cosmic.easyfind.utils.RegistryProvider;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;

@SuppressWarnings({"deprecation", "removal"})
public class EasyFindClient {
    private static final ItemHistory itemHistory = new ItemHistory(10);
    private static KeyMapping searchKey;

    public static void init(IEventBus modEventBus) {
        ModLoadingContext.get().registerExtensionPoint(
            ConfigScreenHandler.ConfigScreenFactory.class,
            () -> new ConfigScreenHandler.ConfigScreenFactory(
                (client, parent) -> EasyConfigBuilder.init(parent)));

        modEventBus.addListener(EasyFindClient::registerKeyMappings);
        MinecraftForge.EVENT_BUS.addListener(EasyFindClient::onClientTick);
        // refresh registry per world (#15)
        MinecraftForge.EVENT_BUS.addListener(EasyFindClient::onLoggingIn);
        MinecraftForge.EVENT_BUS.addListener(EasyFindClient::onLoggingOut);
    }

    private static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        RegistryProvider.invalidate();
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        RegistryProvider.invalidate();
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        searchKey = new KeyMapping(
            "efs.spotlight",
            InputConstants.KEY_GRAVE,
            "efs.category"
        );
        searchKey.setKeyConflictContext(KeyConflictContext.IN_GAME);
        event.register(searchKey);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getInstance();
        ContainerMemory.tick(client);
        if (searchKey == null) return;
        while (searchKey.consumeClick()) {
            if (client.player != null && !client.player.isSpectator()) {
                Spotlight.open(itemHistory);
            }
        }
    }
}
