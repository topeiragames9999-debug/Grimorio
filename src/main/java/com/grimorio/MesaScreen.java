package com.grimorio;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Mesa a esquerda, livro de receitas a direita. */
public class MesaScreen extends AbstractContainerScreen<MesaMenu> {
    private static final int LISTA_X = 180, LISTA_Y = 18, LINHA = 10;
    private int escolhida = 0;

    public MesaScreen(MesaMenu menu, Inventory inv, Component titulo) {
        super(menu, inv, titulo);
        this.imageWidth = 320;
        this.imageHeight = 222;
        this.inventoryLabelY = 129;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("gui.grimorio.criar"),
                        b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MesaMenu.BOTAO_CRIAR))
                .bounds(leftPos + 100, topPos + 45, 60, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, tick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float tick, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFC6C6C6);
        g.fill(leftPos + 176, topPos + 4, leftPos + 316, topPos + 218, 0xFFE8D9B0);
        for (var slot : menu.slots) {
            quadro(g, leftPos + slot.x - 1, topPos + slot.y - 1);
        }
    }

    private void quadro(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF373737);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        g.drawString(font, Component.translatable("gui.grimorio.receitas"), LISTA_X, 7, 0xFF404040, false);

        for (int i = 0; i < Receitas.TODAS.size(); i++) {
            var r = Receitas.TODAS.get(i);
            boolean sabe = menu.aprendida(i);
            int y = LISTA_Y + i * LINHA;
            if (i == escolhida) g.fill(LISTA_X - 2, y - 1, 314, y + 9, 0xFFC9B27A);
            Component nome = Component.translatable("magia.grimorio." + r.id());
            g.drawString(font, sabe ? Component.literal("* ").append(nome) : nome, LISTA_X, y, sabe ? 0xFF1E6B1E : 0xFF303030, false);
        }

        var r = Receitas.TODAS.get(escolhida);
        int x0 = LISTA_X, y0 = 121;
        for (int i = 0; i < 9; i++) quadro(g, x0 + (i % 3) * 18, y0 + (i / 3) * 18);
        for (int y = 0; y < r.altura(); y++) {
            for (int x = 0; x < r.largura(); x++) {
                var item = new ItemStack(Grimorio.ESSENCIAS.get(r.em(x, y)).get());
                g.renderItem(item, x0 + x * 18 + 1, y0 + y * 18 + 1);
            }
        }
        g.drawString(font, Component.translatable("magia.grimorio." + r.id() + ".desc"), LISTA_X, 178, 0xFF303030, false);

        // Quanto o jogador tem (inventario + mesa) de cada essencia pedida.
        int linha = 0;
        for (String nome : Grimorio.ESSENCIAS.keySet()) {
            int precisa = 0;
            for (int y = 0; y < r.altura(); y++)
                for (int x = 0; x < r.largura(); x++)
                    if (r.em(x, y).equals(nome)) precisa++;
            if (precisa == 0) continue;
            int tem = 0;
            for (var slot : menu.slots)
                if (nome.equals(MesaMenu.essencia(slot.getItem()))) tem += slot.getItem().getCount();
            Component texto = Component.translatable("item.grimorio.essencia_" + nome + ".curto")
                    .append(" " + Math.min(tem, precisa) + "/" + precisa);
            g.drawString(font, texto, LISTA_X, 189 + linha++ * 9, tem >= precisa ? 0xFF1E6B1E : 0xFFA01010, false);
        }
        if (menu.aprendida(escolhida)) {
            g.drawString(font, Component.translatable("gui.grimorio.aprendida"), 240, 130, 0xFF1E6B1E, false);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int botao) {
        double x = mx - leftPos, y = my - topPos;
        if (x >= LISTA_X - 2 && x < 314 && y >= LISTA_Y - 1 && y < LISTA_Y - 1 + Receitas.TODAS.size() * LINHA) {
            escolhida = (int) ((y - LISTA_Y + 1) / LINHA);
            return true;
        }
        return super.mouseClicked(mx, my, botao);
    }
}
