package labs.cosmic.easyfind;

import com.mojang.blaze3d.platform.InputConstants;
import labs.cosmic.easyfind.screens.Spotlight;
import labs.cosmic.easyfind.utils.ItemHistory;
import labs.cosmic.easyfind.utils.RegistryProvider;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class EasyFindClient implements ClientModInitializer {
    private final ItemHistory itemHistory = new ItemHistory(10);
    private static KeyMapping openEFS;

    @Override
    public void onInitializeClient() {
        openEFS = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "efs.spotlight",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_GRAVE_ACCENT,
            "efs.category"
        ));

        // refresh registry per world (#15)
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> RegistryProvider.invalidate());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RegistryProvider.invalidate());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openEFS.consumeClick()) {
                if (client.player != null && client.player.isCreative()) {
                    client.setScreen(new Spotlight(itemHistory));
                }
            }
        });
    }
}
