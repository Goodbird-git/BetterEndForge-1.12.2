package mod.beethoven92.betterendforge.common.block;

import git.jbredwards.fluidlogged_api.api.block.IFluidloggable;
import java.util.EnumMap;
import java.util.Random;

import com.google.common.collect.Maps;

import mod.beethoven92.betterendforge.common.block.template.AttachedBlock;
import mod.beethoven92.betterendforge.common.init.ModBlocks;
import mod.beethoven92.betterendforge.common.init.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.common.Optional;

@Optional.Interface(iface = "git.jbredwards.fluidlogged_api.api.block.IFluidloggable", modid = "fluidlogged_api", striprefs = true)
public class SulphurCrystalBlock extends AttachedBlock implements IFluidloggable {
	private static final EnumMap<EnumFacing, AxisAlignedBB> BOUNDING_SHAPES = Maps.newEnumMap(EnumFacing.class);
	public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 2);

	static {
		BOUNDING_SHAPES.put(EnumFacing.UP, new AxisAlignedBB(0.125, 0.0, 0.125, 0.875, 0.5, 0.875));
		BOUNDING_SHAPES.put(EnumFacing.DOWN, new AxisAlignedBB(0.125, 0.5, 0.125, 0.875, 1.0, 0.875));
		BOUNDING_SHAPES.put(EnumFacing.NORTH, new AxisAlignedBB(0.125, 0.125, 0.5, 0.875, 0.875, 1.0));
		BOUNDING_SHAPES.put(EnumFacing.SOUTH, new AxisAlignedBB(0.125, 0.125, 0.0, 0.875, 0.875, 0.5));
		BOUNDING_SHAPES.put(EnumFacing.WEST, new AxisAlignedBB(0.5, 0.125, 0.125, 1.0, 0.875, 0.875));
		BOUNDING_SHAPES.put(EnumFacing.EAST, new AxisAlignedBB(0.0, 0.125, 0.125, 0.5, 0.875, 0.875));
	}

	public SulphurCrystalBlock() {
		super(Material.ROCK);
		this.setTickRandomly(true);
	}

	@Override
	public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
		return BOUNDING_SHAPES.get(state.getValue(FACING));
	}

	@Override
	protected boolean canPlaceBlock(World worldIn, BlockPos pos, EnumFacing direction)
	{
		BlockPos blockPos = pos.offset(direction.getOpposite());
		return worldIn.getBlockState(blockPos).getBlock() == ModBlocks.BRIMSTONE;
	}


	/** Saves the side the crystal is attached to. Only 4 bits are available, so half grown crystals (age 1) are saved as age 0. */
	@Override
	public int getMetaFromState(IBlockState state) {
		return state.getValue(FACING).getOpposite().getIndex() | (state.getValue(AGE) == 2 ? 8 : 0);
	}

	@Override
	public IBlockState getStateFromMeta(int meta) {
		return this.getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta & 7).getOpposite()).withProperty(AGE, (meta & 8) != 0 ? 2 : 0);
	}

	@Override
	protected BlockStateContainer createBlockState() {
		return new BlockStateContainer(this, FACING, AGE);
	}

	public int quantityDropped(IBlockState state, int fortune, Random random)
	{
		return state.getValue(AGE) == 2 ? 1 + random.nextInt(3) : 1;
	}

	@Override
	public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player)
	{
		return true;
	}

	protected ItemStack getSilkTouchDrop(IBlockState state)
	{
		return new ItemStack(this, 1, 0);
	}

	public Item getItemDropped(IBlockState state, Random rand, int fortune)
	{
		return state.getValue(AGE) == 2 ? ModItems.CRYSTALLINE_SULPHUR : Item.getItemFromBlock(this);
	}

	@SideOnly(Side.CLIENT)
	public BlockRenderLayer getRenderLayer()
	{
		return BlockRenderLayer.CUTOUT_MIPPED;
	}

	@Override
	public boolean isOpaqueCube(IBlockState state) {
		return false;
	}

	@Override
	public boolean isFullCube(IBlockState state) {
		return false;
	}

	@Override
	public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
		return BlockFaceShape.UNDEFINED;
	}
}
