package com.grimorio;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Magias aprendidas, guardadas na area do jogador que sobrevive a morte. */
public final class Magias {
    private static final String CHAVE = "grimorio_magias";

    private static CompoundTag dados(Player player) {
        CompoundTag raiz = player.getPersistentData();
        CompoundTag salvo = raiz.getCompound(Player.PERSISTED_NBT_TAG);
        raiz.put(Player.PERSISTED_NBT_TAG, salvo);
        return salvo;
    }

    public static boolean sabe(Player player, String id) {
        return dados(player).getCompound(CHAVE).getBoolean(id);
    }

    public static void aprender(Player player, String id) {
        CompoundTag salvo = dados(player);
        CompoundTag magias = salvo.getCompound(CHAVE);
        magias.putBoolean(id, true);
        salvo.put(CHAVE, magias);
    }

    /** Um bit por receita, para enviar ao cliente. */
    public static int mascara(Player player) {
        int m = 0;
        for (int i = 0; i < Receitas.TODAS.size(); i++) {
            if (sabe(player, Receitas.TODAS.get(i).id())) m |= 1 << i;
        }
        return m;
    }
}
