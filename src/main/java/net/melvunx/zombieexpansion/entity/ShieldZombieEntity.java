package net.melvunx.zombieexpansion.entity;

import net.melvunx.zombieexpansion.entity.ai.RaiseShieldGoal;
import net.melvunx.zombieexpansion.faction.Faction;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

/**
 * Zombie au bouclier : il porte un bouclier vanilla en main secondaire et le lève face à sa cible, ce qui
 * bloque les coups de face (et les flèches). Pour le battre : le contourner, profiter de la fenêtre qui
 * suit chacun de ses coups, ou le frapper avec une hache, qui désactive son bouclier.
 *
 * Aucune mécanique de blocage n'est codée ici : c'est celle du jeu. {@link LivingEntity#damage} appelle
 * {@code blockedByShield}, qui vérifie {@link #isBlocking()} (un objet de type BLOCK en cours d'utilisation depuis
 * au moins 5 ticks) et l'angle d'impact. Il suffit donc de « porter » le bouclier comme le fait un joueur qui
 * maintient le clic droit, avec {@link #setCurrentHand} : c'est le rôle de {@link RaiseShieldGoal}.
 * Seule la désactivation par la hache est à écrire : le jeu ne la prévoit que pour les joueurs ({@link #takeShieldHit}).
 *
 * Stats : 16 PV (20 pour le zombie vanilla) et vitesse -10 % (0,23 → 0,207) : le bouclier est sa force, le
 * reste est affaibli pour que le contourner soit une vraie réponse. Dégâts du zombie vanilla (attribut
 * d'attaque, rééchelonné par le jeu comme pour lui). Dans le budget de la faction, aucune exception.
 *
 * Il brûle au soleil et ne peut pas être bébé (un bébé avec un bouclier serait presque impossible à toucher).
 * Équipement : celui de {@link ZombieEntity} (armure, arme) plus le bouclier ; il ramasse des objets comme
 * un zombie vanilla. Le bouclier tombe à la mort avec la chance par défaut de tout mob (8,5 %, Butin, kill joueur).
 */
public class ShieldZombieEntity extends ZombieEntity {
	private static final double MAX_HEALTH = 16.0;
	private static final double MOVEMENT_SPEED = 0.23 * 0.9;
	/** Après chacun de ses coups, le bouclier reste baissé 1 s : c'est la fenêtre pour le frapper de face. */
	private static final int ATTACK_OPENING_TICKS = 20;
	/** Un coup de hache désactive le bouclier 5 s (comme sur un joueur : 100 ticks). */
	private static final int DISABLED_TICKS = 100;

	/** Ticks restants pendant lesquels il ne peut pas lever son bouclier (serveur seulement, non sauvegardé). */
	private int guardDownTicks;

	public ShieldZombieEntity(EntityType<? extends ZombieEntity> entityType, World world) {
		super(entityType, world);
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return ZombieEntity.createZombieAttributes()
			.add(EntityAttributes.GENERIC_MAX_HEALTH, MAX_HEALTH)
			.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, MOVEMENT_SPEED);
	}

	/** Règle vanilla (sombre, au sol) + territoire des Déterrés (surface et grottes jusqu'à Y -8). */
	public static boolean canSpawn(EntityType<ShieldZombieEntity> type, ServerWorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
		boolean natural = reason == SpawnReason.NATURAL || reason == SpawnReason.CHUNK_GENERATION;
		return HostileEntity.canSpawnInDark(type, world, reason, pos, random)
			&& (!natural || Faction.allowsUnearthedSpawn(world, pos));
	}

	/** Équipement du zombie vanilla (armure, arme), puis toujours un bouclier en main secondaire. */
	@Override
	protected void initEquipment(Random random, LocalDifficulty localDifficulty) {
		super.initEquipment(random, localDifficulty);
		equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
	}

	@Override
	protected void initGoals() {
		super.initGoals();
		// Pas de contrôle (ni déplacement ni regard) : il tourne en parallèle de la poursuite et de l'attaque.
		goalSelector.add(1, new RaiseShieldGoal(this));
	}

	@Override
	public void setBaby(boolean baby) {
		super.setBaby(false);
	}

	/** Vrai s'il tient un bouclier et n'est ni en train de frapper, ni désarmé par une hache. */
	public boolean canRaiseShield() {
		return guardDownTicks == 0 && getOffHandStack().isOf(Items.SHIELD);
	}

	/** Baisse le bouclier pour {@code ticks} ticks (au moins). */
	private void lowerShield(int ticks) {
		guardDownTicks = Math.max(guardDownTicks, ticks);
		if (isUsingItem()) {
			clearActiveItem();
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!getWorld().isClient && guardDownTicks > 0) {
			guardDownTicks--;
		}
	}

	/** Il baisse la garde pour frapper : la fenêtre du joueur. */
	@Override
	public boolean tryAttack(Entity target) {
		boolean hit = super.tryAttack(target);
		lowerShield(ATTACK_OPENING_TICKS);
		return hit;
	}

	/**
	 * Appelée par le jeu quand le bouclier a absorbé le coup d'un autre être vivant. Seul {@code PlayerEntity}
	 * y gère la hache (désactivation du bouclier) ; on la reproduit ici, avec le même son et la même durée.
	 */
	@Override
	protected void takeShieldHit(LivingEntity attacker) {
		super.takeShieldHit(attacker);
		if (attacker.disablesShield()) {
			lowerShield(DISABLED_TICKS);
			getWorld().sendEntityStatus(this, EntityStatuses.BREAK_SHIELD);
		}
	}
}
