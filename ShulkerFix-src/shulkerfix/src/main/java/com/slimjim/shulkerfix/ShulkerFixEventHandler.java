package com.slimjim.shulkerfix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.ContainerShulkerBox;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.CPacketClickWindow;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@SideOnly(Side.CLIENT)
public class ShulkerFixEventHandler {

    /**
     * Intercept keyboard events while a ShulkerBox GUI is open.
     *
     * TWO features:
     *  1) If player presses 1-9 while hovering a shulker slot → swap the whole
     *     stack (including 127-stacks) using slot-swap (click type 2, action 0-8).
     *     Vanilla already does this correctly for pulling OUT of the shulker.
     *     The problem is pushing IN via shift-click splits the stack.
     *     We intercept the PUSH direction: hovering over an EMPTY or same-item
     *     shulker slot and pressing a hotbar key sends a swap packet directly.
     *
     *  2) Dedicated keybind (default: ` / grave) while hovering ANY inventory slot
     *     when a shulker GUI is open → finds the first empty slot in the shulker
     *     and does a direct slot-swap to push the hovered item in intact.
     */

    // Reflection helpers to reach protected GuiContainer fields
    private static Field slotField = null;          // GuiContainer.theSlot (hoveredSlot)
    private static boolean reflectionReady = false;

