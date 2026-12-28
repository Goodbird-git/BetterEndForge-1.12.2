package mod.beethoven92.betterendforge.mixin.minecraft;

import mod.beethoven92.betterendforge.common.util.EndPillarData;
import mod.beethoven92.betterendforge.common.world.generator.GeneratorOptions;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenSpikes;
import net.minecraftforge.common.DimensionManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenSpikes.EndSpike.class)
public abstract class EndSpikeMixin {
    @Final
    @Shadow
    private int height;

    //Used to return the appropriate height of the replaced pillars
    @Inject(method = "getHeight", at = @At("HEAD"), cancellable = true)
    private void be_getSpikeHeight(CallbackInfoReturnable<Integer> info) {

        if (!GeneratorOptions.isDirectSpikeHeight()) {
            World end = DimensionManager.getWorld(1);
            int minY = end == null ? 65 : EndPillarData.getGroundHeight(end, (WorldGenSpikes.EndSpike) (Object) this);
            int maxY = minY + height - 54;
            info.setReturnValue(maxY);
        }
    }
}
