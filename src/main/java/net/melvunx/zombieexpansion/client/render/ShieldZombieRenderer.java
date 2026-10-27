package net.melvunx.zombieexpansion.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.melvunx.zombieexpansion.entity.ShieldZombieEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.ZombieBaseEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.ZombieEntityModel;

/**
 * Renderer provisoire du zombie au bouclier : modèle et texture vanilla du zombie. Hérite de
 * ZombieBaseEntityRenderer pour garder l'armure et les objets tenus, donc le bouclier de la main secondaire
 * est déjà visible. Sera remplacé par un modèle Blockbench (bras de garde, animations).
 */
@Environment(EnvType.CLIENT)
public class ShieldZombieRenderer extends ZombieBaseEntityRenderer<ShieldZombieEntity, ZombieEntityModel<ShieldZombieEntity>> {
	public ShieldZombieRenderer(EntityRendererFactory.Context context) {
		super(context,
			new ZombieEntityModel<>(context.getPart(EntityModelLayers.ZOMBIE)),
			new ZombieEntityModel<>(context.getPart(EntityModelLayers.ZOMBIE_INNER_ARMOR)),
			new ZombieEntityModel<>(context.getPart(EntityModelLayers.ZOMBIE_OUTER_ARMOR)));
	}
}
