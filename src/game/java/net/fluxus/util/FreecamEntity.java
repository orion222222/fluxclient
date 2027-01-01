package net.fluxus.util;

import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.world.World;

/** Camera stand-in used by Freecam, it is never added to the world. */
public final class FreecamEntity extends EntityOtherPlayerMP {

	public FreecamEntity(World world, EntityPlayerSP owner) {
		super(world, owner.getGameProfile());
		this.copyLocationAndAnglesFrom(owner);
		this.rotationYawHead = owner.rotationYawHead;
		sync();
	}

	public void sync() {
		this.prevPosX = this.lastTickPosX = this.posX;
		this.prevPosY = this.lastTickPosY = this.posY;
		this.prevPosZ = this.lastTickPosZ = this.posZ;
	}

}
