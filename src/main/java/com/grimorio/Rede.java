package com.grimorio;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Rede {
    private static final String V = "2";
    public static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Grimorio.ID, "main"), () -> V, V::equals, V::equals);

    /** Cliente pede: equipar a receita no slot. */
    public record Equipar(int slot, int receita) {}
    /** Cliente pede: usar a magia do slot. */
    public record Usar(int slot) {}
    /** Servidor informa o estado das magias. */
    public record Estado(int aprendidas, int[] slots, int[] recargas, boolean infinito) {}

    public static void registrar() {
        CANAL.messageBuilder(Equipar.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((Equipar m, FriendlyByteBuf b) -> { b.writeVarInt(m.slot()); b.writeVarInt(m.receita()); })
                .decoder(b -> new Equipar(b.readVarInt(), b.readVarInt()))
                .consumerMainThread(Rede::equipar)
                .add();
        CANAL.messageBuilder(Usar.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder((Usar m, FriendlyByteBuf b) -> b.writeVarInt(m.slot()))
                .decoder(b -> new Usar(b.readVarInt()))
                .consumerMainThread(Rede::usar)
                .add();
        CANAL.messageBuilder(Estado.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((Estado m, FriendlyByteBuf b) -> {
                    b.writeVarInt(m.aprendidas());
                    b.writeVarIntArray(m.slots());
                    b.writeVarIntArray(m.recargas());
                    b.writeBoolean(m.infinito());
                })
                .decoder(b -> new Estado(b.readVarInt(), b.readVarIntArray(), b.readVarIntArray(), b.readBoolean()))
                .consumerMainThread(Rede::receber)
                .add();
    }

    private static void equipar(Equipar m, Supplier<NetworkEvent.Context> contexto) {
        ServerPlayer p = contexto.get().getSender();
        if (p == null || m.slot() < 0 || m.slot() >= Magias.SLOTS) return;
        if (m.receita() < -1 || m.receita() >= Receitas.TODAS.size()) return;
        if (m.receita() >= 0 && !Magias.sabe(p, Receitas.TODAS.get(m.receita()).id())) return;
        Magias.equipar(p, m.slot(), m.receita());
        sincronizar(p);
    }

    private static void usar(Usar m, Supplier<NetworkEvent.Context> contexto) {
        ServerPlayer p = contexto.get().getSender();
        if (p != null && m.slot() >= 0 && m.slot() < Magias.SLOTS) Efeitos.usar(p, m.slot());
    }

    private static void receber(Estado m, Supplier<NetworkEvent.Context> contexto) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> EstadoCliente.receber(m));
    }

    public static void sincronizar(ServerPlayer p) {
        int[] slots = new int[Magias.SLOTS];
        int[] recargas = new int[Magias.SLOTS];
        for (int i = 0; i < Magias.SLOTS; i++) {
            int r = Magias.equipada(p, i);
            slots[i] = r + 1;
            recargas[i] = r < 0 ? 0 : Efeitos.recarga(p, Receitas.TODAS.get(r).id());
        }
        CANAL.send(PacketDistributor.PLAYER.with(() -> p),
                new Estado(Magias.mascara(p), slots, recargas, Efeitos.infinitoLigado(p)));
    }
}
