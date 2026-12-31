package net.melvunx.zombieexpansion.entity.ai;

import net.melvunx.zombieexpansion.entity.ShieldZombieEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.Hand;

/**
 * Lève le bouclier de la main secondaire tant que la cible est assez proche, comme un joueur qui maintient
 * le clic droit ({@code setCurrentHand}). Le jeu fait le reste : dès 5 ticks d'utilisation, {@code isBlocking}
 * est vrai et les coups de face sont bloqués.
 *
 * Le but n'a aucun {@code Control} : il ne prend ni le déplacement ni le regard, donc il s'exécute en même temps
 * que la poursuite et l'attaque. Au-delà de {@link #RAISE_RANGE}, le bouclier est baissé (il laisse passer les tirs de loin).
 */
public class RaiseShieldGoal extends Goal {
	private static final double RAISE_RANGE = 8.0;

	private final ShieldZombieEntity mob;

	public RaiseShieldGoal(ShieldZombieEntity mob) {
		this.mob = mob;
	}

	@Override
	public boolean canStart() {
		return mob.canRaiseShield() && hasTargetInRange();
	}

	@Override
	public boolean shouldContinue() {
		return canStart();
	}

	private boolean hasTargetInRange() {
		LivingEntity target = mob.getTarget();
		return target != null && target.isAlive() && mob.squaredDistanceTo(target) <= RAISE_RANGE * RAISE_RANGE;
	}

	@Override
	public void start() {
		mob.setCurrentHand(Hand.OFF_HAND);
	}

	@Override
	public void stop() {
		if (mob.isUsingItem()) {
			mob.clearActiveItem();
		}
	}
}
