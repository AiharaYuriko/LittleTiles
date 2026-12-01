package team.creative.littletiles.client.render.material;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import team.creative.littletiles.common.block.entity.BETiles;
import team.creative.littletiles.common.block.mc.BlockTile;

public final class FusionPillars {
    public static final boolean ENABLED = ModList.get().isLoaded("fusion") && ModList.get().isLoaded("yuushya");

    private FusionPillars() {}

    // Publish on the tile update thread. Mesh workers only read immutable material keys.
    public static Set<BlockState> materials(BETiles tiles) {
        Set<BlockState> keys = null;
        for (var pair : tiles.allTiles()) {
            var state = pair.value.getState();
            if (ConnectedMaterialState.supports(state) && pair.value.iterator().hasNext()) {
                if (keys == null)
                    keys = new HashSet<>();
                keys.add(ConnectedMaterialState.key(state));
            }
        }
        return keys == null ? Set.of() : Set.copyOf(keys);
    }

    public static BlockState displayState(BlockGetter view, BlockPos pos, BlockState state, boolean ordinary) {
        Direction axis = ConnectedMaterialState.positiveDirection(state);
        BlockPos negative = pos.relative(axis.getOpposite());
        BlockPos positive = pos.relative(axis);
        if (view instanceof Level level && (!level.hasChunkAt(negative) || !level.hasChunkAt(positive)))
            return state;
        BlockState first = view.getBlockState(negative);
        BlockState second = view.getBlockState(positive);
        if (ordinary && !(first.getBlock() instanceof BlockTile) && !(second.getBlock() instanceof BlockTile))
            return state;
        BlockState material = ConnectedMaterialState.key(state);
        Boolean left = connects(view, negative, first, material);
        Boolean right = connects(view, positive, second, material);
        if (left == null || right == null)
            return state;
        return ConnectedMaterialState.resolve(state, left, right);
    }

    private static Boolean connects(BlockGetter view, BlockPos pos, BlockState state, BlockState material) {
        if (state.getBlock() instanceof BlockTile) {
            if (!(view.getBlockEntity(pos) instanceof BETiles tiles) || tiles.render == null || tiles.render.pillarMaterials() == null)
                return null;
            return tiles.render.pillarMaterials().contains(material);
        }
        return state.is(material.getBlock()) && ConnectedMaterialState.key(state) == material;
    }

    public static void refreshNeighbors(BETiles tiles) {
        Level level = tiles.getLevel();
        BlockPos origin = tiles.getBlockPos();
        if (level == null || !level.isClientSide || !level.hasChunkAt(origin))
            return;
        for (Direction side : Direction.values()) {
            BlockPos pos = origin.relative(side);
            if (!level.hasChunkAt(pos))
                continue;
            if (level.getBlockEntity(pos) instanceof BETiles neighbor && neighbor.render != null && neighbor.render.hasPillars())
                neighbor.render.onNeighbourChanged();
        }
        level.sendBlockUpdated(origin, tiles.getBlockState(), tiles.getBlockState(), Block.UPDATE_CLIENTS);
    }
}
