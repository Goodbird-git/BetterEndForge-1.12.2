package mod.beethoven92.betterendforge.common.world.generator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.WeakHashMap;

import git.jbredwards.nether_api.api.world.INetherAPIChunkGenerator;
import mod.beethoven92.betterendforge.common.init.ModBiomes;
import mod.beethoven92.betterendforge.common.init.ModBlocks;
import mod.beethoven92.betterendforge.common.util.ModMathHelper;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkPrimer;

/** Carves the lakes of the megalake biomes into the terrain after the biome surfaces are built. */
public final class MegalakeTerrain
{
	private static final Map<INetherAPIChunkGenerator, LakeCache> LAKES = new WeakHashMap<>();
	private static final int SPACING = 4, SEPARATION = 1, SALT = 1237890;
	private static final int REACH = 84, CLAMP_RADIUS = 8, LEVEL_TOLERANCE = 8, MAX_DROP = 6;
	private static final int SHELL_DEPTH = 4, BRIDGE_DEPTH = 8;
	/** Columns of the chunk plus one neighbouring column on every side. */
	private static final int SIZE = 18;
	private static final int SAMPLES = SIZE + CLAMP_RADIUS * 2;
	private static final int NONE = 0, MEGALAKE = 1, GROVE = 2;
	private static final byte AIR = 0, GROUND = 1, WATER = 2, END_STONE = 3, SHORE = 4, DUST = 5;
	private static final float[] CLAMP_WEIGHTS = new float[(CLAMP_RADIUS * 2 + 1) * (CLAMP_RADIUS * 2 + 1)];

	static
	{
		for (int x = -CLAMP_RADIUS; x <= CLAMP_RADIUS; x++)
			for (int z = -CLAMP_RADIUS; z <= CLAMP_RADIUS; z++)
				CLAMP_WEIGHTS[(x + CLAMP_RADIUS) * (CLAMP_RADIUS * 2 + 1) + z + CLAMP_RADIUS] = 1 - (float) Math.sqrt(x * x + z * z) / CLAMP_RADIUS;
	}

	private MegalakeTerrain() {}

	public static void buildChunk(INetherAPIChunkGenerator generator, ChunkPrimer primer, int chunkX, int chunkZ)
	{
		List<Lake> lakes = lakesNear(generator, chunkX, chunkZ);
		if (lakes.isEmpty()) return;

		int startX = (chunkX << 4) - 1, startZ = (chunkZ << 4) - 1;
		int[] kinds = new int[SAMPLES * SAMPLES], heights = new int[SAMPLES * SAMPLES];
		for (int x = 0; x < SAMPLES; x++)
			for (int z = 0; z < SAMPLES; z++)
			{
				int wx = startX - CLAMP_RADIUS + x, wz = startZ - CLAMP_RADIUS + z;
				kinds[x * SAMPLES + z] = kind(generator.getWorld(), wx, wz);
				heights[x * SAMPLES + z] = height(generator, wx, wz);
			}

		byte[][] columns = new byte[SIZE * SIZE][];
		boolean carved = false;
		for (int x = 0; x < SIZE; x++)
			for (int z = 0; z < SIZE; z++)
			{
				byte[] column = new byte[256];
				int span = OriginalIslandTerrain.span(generator, startX + x, startZ + z);
				if (span >= 0) Arrays.fill(column, span & 255, (span >> 8) + 1, GROUND);
				columns[x * SIZE + z] = column;
				for (Lake lake : lakes)
				{
					float clamp = heightClamp(lake, kinds, heights, x, z);
					if (clamp >= 0.01F) carved |= lake.carve(column, startX + x, startZ + z, clamp);
				}
			}
		if (!carved) return;

		for (int x = 1; x < SIZE - 1; x++)
			for (int z = 1; z < SIZE - 1; z++)
				writeColumn(primer, x - 1, z - 1, height(generator, startX + x, startZ + z), seal(columns, x, z));
	}

