package com.grimorio;

/** Copia no cliente do que o servidor informou. */
public final class EstadoCliente {
    public static int aprendidas;
    public static int[] slots = new int[Magias.SLOTS];
    public static long[] fimRecarga = new long[Magias.SLOTS];
    public static boolean infinito;

    public static void receber(Rede.Estado m) {
        aprendidas = m.aprendidas();
        slots = m.slots();
        infinito = m.infinito();
        long agora = System.currentTimeMillis();
        for (int i = 0; i < Magias.SLOTS; i++) fimRecarga[i] = agora + m.recargas()[i] * 50L;
    }
}
