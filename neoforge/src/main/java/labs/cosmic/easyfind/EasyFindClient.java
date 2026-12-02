package labs.cosmic.easyfind;

import com.mojang.blaze3d.platform.InputConstants;
import labs.cosmic.easyfind.config.EasyConfigBuilder;
import labs.cosmic.easyfind.screens.Spotlight;
import labs.cosmic.easyfind.utils.ContainerMemory;
import labs.cosmic.easyfind.utils.ItemHistory;
import labs.cosmic.easyfind.utils.KeyCategory;
import labs.cosmic.easyfind.utils.RegistryProvider;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;

public class EasyFindClient {
    private static final ItemHistory itemHistory = new ItemHistory(10);
    private static KeyMapping searchKey;

    public static void init(IEventBus modEventBus, ModContainer container) {
        container.registerExtensionPoint(
            IConfigScreenFactory.class,
            (IConfigScreenFactory) (mod, parent) -> EasyConfigBuilder.init(parent)
        );

        modEventBus.addListener(EasyFindClient::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener(EasyFindClient::onClientTick);
        // refresh registry per world (#15)
        NeoForge.EVENT_BUS.addListener(EasyFindClient::onLoggingIn);
        NeoForge.EVENT_BUS.addListener(EasyFindClient::onLoggingOut);
    }

    private static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        RegistryProvider.invalidate();
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        RegistryProvider.invalidate();
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        //? if >=1.21.9 {
        /*KeyMapping.Category category = new KeyMapping.Category(KeyCategory.ID);
        event.registerCategory(category);
        *///?}
        searchKey = new KeyMapping(
            "efs.spotlight",
            InputConstants.KEY_GRAVE,
            //? if >=1.21.9 {
            /*category
            *///?} else {
            "efs.category"
            //?}
        );
        searchKey.setKeyConflictContext(KeyConflictContext.IN_GAME);
        event.register(searchKey);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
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
