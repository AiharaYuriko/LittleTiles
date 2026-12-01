package team.creative.littletiles.mixin.fusion;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;
import team.creative.littletiles.client.render.material.ConnectedMaterialState;
import team.creative.littletiles.client.render.material.FusionPillars;

@Mixin(value = SectionCompiler.class, remap = false)
public class SectionCompilerMixin {
    @ModifyVariable(method = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;Ljava/util/List;)Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;",
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getRenderShape()Lnet/minecraft/world/level/block/RenderShape;")),
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/chunk/SectionCompiler;blockRenderer:Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;", ordinal = 0),
            ordinal = 0, require = 1)
    private BlockState littletiles$pillarState(BlockState state, @Local(argsOnly = true) RenderChunkRegion region, @Local(ordinal = 2) BlockPos pos) {
        return ConnectedMaterialState.supports(state) ? FusionPillars.displayState(region, pos, state, true) : state;
    }
}
