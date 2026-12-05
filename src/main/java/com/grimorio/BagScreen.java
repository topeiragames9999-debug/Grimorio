package com.grimorio;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Escolha uma magia na lista e depois clique no slot. */
public class BagScreen extends Screen {
    private static final int LARGURA = 260, ALTURA = 190;
    private int escolhida = -1;

    public BagScreen() {
        super(Component.translatable("gui.grimorio.bag"));
    }

    private int x0() { return (width - LARGURA) / 2; }
    private int y0() { return (height - ALTURA) / 2; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
        renderBackground(g);
        int x = x0(), y = y0();
        g.fill(x - 3, y - 3, x + LARGURA + 3, y + ALTURA + 3, 0xFF3A1F4F);
        g.fill(x, y, x + LARGURA, y + ALTURA, 0xFFE8D9B0);
        g.drawString(font, title, x + 8, y + 8, 0xFF3A1F4F, false);
        for (int i = 0; i < Receitas.TODAS.size(); i++) {
            int ly = y + 24 + i * 12;
            boolean sabe = (EstadoCliente.aprendidas & (1 << i)) != 0;
            if (i == escolhida) g.fill(x + 6, ly - 2, x + 130, ly + 10, 0xFFC9A86A);
            Component nome = sabe ? Component.translatable("magia.grimorio." + Receitas.TODAS.get(i).id())
                    : Component.literal("???");
            g.drawString(font, nome, x + 8, ly, sabe ? 0xFF202020 : 0xFF8A7F66, false);
        }
        for (int s = 0; s < Magias.SLOTS; s++) {
            int ly = y + 24 + s * 26;
            g.fill(x + 136, ly, x + 252, ly + 22, 0xFF5A3A73);
            g.drawString(font, Teclas.SLOTS[s].getTranslatedKeyMessage(), x + 140, ly + 3, 0xFFFFD866, false);
            int r = EstadoCliente.slots[s] - 1;
            Component nome = r < 0 ? Component.translatable("gui.grimorio.vazio")
                    : Component.translatable("magia.grimorio." + Receitas.TODAS.get(r).id());
            g.drawString(font, nome, x + 140, ly + 13, 0xFFFFFFFF, false);
        }
        g.drawString(font, Component.translatable("gui.grimorio.dica"), x + 8, y + 166, 0xFF3A1F4F, false);
        g.drawString(font, Component.translatable("gui.grimorio.dica2"), x + 8, y + 177, 0xFF3A1F4F, false);
        super.render(g, mouseX, mouseY, tick);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int botao) {
        int x = x0(), y = y0();
        for (int i = 0; i < Receitas.TODAS.size(); i++) {
            int ly = y + 24 + i * 12;
            if (mx >= x + 6 && mx < x + 130 && my >= ly - 2 && my < ly + 10) {
                if ((EstadoCliente.aprendidas & (1 << i)) != 0) escolhida = i;
                return true;
            }
        }
        for (int s = 0; s < Magias.SLOTS; s++) {
            int ly = y + 24 + s * 26;
            if (mx >= x + 136 && mx < x + 252 && my >= ly && my < ly + 22) {
                if (botao == 1) Rede.CANAL.sendToServer(new Rede.Equipar(s, -1));
                else if (escolhida >= 0) Rede.CANAL.sendToServer(new Rede.Equipar(s, escolhida));
                return true;
            }
        }
        return super.mouseClicked(mx, my, botao);
    }

    @Override
    public boolean keyPressed(int tecla, int scan, int mods) {
        if (Teclas.BAG.matches(tecla, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(tecla, scan, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
