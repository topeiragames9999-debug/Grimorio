package com.grimorio;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Grimorio.ID)
public class Grimorio {
    public static final String ID = "grimorio";

    public static final DeferredRegister<Block> BLOCOS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final DeferredRegister<Item> ITENS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ID);
    public static final DeferredRegister<CreativeModeTab> ABAS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<Block> MESA = BLOCOS.register("mesa_grimorio",
            () -> new MesaBlock(BlockBehaviour.Properties.copy(Blocks.CRAFTING_TABLE).noOcclusion().lightLevel(estado -> 7)));

    public static final Map<String, RegistryObject<Item>> ESSENCIAS = new LinkedHashMap<>();
    public static final RegistryObject<Item> ESSENCIA_MAGIA;
    public static final RegistryObject<Item> GRIMORIO;

    static {
        ITENS.register("mesa_grimorio", () -> new BlockItem(MESA.get(), new Item.Properties()));
        GRIMORIO = ITENS.register("grimorio_base", () -> new Item(new Item.Properties().stacksTo(1)));
        ESSENCIA_MAGIA = ITENS.register("essencia_magia", () -> new Item(new Item.Properties()));
        for (String nome : new String[]{"fogo", "agua", "terra", "raio", "cura", "radiacao", "forca", "tempo", "gelo", "resistencia", "dimensao", "velocidade"}) {
            ESSENCIAS.put(nome, ITENS.register("essencia_" + nome, () -> new Item(new Item.Properties())));
        }
    }

    public static final RegistryObject<MenuType<MesaMenu>> MENU_MESA =
            MENUS.register("mesa_grimorio", () -> IForgeMenuType.create((id, inv, data) -> new MesaMenu(id, inv)));

    static {
        ABAS.register("geral", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.grimorio"))
                .icon(() -> new ItemStack(GRIMORIO.get()))
                .displayItems((parametros, saida) -> ITENS.getEntries().forEach(item -> saida.accept(item.get())))
                .build());
    }

    public Grimorio() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCOS.register(bus);
        ITENS.register(bus);
        MENUS.register(bus);
        ABAS.register(bus);
        Rede.registrar();
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, Config.SPEC);
    }
}
