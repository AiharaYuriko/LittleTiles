package team.creative.littletiles.mixin.fusion;

import java.util.Map;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import team.creative.littletiles.client.render.material.FusionPillarModels;

@Mixin(value = ModelManager.class, remap = false)
public class ModelManagerMixin {
    @ModifyReturnValue(method = "lambda$loadBlockModels$7", at = @At("RETURN"), require = 1)
    private static Map<ResourceLocation, Resource> littletiles$completePillars(Map<ResourceLocation, Resource> models) {
        return FusionPillarModels.complete(models);
    }
}
