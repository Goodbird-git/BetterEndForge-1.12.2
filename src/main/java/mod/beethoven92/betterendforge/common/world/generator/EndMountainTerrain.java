package mod.beethoven92.betterendforge.common.world.generator;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

import git.jbredwards.nether_api.api.world.INetherAPIChunkGenerator;
import mod.beethoven92.betterendforge.common.init.ModBiomes;
import mod.beethoven92.betterendforge.common.init.ModBlocks;
import mod.beethoven92.betterendforge.common.world.biome.BetterEndBiome;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.chunk.ChunkPrimer;

/** Raises the terrain of the crystal and painted mountains after the biome surfaces are built. */
public final class EndMountainTerrain
{
	private static final Map<BiomeProvider, TransitionCache> TRANSITIONS = new WeakHashMap<>();
	private static volatile SeededNoise cachedNoise;

	private EndMountainTerrain() {}

	private static MountainNoise noise(long seed)
	{
		SeededNoise current = cachedNoise;
		if (current == null || current.seed != seed)
		{
			current = new SeededNoise(seed);
			cachedNoise = current;
		}
		return current.noise;
	}

	public static boolean matches(Biome biome, BetterEndBiome expected)
	{
		return biome == expected.getBiome() || biome == expected.getActualBiome()
				|| expected.getID().equals(biome.getRegistryName());
	}

	private static int terrainKind(Biome biome)
	{
		if (matches(biome, ModBiomes.PAINTED_MOUNTAINS)) return BiomeTransitionField.MOUNTAIN | BiomeTransitionField.PAINTED;
		if (matches(biome, ModBiomes.CRYSTAL_MOUNTAINS)) return BiomeTransitionField.MOUNTAIN;
		return 0;
	}

	public static void buildChunk(INetherAPIChunkGenerator generator, ChunkPrimer primer, int chunkX, int chunkZ)
	{
		World world = generator.getWorld();
		BiomeTransitionField edges = transitionField(world, chunkX, chunkZ);
		if (!edges.isActive()) return;
		MountainNoise noise = noise(world.getSeed());
		MountainDomes domes = new MountainDomes(noise, world.getSeed(), chunkX, chunkZ);
		IslandEdgeField island = null;
		for (int x = chunkX << 4; x < (chunkX << 4) + 16; x++)
		{
			for (int z = chunkZ << 4; z < (chunkZ << 4) + 16; z++)
			{
				double blend = MountainNoise.smoothstep(-4, 16, edges.distance(BiomeTransitionField.MOUNTAIN, x, z));
				if (blend == 0) continue;
				int span = OriginalIslandTerrain.span(generator, x, z);
				if (!OriginalIslandTerrain.supported(span)) continue;
				if (island == null)
				{
					island = new IslandEdgeField(chunkX, chunkZ, 24,
							(px, pz) -> OriginalIslandTerrain.supported(OriginalIslandTerrain.span(generator, px, pz)));
				}
				// Mountains flatten towards the edge and the thin parts of an island.
				int thickness = (span >> 8) - (span & 255) + 1;
				double islandBlend = MountainNoise.smoothstep(2, noise.mountainCoastWidth(x, z), island.distance(x, z))
						* MountainNoise.smoothstep(4, 12, thickness);
				if (islandBlend == 0) continue;
				double painted = MountainNoise.smoothstep(-8, 8, edges.distance(BiomeTransitionField.PAINTED, x, z));
				int kind = terrainKind(world.getBiomeProvider().getBiome(new BlockPos(x, 0, z)));
				buildColumn(primer, noise, world.getSeed(), x, z, kind, domes.height(x, z, painted), blend * islandBlend, islandBlend, painted);
			}
		}
	}

	private static synchronized BiomeTransitionField transitionField(World world, int chunkX, int chunkZ)
	{
		BiomeProvider provider = world.getBiomeProvider();
		TransitionCache cache = TRANSITIONS.computeIfAbsent(provider, ignored -> new TransitionCache());
		long key = ((long) chunkX << 32) ^ (chunkZ & 0xffffffffL);
		return cache.computeIfAbsent(key, ignored -> new BiomeTransitionField(chunkX, chunkZ,
				(x, z) -> terrainKind(provider.getBiome(new BlockPos(x, 0, z)))));
	}

	private static void buildColumn(ChunkPrimer primer, MountainNoise noise, long seed, int x, int z, int kind,
			double height, double blend, double islandBlend, double painted)
	{
		int lx = x & 15, lz = z & 15;
		int ground = 255;
		while (ground > 0 && primer.getBlockState(lx, ground, lz).getBlock() == Blocks.AIR) ground--;
		IBlockState cap = primer.getBlockState(lx, ground, lz);
		double elevation = Math.min(235, ground + height * blend);
		int top = (int) Math.round(elevation);
		int foundation = Math.max(1, Math.min(ground, top - 3));
		int max = Math.max(ground, Math.min(239, (int) Math.ceil(elevation + 4 * blend)));
		int highest = foundation;
		PaintedStrata strata = painted > 0 ? new PaintedStrata(noise, seed, x, z) : null;
		for (int y = foundation; y <= max; y++)
		{
			double perturbation = noise.rockDensity(x, y, z, elevation) - (elevation - y)
					+ noise.mountainCliffNoise(x, y, z) * (1 - islandBlend);
			if (y > Math.min(ground, top) && elevation - y + perturbation * blend < 0)
			{
				primer.setBlockState(lx, y, lz, Blocks.AIR.getDefaultState());
				continue;
			}
			highest = y;
			if (y <= ground && y < top - 3) continue;
			primer.setBlockState(lx, y, lz, rock(x, y, z, blend > 0.01 ? painted : 0, strata));
		}
		if ((kind & BiomeTransitionField.PAINTED) != 0)
		{
			cap = rock(x, highest, z, painted, strata);
		}
		else if ((kind & BiomeTransitionField.MOUNTAIN) != 0)
		{
			cap = noise.hasMoss(x, z) ? ModBlocks.CRYSTAL_MOSS.getDefaultState() : Blocks.END_STONE.getDefaultState();
		}
		primer.setBlockState(lx, highest, lz, cap);
	}

	private static IBlockState rock(int x, int y, int z, double painted, PaintedStrata strata)
	{
		return painted > materialSample(x, y, z) ? strata.at(y) : Blocks.END_STONE.getDefaultState();
	}

	private static double materialSample(int x, int y, int z)
	{
		long hash = x * 73428767L ^ z * 912931L ^ y * 42317861L;
		hash = (hash ^ hash >>> 13) * 1274126177L;
		return (hash & 65535) / 65536.0;
	}

	private static final class SeededNoise
	{
		final long seed;
		final MountainNoise noise;

		SeededNoise(long seed)
		{
			this.seed = seed;
			this.noise = new MountainNoise(seed);
		}
	}

	private static final class TransitionCache extends LinkedHashMap<Long, BiomeTransitionField>
	{
		TransitionCache()
		{
			super(64, 0.75F, true);
		}

		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, BiomeTransitionField> eldest)
		{
			return size() > 64;
		}
	}
}
