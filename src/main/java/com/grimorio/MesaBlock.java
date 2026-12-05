package com.grimorio;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class MesaBlock extends Block {
    public MesaBlock(BlockBehaviour.Properties propriedades) {
        super(propriedades);
    }

    private static final net.minecraft.world.phys.shapes.VoxelShape FORMA = net.minecraft.world.phys.shapes.Shapes.or(
            Block.box(1, 0, 1, 15, 3, 15), Block.box(4, 3, 4, 12, 10, 12), Block.box(0, 10, 0, 16, 13, 16));

    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter nivel,
            BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext contexto) {
        return FORMA;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand mao, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new MesaMenu(id, inv, ContainerLevelAccess.create(level, pos)),
                    Component.translatable("block.grimorio.mesa_grimorio")));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
