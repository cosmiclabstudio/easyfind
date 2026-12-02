package labs.cosmic.easyfind;

import com.mojang.blaze3d.platform.InputConstants;
import labs.cosmic.easyfind.screens.Spotlight;
import labs.cosmic.easyfind.utils.ContainerMemory;
import labs.cosmic.easyfind.utils.ItemHistory;
import labs.cosmic.easyfind.utils.KeyCategory;
import labs.cosmic.easyfind.utils.RegistryProvider;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;

public class EasyFindClient implements ClientModInitializer {
    private final ItemHistory itemHistory = new ItemHistory(10);
    private static KeyMapping openEFS;
    //? if >=1.21.9 {
    /*private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(KeyCategory.ID);
    *///?}

    @Override
    public void onInitializeClient() {
        openEFS = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "efs.spotlight",
            InputConstants.KEY_GRAVE,
            //? if >=1.21.9 {
            /*CATEGORY
            *///?} else {
            "efs.category"
            //?}
        ));

        // refresh registry per world (#15)
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> RegistryProvider.invalidate());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RegistryProvider.invalidate());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ContainerMemory.tick(client);
            while (openEFS.consumeClick()) {
                if (client.player != null && !client.player.isSpectator()) {
                    Spotlight.open(itemHistory);
                }
            }
        });
    }
}
