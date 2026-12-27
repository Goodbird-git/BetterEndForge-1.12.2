package mod.beethoven92.betterendforge.common.block.template;

import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

/** Plant material that blocks movement, which is what keeps flowing water from washing the plant away. */
public class UnderwaterPlantMaterial extends Material
{
	public static final Material INSTANCE = new UnderwaterPlantMaterial();

	private UnderwaterPlantMaterial()
	{
		super(MapColor.FOLIAGE);
		this.setNoPushMobility();
	}

	@Override
	public boolean isSolid()
	{
		return false;
	}

	@Override
	public boolean blocksLight()
	{
		return false;
	}

	@Override
	public boolean blocksMovement()
	{
		return true;
	}
}
