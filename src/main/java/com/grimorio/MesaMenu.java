package com.grimorio;

import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;

public class MesaMenu extends AbstractContainerMenu {
    public static final int BOTAO_CRIAR = 0;
    private final SimpleContainer grade = new SimpleContainer(9);
    private final ContainerLevelAccess acesso;
    private final DataSlot aprendidas;

    public MesaMenu(int id, Inventory inv) {
        this(id, inv, ContainerLevelAccess.NULL);
    }

    public MesaMenu(int id, Inventory inv, ContainerLevelAccess acesso) {
        super(Grimorio.MENU_MESA.get(), id);
        this.acesso = acesso;
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(grade, i, 30 + (i % 3) * 18, 28 + (i / 3) * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return essencia(stack) != null;
                }
            });
        }
        for (int linha = 0; linha < 3; linha++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + linha * 9 + 9, 8 + col * 18, 140 + linha * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, 8 + col * 18, 198));
        }
        aprendidas = addDataSlot(DataSlot.standalone());
        if (!inv.player.level().isClientSide) aprendidas.set(Magias.mascara(inv.player));
    }

    public boolean aprendida(int receita) {
        return (aprendidas.get() & (1 << receita)) != 0;
    }

    /** Nome da essencia do item, ou null se nao for uma essencia de receita. */
    public static String essencia(ItemStack stack) {
        for (Map.Entry<String, RegistryObject<Item>> e : Grimorio.ESSENCIAS.entrySet()) {
            if (stack.is(e.getValue().get())) return e.getKey();
        }
        return null;
    }

    @Override
    public boolean clickMenuButton(Player player, int botao) {
        if (botao != BOTAO_CRIAR) return false;
        if (player.level().isClientSide) return true;

        String[] nomes = new String[9];
        for (int i = 0; i < 9; i++) nomes[i] = essencia(grade.getItem(i));
        Receitas.Receita receita = Receitas.encontrar(nomes);
        // Sem receita ou magia repetida: nada e consumido.
        if (receita == null || Magias.sabe(player, receita.id())) return false;

        for (int i = 0; i < 9; i++) {
            if (nomes[i] != null) grade.removeItem(i, 1);
        }
        Magias.aprender(player, receita.id());
        aprendidas.set(Magias.mascara(player));
        player.sendSystemMessage(Component.translatable("msg.grimorio.aprendida",
                Component.translatable("magia.grimorio." + receita.id())));
        broadcastChanges();
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) Rede.sincronizar(sp);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int indice) {
        Slot slot = slots.get(indice);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack item = slot.getItem();
        ItemStack copia = item.copy();
        boolean moveu = indice < 9
                ? moveItemStackTo(item, 9, slots.size(), true)
                : moveItemStackTo(item, 0, 9, false);
        if (!moveu) return ItemStack.EMPTY;
        if (item.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copia;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(acesso, player, Grimorio.MESA.get());
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        acesso.execute((level, pos) -> clearContainer(player, grade));
    }
}
