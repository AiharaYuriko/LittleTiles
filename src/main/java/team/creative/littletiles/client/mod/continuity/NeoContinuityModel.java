package team.creative.littletiles.client.mod.continuity;

import java.util.List;
import java.util.ArrayList;
import java.util.function.Function;
import java.util.concurrent.atomic.AtomicBoolean;

import me.pepperbell.continuity.api.client.ContinuityFeatureStates;
import me.pepperbell.continuity.client.config.ContinuityConfig;
import me.pepperbell.continuity.client.model.CtmBakedModel;
import me.pepperbell.continuity.client.model.EmissiveBakedModel;
import me.pepperbell.continuity.client.model.QuadProcessors;
import me.pepperbell.continuity.client.util.RenderUtil;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import team.creative.littletiles.LittleTiles;

/** A per-box adapter for the directional source quads consumed by stock CreativeCore. */
public final class NeoContinuityModel extends CtmBakedModel {
    private static final AtomicBoolean REPORTED_FAILURE = new AtomicBoolean();
    private static final ThreadLocal<TileTransform> TRANSFORM = ThreadLocal.withInitial(TileTransform::new);
    private final BlockAndTintGetter view;
    private final BlockPos pos;
    private final BlockState appearance;
    private final Function<TextureAtlasSprite, QuadProcessors.Slice> rules;

    private NeoContinuityModel(BakedModel model, BlockAndTintGetter view, BlockPos pos, BlockState state) {
        super(model, state);
        this.view = view;
        this.pos = pos;
        appearance = state.getAppearance(view, pos, Direction.DOWN, state, pos);
        rules = QuadProcessors.getCache(appearance);
    }

    public static BakedModel forTile(BakedModel model, BlockAndTintGetter view, BlockPos pos, BlockState state) {
        BakedModel ctm = model instanceof EmissiveBakedModel emissive ? emissive.getWrappedModel() : model;
        if (!(ctm instanceof CtmBakedModel) || !ContinuityConfig.INSTANCE.connectedTextures.get()
                || !ContinuityFeatureStates.get().getConnectedTexturesState().isEnabled() || RendererAccess.INSTANCE.getRenderer() == null)
            return model;
        return new NeoContinuityModel(model, view, pos, state);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
        var source = super.getQuads(state, side, random, data, layer);
        if (source.isEmpty() || source.stream().noneMatch(quad -> rules.apply(quad.getSprite()).processors().length > 0))
            return source;
        var transform = TRANSFORM.get();
        var renderer = RendererAccess.INSTANCE.getRenderer();
        var mesh = renderer.meshBuilder();
        long seed = state.getSeed(pos);
        try {
            // LT determines face visibility after cutting. Full-block culling would drop the cut walls.
            transform.prepare(view, appearance, state, pos, () -> { random.setSeed(seed); return random; }, null, false, rules);
            var material = renderer.materialFinder().clear().find();
            for (var quad : source) {
                var emitter = mesh.getEmitter().fromVanilla(quad, material, side);
                if (transform.transform(emitter))
                    emitter.emit();
            }
            transform.flush(mesh.getEmitter());
            var finder = RenderUtil.getSpriteFinder();
            List<BakedQuad> result = new ArrayList<>(source.size());
            mesh.build().forEach(quad -> result.add(quad.toBakedQuad(finder.find(quad))));
            return result;
        } catch (RuntimeException | LinkageError failure) {
            if (REPORTED_FAILURE.compareAndSet(false, true))
                LittleTiles.LOGGER.warn("Using original tile quads after NeoContinuity failed for {}", state, failure);
            return source;
        } finally {
            transform.reset();
        }
    }

    private static final class TileTransform extends CtmQuadTransform {
        void flush(QuadEmitter nativeEmitter) {
            processingContext.outputTo(nativeEmitter);
        }
    }
}
