package mod.beethoven92.betterendforge.common.world.feature;

import java.util.Random;

import mod.beethoven92.betterendforge.common.init.ModBiomes;
import mod.beethoven92.betterendforge.common.init.ModBlocks;
import mod.beethoven92.betterendforge.common.init.ModTags;
import mod.beethoven92.betterendforge.common.util.BlockHelper;
import mod.beethoven92.betterendforge.common.util.ModMathHelper;
import mod.beethoven92.betterendforge.common.world.generator.EndMountainTerrain;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;

public class CrystalMountainFeature extends WorldGenerator
{
	private static final int MIN_HEIGHT = 55, BIG_MIN_HEIGHT = 72, BIG_MAX_COUNT = 6;
	private static final float MOSS_CHANCE = 0.02F, STONE_CHANCE = 0.03F;

	@Override
	public boolean generate(World world, Random random, BlockPos origin)
	{
		// Leaning crystals stay inside the four loaded chunks
		int startX = (origin.getX() & ~15) + 8, startZ = (origin.getZ() & ~15) + 8;
		for (int x = startX; x < startX + 16; x++)
		{
			for (int z = startZ; z < startZ + 16; z++)
			{
				if (random.nextFloat() >= STONE_CHANCE) continue;
				BlockPos ground = getGround(world, x, z);
				if (ground == null) continue;
				if (world.getBlockState(ground).getBlock() == ModBlocks.CRYSTAL_MOSS && random.nextFloat() >= MOSS_CHANCE / STONE_CHANCE) continue;
				generateCrystal(world, random, ground.up(), 1, random.nextInt(2));
			}
		}

		int centerHeight = world.getHeight(startX + 8, startZ + 8);
		int bigCount = MathHelper.clamp((centerHeight - BIG_MIN_HEIGHT) / 5, 0, BIG_MAX_COUNT);
		for (int i = 0; i < bigCount; i++)
		{
			int radius = 2 + random.nextInt(2);
			int x = startX + radius + random.nextInt(16 - radius * 2);
			int z = startZ + radius + random.nextInt(16 - radius * 2);
			BlockPos ground = getGround(world, x, z);
			if (ground != null && ground.getY() >= BIG_MIN_HEIGHT) generateCrystal(world, random, ground.up(), radius, random.nextFloat());
		}
		return true;
	}

	private void generateCrystal(World world, Random random, BlockPos pos, int radius, float fill)
	{
		int size = MathHelper.floor(fill * radius + radius + 0.5F);
		int height = MathHelper.floor(radius * ModMathHelper.randRange(1.5F, 3F, random)
				+ Math.max(0, pos.getY() - 68) * 0.27F * (radius - 1));
		int base = pos.getY() - 3 - random.nextInt(5) - Math.max(0, 3 - radius);
		int top = Math.min(240, pos.getY() + height);
		int length = top - base;

		// The crystal leans in the same direction in which its tip is slanted
		double angle = random.nextDouble() * Math.PI * 2;
		double dirX = Math.sin(angle), dirZ = Math.cos(angle);
		int lean = Math.min(radius + random.nextInt(radius + 1), length / 2);
		int slant = Math.min(radius + random.nextInt(radius + 1), length / 2);
		for (int y = base; y <= top + slant; y++)
		{
			double progress = (double) (y - base) / length;
			int centerX = pos.getX() + (int) Math.round(dirX * lean * progress);
			int centerZ = pos.getZ() + (int) Math.round(dirZ * lean * progress);
			for (int dx = -radius; dx <= radius; dx++)
			{
				for (int dz = -radius; dz <= radius; dz++)
				{
					if (Math.abs(dx) + Math.abs(dz) >= size) continue;
					if (y >= top + Math.round((dirX * dx + dirZ * dz) / radius * slant)) continue;
					BlockPos target = new BlockPos(centerX + dx, y, centerZ + dz);
					IBlockState state = world.getBlockState(target);
					if (state.getBlock() == Blocks.AIR || ModTags.GEN_TERRAIN.contains(state.getBlock()))
					{
						BlockHelper.setWithoutUpdate(world, target, ModBlocks.AURORA_CRYSTAL);
					}
				}
			}
		}
	}

	/** The topmost block or null if no crystal can stand on it. */
	private static BlockPos getGround(World world, int x, int z)
	{
		BlockPos pos = world.getHeight(new BlockPos(x, 0, z)).down();
		boolean valid = pos.getY() >= MIN_HEIGHT && ModTags.GEN_TERRAIN.contains(world.getBlockState(pos).getBlock())
				&& EndMountainTerrain.matches(world.getBiome(pos), ModBiomes.CRYSTAL_MOUNTAINS);
		return valid ? pos : null;
	}
}
