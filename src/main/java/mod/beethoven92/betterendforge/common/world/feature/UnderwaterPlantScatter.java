package mod.beethoven92.betterendforge.common.world.feature;

import java.util.Random;

import mod.beethoven92.betterendforge.common.util.FeatureHelper;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public abstract class UnderwaterPlantScatter extends ScatterFeature
{
	private static final Mutable POS = new Mutable();
	
	public UnderwaterPlantScatter(int radius)
	{
		super(radius);
	}
	
	@Override
	public boolean generate(World world, Random rand, BlockPos pos)
	{
		return canGenerateInWater() && super.generate(world, rand, pos);
	}

	protected boolean canGenerateInWater()
	{
		return FeatureHelper.canGenerateInWater();
	}

	@Override
	protected BlockPos getCenterGround(World world, BlockPos pos) 
	{
		POS.setX(pos.getX());
		POS.setZ(pos.getZ());
		POS.setY(0);
		return getGround(world, POS).toImmutable();
	}
	
	@Override
	public boolean canGenerate(World world, Random random, BlockPos center, BlockPos blockPos, float radius) 
	{
		return world.getBlockState(blockPos).getMaterial() == Material.WATER;
	}
	
	@Override
	protected boolean canSpawn(World world, BlockPos pos)
	{
		return world.getBlockState(pos).getMaterial() == Material.WATER;
	}

	@Override
	protected boolean getGroundPlant(World world, BlockPos.MutableBlockPos pos) {
		return getGround(world, pos).getY() < 128;
	}
	
	@Override
	protected int getYOffset() 
	{
		return -5;
	}
	
	@Override
	protected int getChance() 
	{
		return 5;
	}
	
	private BlockPos getGround(World world, BlockPos.MutableBlockPos pos)
	{
		IBlockState state = world.getBlockState(pos);
		while (pos.getY() < 128 && !(state.getBlock()==Blocks.WATER || state.getBlock()==Blocks.FLOWING_WATER))
		{
			pos.setY(pos.getY() + 1);
			state = world.getBlockState(pos);
		}
		return pos;
	}
}
