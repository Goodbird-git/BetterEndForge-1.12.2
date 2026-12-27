package mod.beethoven92.betterendforge.client;

import mod.beethoven92.betterendforge.common.block.material.WoodenMaterial;
import mod.beethoven92.betterendforge.common.init.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockLog;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ModelLoader;

public class ModStateMappers {
	/** Logs have a fourth axis state without its own model. */
	private static final StateMapperBase LOG = new StateMapperBase() {
		@Override
		protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
			if (state.getValue(BlockLog.LOG_AXIS) == BlockLog.EnumAxis.NONE) {
				state = state.withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.Y);
			}
			return new ModelResourceLocation(state.getBlock().getRegistryName(), getPropertyString(state.getProperties()));
		}
	};

	public static void register() {
		StateMap chest = new StateMap.Builder().ignore(BlockChest.FACING).build();
		for (WoodenMaterial material : ModBlocks.getWoodenMaterials()) {
			for (Block log : new Block[] { material.log, material.bark, material.log_stripped, material.bark_stripped }) {
				ModelLoader.setCustomStateMapper(log, LOG);
			}
			ModelLoader.setCustomStateMapper(material.chest, chest);

			StateMapperBase sign = singleModel(material.sign.getRegistryName());
			ModelLoader.setCustomStateMapper(material.sign_standing, sign);
			ModelLoader.setCustomStateMapper(material.sign_wall, sign);
		}
	}

	private static StateMapperBase singleModel(ResourceLocation name) {
		ModelResourceLocation location = new ModelResourceLocation(name, "normal");
		return new StateMapperBase() {
			@Override
			protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
				return location;
			}
		};
	}
}
