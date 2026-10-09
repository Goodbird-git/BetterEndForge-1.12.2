package mod.beethoven92.betterendforge.common.world.generator;

import java.util.Random;

/** Noise fields for the mountain biomes. They only depend on the seed and world coordinates. */
public final class MountainNoise
{
	private final OpenSimplexNoise erosion, relief, detail, strata;

	public MountainNoise(long seed)
	{
		Random random = new Random(seed ^ 0x424554544552454EL);
		erosion = new OpenSimplexNoise(random.nextLong());
		relief = new OpenSimplexNoise(random.nextLong());
		detail = new OpenSimplexNoise(random.nextLong());
		strata = new OpenSimplexNoise(random.nextLong());
	}

	/** Factor that roughens the domes. */
	public double relief(int x, int z, double base)
	{
		double regional = (erosion.eval(x * 0.01, z * 0.01) * erosion.eval(x * 0.002, z * 0.002) + 1) * 0.7;
		return clamp(regional, 0, 1)
				* (relief.eval(x * 0.05, z * 0.05) * 0.3 + 0.7)
				* (relief.eval(x * 0.1, z * 0.1) * 0.1 + base);
	}

	/** Whether the top of a crystal mountain is covered in moss, leaves some bare patches. */
	public boolean hasMoss(int x, int z)
	{
		return relief.eval(z * 0.1, x * 0.1) + detail.eval(x * 0.9, z * 0.9) * 0.2 > -0.5;
	}

	/** A small 3-D perturbation breaks up upper cliffs without hollowing the foundation. */
	public double rockDensity(int x, int y, int z, double top)
	{
		return top - y + detail.eval(x * 0.055, y * 0.065, z * 0.055) * 3.5;
	}

	public double strataOffset(int x, int z)
	{
		return strata.eval(x * 0.07, z * 0.07) * 5 + strata.eval(x * 0.2, z * 0.2) * 2 + 7;
	}

	/** Bends the borders between areas with different stripes. */
	public double strataAreaWarp(int x, int z)
	{
		return strata.eval(x * 0.03, z * 0.03) * 12;
	}

	public double mountainCoastWidth(int x, int z)
	{
		return 16 + erosion.eval(x * 0.03, z * 0.03) * 4;
	}

	public double mountainCliffNoise(int x, int y, int z)
	{
		return erosion.eval(x * 0.035, y * 0.045, z * 0.035) * 6
				+ detail.eval(x * 0.10, y * 0.10, z * 0.10) * 1.5;
	}

	public static double smoothstep(double min, double max, double value)
	{
		double t = clamp((value - min) / (max - min), 0, 1);
		return t * t * (3 - 2 * t);
	}

	private static double clamp(double value, double min, double max)
	{
		return Math.max(min, Math.min(max, value));
	}
}
