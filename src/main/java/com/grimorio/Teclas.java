package com.grimorio;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = Grimorio.ID, value = Dist.CLIENT)
public final class Teclas {
    // No teclado ABNT2 a tecla C-cedilha fica na posicao do ponto e virgula.
    public static final KeyMapping BAG = tecla("bag", GLFW.GLFW_KEY_SEMICOLON);
    public static final KeyMapping[] SLOTS = {
            tecla("slot1", GLFW.GLFW_KEY_Z), tecla("slot2", GLFW.GLFW_KEY_X), tecla("slot3", GLFW.GLFW_KEY_C),
            tecla("slot4", GLFW.GLFW_KEY_V), tecla("slot5", GLFW.GLFW_KEY_B)};

    private static KeyMapping tecla(String nome, int codigo) {
        return new KeyMapping("key.grimorio." + nome, InputConstants.Type.KEYSYM, codigo, "key.categories.grimorio");
    }

    @SubscribeEvent
    public static void aoTick(TickEvent.ClientTickEvent evento) {
        Minecraft mc = Minecraft.getInstance();
        if (evento.phase != TickEvent.Phase.END || mc.player == null || mc.screen != null) return;
        while (BAG.consumeClick()) {
            if (mc.player.getInventory().items.stream().anyMatch(i -> i.is(Grimorio.GRIMORIO.get()))
                    || Magias.temGrimorioNaMao(mc.player)) {
                mc.setScreen(new BagScreen());
            } else {
                mc.player.displayClientMessage(Component.translatable("msg.grimorio.sem_grimorio"), true);
            }
        }
        for (int i = 0; i < SLOTS.length; i++) {
            while (SLOTS[i].consumeClick()) {
                if (Magias.temGrimorioNaMao(mc.player)) Rede.CANAL.sendToServer(new Rede.Usar(i));
            }
        }
    }
}