	/** Returns the column with solid blocks wherever its water would run out sideways or downwards. */
	private static byte[] seal(byte[][] columns, int x, int z)
	{
		byte[] column = columns[x * SIZE + z].clone();
		byte[][] sides = {columns[(x - 1) * SIZE + z], columns[(x + 1) * SIZE + z], columns[x * SIZE + z - 1], columns[x * SIZE + z + 1]};
		boolean dam = false;
		for (int y = 254; y > 0; y--)
		{
			if (column[y] != WATER)
			{
				dam = false;
				continue;
			}
			for (int i = 0; i < sides.length && !dam; i++)
			{
				dam = sides[i][y] == AIR;
			}
			if (dam) column[y] = column[y + 1] == AIR ? SHORE : END_STONE;
			if (column[y - 1] == AIR) fillBelow(column, y - 1);
		}
		return column;
	}

	/** Closes small gaps below the water completely, bigger ones only get a shell. */
	private static void fillBelow(byte[] column, int from)
	{
		int ground = from;
		while (ground > 0 && from - ground < BRIDGE_DEPTH && column[ground] == AIR) ground--;
		int depth = column[ground] == AIR ? SHELL_DEPTH : BRIDGE_DEPTH;
		for (int y = from; y > 0 && y > from - depth && column[y] == AIR; y--)
		{
			column[y] = END_STONE;
		}
	}

	private static void writeColumn(ChunkPrimer primer, int x, int z, int height, byte[] column)
	{
		// Columns raised by a neighbouring mountain stay as they are.
		if (primer.getBlockState(x, height, z).getBlock() != Blocks.AIR) return;
		IBlockState surface = height == 0 ? Blocks.END_STONE.getDefaultState() : primer.getBlockState(x, height - 1, z);
		if (surface.getBlock() == Blocks.AIR) surface = Blocks.END_STONE.getDefaultState();
		for (int y = 1; y < 255; y++)
		{
			switch (column[y])
			{
				case AIR: if (y < height) primer.setBlockState(x, y, z, Blocks.AIR.getDefaultState()); break;
				case WATER: primer.setBlockState(x, y, z, Blocks.WATER.getDefaultState()); break;
				case END_STONE: primer.setBlockState(x, y, z, Blocks.END_STONE.getDefaultState()); break;
				case SHORE: primer.setBlockState(x, y, z, surface); break;
				case DUST: primer.setBlockState(x, y, z, ModBlocks.ENDSTONE_DUST.getDefaultState()); break;
			}
		}
	}

	/** Share of the surroundings that belongs to the biome of the lake and lies at about the same height. */
	private static float heightClamp(Lake lake, int[] kinds, int[] heights, int x, int z)
	{
		float sum = 0, max = 0;
		for (int dx = -CLAMP_RADIUS; dx <= CLAMP_RADIUS; dx++)
			for (int dz = -CLAMP_RADIUS; dz <= CLAMP_RADIUS; dz++)
			{
				float weight = CLAMP_WEIGHTS[(dx + CLAMP_RADIUS) * (CLAMP_RADIUS * 2 + 1) + dz + CLAMP_RADIUS];
				if (weight <= 0) continue;
				max += weight;
				int i = (x + CLAMP_RADIUS + dx) * SAMPLES + z + CLAMP_RADIUS + dz;
				if (kinds[i] == lake.kind && Math.abs(heights[i] - lake.y) < LEVEL_TOLERANCE) sum += weight;
			}
		return sum / max;
	}

	private static int kind(World world, int x, int z)
	{
		Biome biome = world.getBiomeProvider().getBiome(new BlockPos(x, 0, z));
		if (EndMountainTerrain.matches(biome, ModBiomes.MEGALAKE)) return MEGALAKE;
		return EndMountainTerrain.matches(biome, ModBiomes.MEGALAKE_GROVE) ? GROVE : NONE;
	}

	/** First free block above the terrain, 0 if there is none. */
	private static int height(INetherAPIChunkGenerator generator, int x, int z)
	{
		int span = OriginalIslandTerrain.span(generator, x, z);
		return span < 0 ? 0 : (span >> 8) + 1;
	}

