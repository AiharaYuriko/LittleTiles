package team.creative.littletiles.mixin.fusion;

import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.world.LevelSlice;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import team.creative.littletiles.client.render.material.ConnectedMaterialState;
import team.creative.littletiles.client.render.material.FusionPillars;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask", remap = false)
public class SodiumMeshingMixin {
    @ModifyVariable(method = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;",
            at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/pipeline/BlockRenderCache;getBlockModels()Lnet/minecraft/client/renderer/block/BlockModelShaper;"),
            ordinal = 0, require = 1)
    private BlockState littletiles$pillarState(BlockState state, @Local LevelSlice region, @Local(ordinal = 0) BlockPos.MutableBlockPos pos) {
        return ConnectedMaterialState.supports(state) ? FusionPillars.displayState(region, pos, state, true) : state;
    }
}
