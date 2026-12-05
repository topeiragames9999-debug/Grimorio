package com.grimorio;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Config {
    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.BooleanValue DESTRUICAO = B
            .comment("Magias destroem blocos")
            .define("destruicao", true);
    public static final ForgeConfigSpec SPEC = B.build();
}