	private static synchronized List<Lake> lakesNear(INetherAPIChunkGenerator generator, int chunkX, int chunkZ)
	{
		LakeCache cache = LAKES.computeIfAbsent(generator, ignored -> new LakeCache());
		List<Lake> lakes = new ArrayList<>();
		int range = (REACH >> 4) + 1;
		for (int cellX = Math.floorDiv(chunkX - range, SPACING); cellX <= Math.floorDiv(chunkX + range, SPACING); cellX++)
			for (int cellZ = Math.floorDiv(chunkZ - range, SPACING); cellZ <= Math.floorDiv(chunkZ + range, SPACING); cellZ++)
			{
				int x = cellX, z = cellZ;
				long key = ((long) x << 32) ^ (z & 0xffffffffL);
				cache.computeIfAbsent(key, ignored -> Optional.ofNullable(createLake(generator, x, z)))
						.filter(lake -> lake.isNear(chunkX, chunkZ)).ifPresent(lakes::add);
			}
		return lakes;
	}

	private static Lake createLake(INetherAPIChunkGenerator generator, int cellX, int cellZ)
	{
		World world = generator.getWorld();
		Random random = new Random(cellX * 341873128712L + cellZ * 132897987541L + world.getSeed() + SALT);
		int x = (cellX * SPACING + random.nextInt(SPACING - SEPARATION)) * 16 + ModMathHelper.randRange(4, 12, random);
		int z = (cellZ * SPACING + random.nextInt(SPACING - SEPARATION)) * 16 + ModMathHelper.randRange(4, 12, random);
		int kind = kind(world, x, z);
		if (kind == NONE) return null;
		int y = height(generator, x, z);
		if (y <= 5) return null;
		float radius = kind == MEGALAKE ? ModMathHelper.randRange(32, 64, random) : ModMathHelper.randRange(20, 40, random);
		float depth = kind == MEGALAKE ? ModMathHelper.randRange(7, 15, random) : ModMathHelper.randRange(5, 10, random);
		// No lakes that would hang over the edge of an island.
		int distance = (int) radius;
		if (height(generator, x - distance, z) < y - MAX_DROP || height(generator, x + distance, z) < y - MAX_DROP
				|| height(generator, x, z - distance) < y - MAX_DROP || height(generator, x, z + distance) < y - MAX_DROP) return null;
		return new Lake(kind, x, y, z, radius, depth, random.nextInt());
	}

	private static final class Lake
	{
		final int kind, x, y, z;
		final float radius, depth;
		final OpenSimplexNoise noise;

		Lake(int kind, int x, int y, int z, float radius, float depth, int seed)
		{
			this.kind = kind;
			this.x = x;
			this.y = y;
			this.z = z;
			this.radius = radius;
			this.depth = depth;
			this.noise = new OpenSimplexNoise(seed);
		}

		boolean isNear(int chunkX, int chunkZ)
		{
			return Math.abs((chunkX << 4) + 8 - x) <= REACH + 9 && Math.abs((chunkZ << 4) + 8 - z) <= REACH + 9;
		}

		boolean carve(byte[] column, int wx, int wz, float clamp)
		{
			double nx = wx * 0.1, nz = wz * 0.1;
			double dx = wx - x + noise.eval(nx, nz, 100) * 10;
			double dz = wz - z + noise.eval(nx, nz, -100) * 10;
			double inner = radius * clamp;
			double outer = (inner + 8) * (inner + 8) + 100;
			inner *= inner;
			double horizontal = dx * dx + dz * dz;
			if (horizontal > outer) return false;

			double offset = noise.eval(nx, nz) * 1.5 + 1.5;
			byte shore = noise.eval(nx, nz, 200) < 0 ? END_STONE : SHORE;
			boolean carved = false;
			for (int i = (int) Math.floor(y + depth); i >= Math.max(1, (int) Math.floor(y - depth - 8)); i--)
			{
				int by = (int) (i + offset);
				double dy = (i - y) * radius / depth;
				double distance = horizontal + dy * dy;
				if (distance < inner)
				{
					if (column[by] == WATER) continue;
					column[by] = by < y ? WATER : AIR;
					carved = true;
				}
				else if (distance <= outer && by < y && column[by] == AIR)
				{
					column[by] = column[by + 1] == AIR ? shore : column[by + 1] == WATER ? DUST : END_STONE;
					carved = true;
				}
			}
			return carved;
		}
	}

	private static final class LakeCache extends LinkedHashMap<Long, Optional<Lake>>
	{
		LakeCache()
		{
			super(256, 0.75F, true);
		}

		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, Optional<Lake>> eldest)
		{
			return size() > 256;
		}
	}
}
