package mod.beethoven92.betterendforge.mixin.minecraft;

import git.jbredwards.nether_api.api.world.INetherAPIChunkGenerator;
import git.jbredwards.nether_api.mod.common.world.gen.ChunkGeneratorTheEnd;
import mod.beethoven92.betterendforge.common.world.generator.EndMountainTerrain;
import mod.beethoven92.betterendforge.common.world.generator.MegalakeTerrain;
import net.minecraft.world.chunk.ChunkPrimer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGeneratorTheEnd.class)
public abstract class EndMountainTerrainMixin {
    @Inject(method = "buildSurfaces", at = @At("TAIL"), remap = false)
    private void be_buildMountains(int chunkX, int chunkZ, ChunkPrimer primer, CallbackInfo ci) {
        EndMountainTerrain.buildChunk((INetherAPIChunkGenerator) this, primer, chunkX, chunkZ);
        MegalakeTerrain.buildChunk((INetherAPIChunkGenerator) this, primer, chunkX, chunkZ);
    }
}
