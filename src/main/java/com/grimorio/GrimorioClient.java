package com.grimorio;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Grimorio.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class GrimorioClient {
    @SubscribeEvent
    public static void iniciar(FMLClientSetupEvent evento) {
        evento.enqueueWork(() -> MenuScreens.register(Grimorio.MENU_MESA.get(), MesaScreen::new));
    }
}