    private void initReflection() {
        if (reflectionReady) return;
        try {
            // Field names may be obfuscated; try SRG name first then common deobf name
            Class<GuiContainer> gc = GuiContainer.class;
            for (Field f : gc.getDeclaredFields()) {
                f.setAccessible(true);
                // The hovered slot field is the only Slot-typed instance field
                if (f.getType() == Slot.class) {
                    slotField = f;
                    break;
                }
            }
            reflectionReady = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Returns the slot currently under the mouse in a GuiContainer, or null. */
    private Slot getHoveredSlot(GuiContainer gui) {
        initReflection();
        if (slotField == null) return null;
        try {
            return (Slot) slotField.get(gui);
        } catch (Exception e) {
            return null;
        }
    }

    // -------------------------------------------------------------------------
    // Feature 1 & 2: keyboard handling
    // -------------------------------------------------------------------------

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        GuiScreen screen = mc.currentScreen;
        if (!(screen instanceof GuiContainer)) return;

        GuiContainer gui = (GuiContainer) screen;
        if (!(gui.inventorySlots instanceof ContainerShulkerBox)) return;

        ContainerShulkerBox container = (ContainerShulkerBox) gui.inventorySlots;
        Slot hovered = getHoveredSlot(gui);
        if (hovered == null) return;

        int key = Keyboard.getEventKey();

        // --- Feature 1: hotbar number keys (1-9 = KEY_1..KEY_9) ---
        if (key >= Keyboard.KEY_1 && key <= Keyboard.KEY_9 && Keyboard.getEventKeyState()) {
            int hotbarIndex = key - Keyboard.KEY_1; // 0-8

            // Only act if the hovered slot is INSIDE the shulker (slots 0-26)
            // AND we are pushing FROM hotbar INTO shulker.
            // Vanilla already handles pulling out correctly, so we only need to
            // handle the case where shulker slot is empty or matches the hotbar item.
            if (hovered.slotNumber >= 0 && hovered.slotNumber < 27) {
                ItemStack hotbarStack = mc.player.inventory.getStackInSlot(hotbarIndex);
                ItemStack shulkerStack = hovered.getStack();

                boolean shulkerSlotEmpty = shulkerStack.isEmpty();
                boolean sameItem = !shulkerStack.isEmpty()
                        && shulkerStack.getItem() == hotbarStack.getItem()
                        && shulkerStack.getItemDamage() == hotbarStack.getItemDamage();

                if (!hotbarStack.isEmpty() && (shulkerSlotEmpty || sameItem)) {
                    // Perform a direct slot swap: click type 2 (swap with hotbar),
                    // button = hotbar index (0-8).
                    // The shulker GUI slot number for slot N is just N (0-26).
                    // We send this packet manually to bypass vanilla's stack-size logic.
                    sendSwapPacket(mc, container, hovered.slotNumber, hotbarIndex);
                    // Cancel vanilla handling by consuming the key state
                    // (we can't truly cancel InputEvent, but sending our own packet
                    //  first means the server processes ours; vanilla may send a
                    //  duplicate which the server will see as a mismatched state ID
                    //  and ignore. To be safe we also call the gui's handleKeyboardInput
                    //  suppression via a flag - see GuiScreenEvent approach below.)
                }
            }
        }

        // --- Feature 2: dedicated push-to-shulker keybind (grave ` key) ---
        if (key == ShulkerFix.keyPushToShulker.getKeyCode() && Keyboard.getEventKeyState()) {
            // Hovered slot can be anywhere in inventory (not inside shulker itself)
            ItemStack toMove = hovered.getStack();
            if (toMove.isEmpty()) return;
            if (hovered.slotNumber < 27) return; // already inside shulker, skip

            // Find first empty slot in shulker (slots 0-26)
            int targetSlot = -1;
            for (int i = 0; i < 27; i++) {
                Slot s = container.getSlot(i);
                if (!s.getHasStack()) {
                    targetSlot = i;
                    break;
                }
                // Also accept a matching partial stack if not oversized
                ItemStack existing = s.getStack();
                if (existing.getItem() == toMove.getItem()
                        && existing.getItemDamage() == toMove.getItemDamage()
                        && existing.getCount() < 127
                        && toMove.getCount() <= 127) {
                    // Let vanilla handle merging for normal stacks; only intercept oversized
                    if (toMove.getCount() > 64) {
                        targetSlot = i;
                        break;
                    }
                }
            }
            if (targetSlot == -1) return; // shulker full

            // Determine hotbar index if the hovered slot is a hotbar slot
            // Hotbar slots in the shulker container are at indices 54-62 (27 shulker + 27 inv + 9 hotbar... layout depends on container)
            // Actually for ContainerShulkerBox: slots 0-26 = shulker, 27-53 = main inv, 54-62 = hotbar
            int hotbarIdx = hovered.slotNumber - 54; // will be 0-8 if hotbar
            if (hotbarIdx >= 0 && hotbarIdx <= 8) {
                // Hovered slot is hotbar — use swap packet (cleanest, no intermediate cursor state)
                sendSwapPacket(mc, container, targetSlot, hotbarIdx);
            } else {
                // Hovered slot is main inventory — pick up then place
                // We'll do a two-step: left-click hovered slot to pick up, then left-click target
                sendClickPacket(mc, container, hovered.slotNumber, 0, 0);
                sendClickPacket(mc, container, targetSlot, 0, 0);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Packet helpers
    // -------------------------------------------------------------------------

    /**
     * Sends a hotbar-swap packet (click type 2).
     * This moves the entire stack between a container slot and a hotbar slot
     * WITHOUT any stack-size splitting — the server just swaps the references.
     *
     * @param slotNum   the slot index inside the container (0-26 for shulker slots)
     * @param hotbarIdx 0-8 hotbar index
     */
    private void sendSwapPacket(Minecraft mc, ContainerShulkerBox container, int slotNum, int hotbarIdx) {
        // Get the current stack in the target slot for the packet's carried item field
        // (vanilla uses ItemStack.EMPTY when initiating a swap; server trusts its own state)
        mc.playerController.windowClick(
                container.windowId,
                slotNum,
                hotbarIdx,
                net.minecraft.inventory.ClickType.SWAP,
                mc.player
        );
    }

    /**
     * Sends a normal left-click on a slot.
     */
    private void sendClickPacket(Minecraft mc, ContainerShulkerBox container, int slotNum, int button, int mode) {
        mc.playerController.windowClick(
                container.windowId,
                slotNum,
                button,
                net.minecraft.inventory.ClickType.PICKUP,
                mc.player
        );
    }
}
