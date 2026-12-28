package mod.beethoven92.betterendforge.common.block.template;

import git.jbredwards.fluidlogged_api.api.block.IFluidloggable;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.common.Optional;

@Optional.Interface(iface = "git.jbredwards.fluidlogged_api.api.block.IFluidloggable", modid = "fluidlogged_api", striprefs = true)
public class UnderwaterWallPlantBlock extends WallPlantBlock implements IFluidloggable
{
	public UnderwaterWallPlantBlock()
	{
		super(UnderwaterPlantMaterial.INSTANCE);
	}

	public boolean isValidPosition(IBlockState state, World worldIn, BlockPos pos)
	{
		return worldIn.getBlockState(pos).getMaterial() == Material.WATER && super.isValidPosition(state, worldIn, pos);
	}

	@Override
	public boolean canPlaceBlockAt(World worldIn, BlockPos pos)
	{
		return worldIn.getBlockState(pos).getMaterial() == Material.WATER && super.canPlaceBlockAt(worldIn, pos);
	}

//	@Override
//	public boolean isValidPosition(IBlockState state, IBlockAccess worldIn, BlockPos pos)
//	{
//		return worldIn.getBlockState(pos).getMaterial() == Material.WATER && super.isValidPosition(state, worldIn, pos);
//	}

}
