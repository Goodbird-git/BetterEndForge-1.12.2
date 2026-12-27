package mod.beethoven92.betterendforge.common.potion;

import net.minecraft.potion.Potion;

public class EndVeilEffect extends Potion {
	public EndVeilEffect() {
		super(false, 0x0D554A);
		this.setPotionName("effect.betterendforge.end_veil.name");
		this.setBeneficial();
	}
}
