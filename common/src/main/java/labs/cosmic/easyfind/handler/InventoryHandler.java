package labs.cosmic.easyfind.handler;

import labs.cosmic.easyfind.config.EasyConfig;
import labs.cosmic.easyfind.utils.StackInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
//? if >=26.1 {
/*import net.minecraft.world.inventory.ContainerInput;
*///?} else {
import net.minecraft.world.inventory.ClickType;
//?}
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.function.Predicate;

public class InventoryHandler {
    private static Inventory inventory;
    public InventoryHandler() {}

    // amount 0: one item, or just select it if it's already in the hotbar
    // variant: survival only, pick that renamed/enchanted stack (StackInfo.variantKey)
    public static void giveItem(Item item, int amount, String variant) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        inventory = player.getInventory();

        if (player.getAbilities().instabuild) giveCreative(player, item, amount);
        else pickFromInventory(player, item, variant);
    }

    // creative: spawn a new stack
    private static void giveCreative(LocalPlayer player, Item item, int amount) {
        if (!EasyConfig.ignoreExisting && selectInHotbar(item)) {
            // top up the stack that's already there
            if (amount > 0) {
                ItemStack existing = inventory.getItem(getSlot());
                ItemStack topped = existing.copy();
                topped.setCount(Math.min(existing.getCount() + amount, existing.getMaxStackSize()));
                if (topped.getCount() != existing.getCount()) {
                    setCreativeSlot(player, getSlot(), topped);
                    playSound(player);
                }
            }
            return;
        }

        int slot = targetHotbarSlot();
        ItemStack itemStack = new ItemStack(item);
        itemStack.setCount(Math.max(1, Math.min(amount, itemStack.getMaxStackSize())));
        setCreativeSlot(player, slot, itemStack);

        setSlot(slot);
        playSound(player);
    }

    // hotbar slot n is slot n + 36 in the inventory menu
    private static void setCreativeSlot(LocalPlayer player, int slot, ItemStack stack) {
        player.connection.send(new ServerboundSetCreativeModeSlotPacket(slot + 36, stack));
        player.inventoryMenu.setItem(slot + 36, 0, stack);
        player.inventoryMenu.broadcastChanges();
    }

    // survival: move a stack we already carry into the hotbar
    private static void pickFromInventory(LocalPlayer player, Item item, String variant) {
        // a plain result prefers plain stacks
        Predicate<ItemStack> exact = stack -> stack.is(item) && Objects.equals(StackInfo.variantKey(stack), variant);
        Predicate<ItemStack> any = variant == null ? stack -> stack.is(item) : exact;
        if (selectInHotbar(exact) || selectInHotbar(any)) return;

        int from = findSlot(9, 36, exact);
        if (from == -1) from = findSlot(9, 36, any);
        if (from == -1) return;

        int slot = targetHotbarSlot();
        swap(player, from, slot);
        setSlot(slot);
        playSound(player);
    }

    private static boolean selectInHotbar(Item item) {
        return selectInHotbar(stack -> stack.is(item));
    }

    private static boolean selectInHotbar(Predicate<ItemStack> match) {
        int slot = findSlot(0, 9, match);
        if (slot == -1) return false;
        setSlot(slot);
        return true;
    }

    private static int findSlot(int from, int to, Predicate<ItemStack> match) {
        for (int i = from; i < to; i++) {
            if (match.test(inventory.getItem(i))) return i;
        }
        return -1;
    }

    // empty slot first, otherwise current/next/previous from config
    private static int targetHotbarSlot() {
        if (EasyConfig.forcedReplace) return getSlot();
        for (int i = 0; i <= 8; i++) {
            if (inventory.getItem(i).isEmpty()) return i;
        }
        int slot = switch (EasyConfig.replaceNeighbor) {
            case CURRENT -> getSlot();
            case NEXT -> getSlot() + 1;
            case PREVIOUS -> getSlot() - 1;
        };
        return Math.floorMod(slot, 9);
    }

    // same as pressing a number key over a slot, so the server checks it like a normal click
    // main inventory slots 9-35 have the same id in the inventory menu
    private static void swap(LocalPlayer player, int inventorySlot, int hotbarSlot) {
        MultiPlayerGameMode gameMode = Minecraft.getInstance().gameMode;
        if (gameMode == null) return;
        //? if >=26.1 {
        /*gameMode.handleContainerInput(player.inventoryMenu.containerId, inventorySlot, hotbarSlot, ContainerInput.SWAP, player);
        *///?} else {
        gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, inventorySlot, hotbarSlot, ClickType.SWAP, player);
        //?}
    }

    private static void playSound(LocalPlayer player) {
        float pitch = ((player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.7f + 1.0f) * 2.0f;
        player.playSound(SoundEvents.ITEM_PICKUP, 0.2f, pitch);
    }

    private static int getSlot() {
        //? if <1.21.5 {
        return inventory.selected;
        //?} elif >=1.21.5 {
        /*return inventory.getSelectedSlot();
        *///?}
    }

    private static void setSlot(int slot) {
        //? if <1.21.5 {
        inventory.selected = slot;
        //?} elif >=1.21.5 {
        /*inventory.setSelectedSlot(slot);
        *///?}
    }
}
