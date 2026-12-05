package com.grimorio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Grimorio.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class GrimorioClient {
    @SubscribeEvent
    public static void iniciar(FMLClientSetupEvent evento) {
        evento.enqueueWork(() -> MenuScreens.register(Grimorio.MENU_MESA.get(), MesaScreen::new));
    }

    @SubscribeEvent
    public static void teclas(RegisterKeyMappingsEvent evento) {
        evento.register(Teclas.BAG);
        for (var tecla : Teclas.SLOTS) evento.register(tecla);
    }

    /** Mostra os 5 slots no canto quando o Grimorio esta na mao. */
    @SubscribeEvent
    public static void hud(RegisterGuiOverlaysEvent evento) {
        evento.registerAboveAll("slots", (gui, g, tick, largura, altura) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || !Magias.temGrimorioNaMao(mc.player)) return;
            for (int s = 0; s < Magias.SLOTS; s++) {
                int y = altura / 2 - 40 + s * 16;
                int r = EstadoCliente.slots[s] - 1;
                g.fill(4, y, 124, y + 14, 0x90200030);
                g.drawString(mc.font, Teclas.SLOTS[s].getTranslatedKeyMessage(), 7, y + 3, 0xFFFFD866);
                if (r < 0) continue;
                String id = Receitas.TODAS.get(r).id();
                long falta = (EstadoCliente.fimRecarga[s] - System.currentTimeMillis() + 999) / 1000;
                Component nome = Component.translatable("magia.grimorio." + id);
                int cor = falta > 0 ? 0xFF888888 : 0xFFFFFFFF;
                if (id.equals("infinito") && EstadoCliente.infinito) cor = 0xFF66E0FF;
                g.drawString(mc.font, nome, 18, y + 3, cor);
                if (falta > 0) g.drawString(mc.font, falta + "s", 127, y + 3, 0xFFFF8888);
            }
        });
    }
}
