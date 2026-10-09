package mod.beethoven92.betterendforge.common.world.generator;

import java.util.Random;

import mod.beethoven92.betterendforge.common.init.ModBlocks;
import mod.beethoven92.betterendforge.common.util.ModMathHelper;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

/** The stripes of the painted mountains in one column. Every area has its own random order of layers. */
final class PaintedStrata
{
	private static final int AREA_SIZE = 96;
	private static final IBlockState[] VARIANTS = {
			Blocks.END_STONE.getDefaultState(),
			ModBlocks.FLAVOLITE.stone.getDefaultState(),
			ModBlocks.VIOLECITE.stone.getDefaultState()
	};

	private final IBlockState[] layers;
	private final double offset;

	PaintedStrata(MountainNoise noise, long seed, int x, int z)
	{
		layers = layers(areaSeed(seed, x + noise.strataAreaWarp(x, z), z + noise.strataAreaWarp(z, x)));
		offset = noise.strataOffset(x, z);
	}

	IBlockState at(int y)
	{
		return layers[Math.floorMod(ModMathHelper.floor((y + offset) * 0.65), layers.length)];
	}

	private static IBlockState[] layers(long areaSeed)
	{
		Random random = new Random(areaSeed);
		float radius = ModMathHelper.randRange(50F, 100F, random);
		float height = radius * ModMathHelper.randRange(0.4F, 0.6F, random);
		int count = ModMathHelper.floor(height * ModMathHelper.randRange(0.1F, 0.35F, random) + 1);
		IBlockState[] layers = new IBlockState[count];
		for (int i = 0; i < count; i++)
		{
			layers[i] = VARIANTS[random.nextInt(VARIANTS.length)];
		}
		return layers;
	}

	/** Seed of the area whose randomly placed center is closest. */
	private static long areaSeed(long seed, double x, double z)
	{
		int areaX = ModMathHelper.floor(x / AREA_SIZE), areaZ = ModMathHelper.floor(z / AREA_SIZE);
		double closest = Double.MAX_VALUE;
		long result = 0;
		for (int ax = areaX - 1; ax <= areaX + 1; ax++)
		{
			for (int az = areaZ - 1; az <= areaZ + 1; az++)
			{
				long areaSeed = seed ^ ax * 341873128712L ^ az * 132897987541L;
				Random random = new Random(areaSeed);
				double dx = (ax + random.nextDouble()) * AREA_SIZE - x;
				double dz = (az + random.nextDouble()) * AREA_SIZE - z;
				double distance = dx * dx + dz * dz;
				if (distance < closest)
				{
					closest = distance;
					result = random.nextLong();
				}
			}
		}
		return result;
	}
}
