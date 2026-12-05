package com.grimorio;

import java.util.List;
import java.util.Map;

/** Receitas das magias. Java puro: o formato importa, o lugar na grade nao. */
public final class Receitas {
    public record Receita(String id, String[] linhas) {
        public int largura() { return linhas[0].length(); }
        public int altura() { return linhas.length; }
        /** Essencia na posicao (x, y) do formato. */
        public String em(int x, int y) { return LETRAS.get(linhas[y].charAt(x)); }
    }

    public static final Map<Character, String> LETRAS = Map.ofEntries(
        Map.entry('F', "fogo"),
        Map.entry('A', "agua"),
        Map.entry('T', "terra"),
        Map.entry('R', "raio"),
        Map.entry('C', "cura"),
        Map.entry('N', "radiacao"),
        Map.entry('S', "forca"),
        Map.entry('H', "tempo"),
        Map.entry('G', "gelo"),
        Map.entry('E', "resistencia"),
        Map.entry('D', "dimensao"),
        Map.entry('V', "velocidade"));

    public static final List<Receita> TODAS = List.of(
        new Receita("bola_agua", new String[]{"A"}),
        new Receita("bola_fogo", new String[]{"F"}),
        new Receita("muralha_terra", new String[]{"T"}),
        new Receita("cortina_vapor", new String[]{"FA"}),
        new Receita("jato_fervente", new String[]{"FFA"}),
        new Receita("relampago", new String[]{"R"}),
        new Receita("cura", new String[]{"C"}),
        new Receita("explosao_nuclear", new String[]{"NFN", "FSF", "NFN"}),
        new Receita("time_stop", new String[]{"HHH", "HGH", "HHH"}),
        new Receita("infinito", new String[]{"VHV", "DED", "VHV"}));

    /** grade: 9 posicoes (linha por linha), null = vazio. Retorna null se nao houver receita. */
    public static Receita encontrar(String[] grade) {
        int x0 = 3, y0 = 3, x1 = -1, y1 = -1;
        for (int i = 0; i < 9; i++) {
            if (grade[i] == null) continue;
            x0 = Math.min(x0, i % 3);
            x1 = Math.max(x1, i % 3);
            y0 = Math.min(y0, i / 3);
            y1 = Math.max(y1, i / 3);
        }
        if (x1 < 0) return null;
        busca:
        for (Receita r : TODAS) {
            if (r.largura() != x1 - x0 + 1 || r.altura() != y1 - y0 + 1) continue;
            for (int y = 0; y < r.altura(); y++) {
                for (int x = 0; x < r.largura(); x++) {
                    if (!r.em(x, y).equals(grade[(y0 + y) * 3 + x0 + x])) continue busca;
                }
            }
            return r;
        }
        return null;
    }
}
