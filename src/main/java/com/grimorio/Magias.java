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

    public static final int SLOTS = 5;

    /** Indice da receita no slot, ou -1 se vazio (guardado como indice + 1). */
    public static int equipada(Player player, int slot) {
        return dados(player).getInt("grimorio_slot" + slot) - 1;
    }

    public static void equipar(Player player, int slot, int receita) {
        for (int i = 0; i < SLOTS; i++) {
            if (i != slot && receita >= 0 && equipada(player, i) == receita) dados(player).putInt("grimorio_slot" + i, 0);
        }
        dados(player).putInt("grimorio_slot" + slot, receita + 1);
    }

    public static boolean temGrimorioNaMao(Player player) {
        return player.getMainHandItem().is(Grimorio.GRIMORIO.get()) || player.getOffhandItem().is(Grimorio.GRIMORIO.get());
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
