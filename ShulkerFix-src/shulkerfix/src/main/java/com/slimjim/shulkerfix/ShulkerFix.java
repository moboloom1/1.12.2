package com.slimjim.shulkerfix;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.ContainerShulkerBox;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.CPacketClickWindow;
import net.minecraftforge.fml.common.FMLCommonHandler;
import org.lwjgl.input.Keyboard;
import net.minecraftforge.common.MinecraftForge;

@Mod(modid = ShulkerFix.MODID, name = ShulkerFix.NAME, version = ShulkerFix.VERSION,
     clientSideOnly = true, acceptedMinecraftVersions = "[1.12.2]")
public class ShulkerFix {

    public static final String MODID = "shulkerfix";
    public static final String NAME  = "ShulkerFix";
    public static final String VERSION = "1.0.0";

    @SideOnly(Side.CLIENT)
    public static KeyBinding keyPushToShulker;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        if (FMLCommonHandler.instance().getSide() == Side.CLIENT) {
            keyPushToShulker = new KeyBinding("Push to Shulker", Keyboard.KEY_GRAVE, "ShulkerFix");
            net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(keyPushToShulker);
        }
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new ShulkerFixEventHandler());
    }
}
