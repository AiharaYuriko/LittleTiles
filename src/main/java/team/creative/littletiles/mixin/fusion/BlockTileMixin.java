package team.creative.littletiles.mixin.fusion;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import team.creative.creativecore.common.util.math.base.Facing;
import team.creative.littletiles.client.render.material.ConnectedMaterialState;
import team.creative.littletiles.common.block.mc.BlockTile;

@Mixin(value = BlockTile.class, remap = false)
public class BlockTileMixin {
    @ModifyReturnValue(method = "hidesNeighborFace", at = @At("RETURN"), require = 1)
    private boolean littletiles$exposedCap(boolean hidden, BlockGetter level, BlockPos pos, BlockState state, BlockState neighbor, Direction side) {
        if (!hidden || !ConnectedMaterialState.supports(neighbor) || side.getAxis() != ConnectedMaterialState.positiveDirection(neighbor).getAxis())
            return hidden;
        var tiles = BlockTile.loadBE(level, pos);
        return tiles == null || tiles.render == null || !tiles.render.openPillarFace(Facing.get(side));
    }
}
