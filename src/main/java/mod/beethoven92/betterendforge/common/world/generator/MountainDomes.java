package mod.beethoven92.betterendforge.common.world.generator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import mod.beethoven92.betterendforge.common.util.ModMathHelper;

/** The overlapping domes that shape the mountains around one chunk. */
final class MountainDomes
{
	private static final int SPACING = 48, MAX_RADIUS = 100;

	private final List<Dome> domes = new ArrayList<>();
	private final MountainNoise noise;

	MountainDomes(MountainNoise noise, long seed, int chunkX, int chunkZ)
	{
		this.noise = noise;
		int startX = chunkX << 4, startZ = chunkZ << 4;
		for (int cellX = Math.floorDiv(startX - MAX_RADIUS, SPACING); cellX <= Math.floorDiv(startX + 15 + MAX_RADIUS, SPACING); cellX++)
		{
			for (int cellZ = Math.floorDiv(startZ - MAX_RADIUS, SPACING); cellZ <= Math.floorDiv(startZ + 15 + MAX_RADIUS, SPACING); cellZ++)
			{
				Dome dome = new Dome(new Random(seed ^ cellX * 341873128712L ^ cellZ * 132897987541L), cellX, cellZ);
				if (dome.touches(startX, startZ)) domes.add(dome);
			}
		}
	}

	/** Height above the island. Crystal mountains are pointed, painted mountains are round. */
	double height(int x, int z, double painted)
	{
		double pointed = 0, round = 0;
		for (Dome dome : domes)
		{
			double dx = x - dome.x, dz = z - dome.z;
			double distance = (dx * dx + dz * dz) / (dome.radius * dome.radius);
			if (distance >= 1) continue;
			if (painted < 1) pointed = Math.max(pointed, (1 - Math.pow(distance, 0.3)) * dome.pointedHeight);
			if (painted > 0) round = Math.max(round, (1 - distance) * dome.roundHeight);
		}
		return BiomeTransitionField.mix(pointed * noise.relief(x, z, 0.8), round * noise.relief(x, z, 0.9), painted);
	}

	private static final class Dome
	{
		final double x, z;
		final float radius, pointedHeight, roundHeight;

		Dome(Random random, int cellX, int cellZ)
		{
			x = (cellX + random.nextDouble()) * SPACING;
			z = (cellZ + random.nextDouble()) * SPACING;
			radius = ModMathHelper.randRange(50F, (float) MAX_RADIUS, random);
			pointedHeight = radius * ModMathHelper.randRange(0.8F, 1.2F, random);
			roundHeight = radius * ModMathHelper.randRange(0.4F, 0.6F, random);
		}

		boolean touches(int startX, int startZ)
		{
			double dx = Math.max(0, Math.max(startX - x, x - startX - 15));
			double dz = Math.max(0, Math.max(startZ - z, z - startZ - 15));
			return dx * dx + dz * dz < radius * radius;
		}
	}
}
