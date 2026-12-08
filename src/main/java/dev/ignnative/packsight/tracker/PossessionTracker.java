package dev.ignnative.packsight.tracker;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

import dev.ignnative.packsight.config.PacksightConfig;
import dev.ignnative.packsight.util.ChatUtil;
import dev.ignnative.packsight.util.TextUtil;

/**
 * Tracks Packmaster Soul and the Alpha Chief it possesses.
 *
 * Phase 1: the boss entity floats into a chief — highlight the closest chief under the possession distance.
 * Phase 2 (Dematerialization): boss goes invisible — keep highlighting the chief nearest the invisible boss.
 */
public final class PossessionTracker {
	private static final String[] BOSS_NAMES = {
			"packmaster soul",
			"sven packmaster"
	};

	private static final String[] CHIEF_NAMES = {
			"warrior wolf",
			"ranger wolf",
			"howling wolf",
			"explosive wolf",
			"alpha chief",
			"alpha pup"
	};

	private static Integer highlightedEntityId;
	private static String lastAnnouncedKey;

	private PossessionTracker() {
	}

	public static void reset() {
		highlightedEntityId = null;
		lastAnnouncedKey = null;
	}

	public static boolean shouldGlow(Entity entity) {
		PacksightConfig config = PacksightConfig.get();
		if (!config.enabled || highlightedEntityId == null || entity == null) {
			return false;
		}
		return entity.getId() == highlightedEntityId;
	}

	public static Integer highlightedId() {
		return highlightedEntityId;
	}

	public static void tick(Minecraft client) {
		PacksightConfig config = PacksightConfig.get();
		if (!config.enabled) {
			highlightedEntityId = null;
			return;
		}

		ClientLevel level = client.level;
		LocalPlayer player = client.player;
		if (level == null || player == null) {
			highlightedEntityId = null;
			return;
		}

		FightSnapshot snapshot = scan(level, player, config);
		Integer next = resolvePossessed(snapshot, config);

		highlightedEntityId = next;

		if (next != null && config.announceTarget && snapshot.possessedLabel != null) {
			String key = snapshot.possessedLabel + "#" + next;
			if (!key.equals(lastAnnouncedKey)) {
				lastAnnouncedKey = key;
				ChatUtil.msg("Possessed: " + snapshot.possessedLabel);
			}
		} else if (next == null) {
			lastAnnouncedKey = null;
		}
	}

	private static FightSnapshot scan(ClientLevel level, LocalPlayer player, PacksightConfig config) {
		FightSnapshot snapshot = new FightSnapshot();
		String playerName = player.getPlainTextName().toLowerCase(Locale.ROOT);

		List<NamedStand> stands = new ArrayList<>();
		List<Wolf> wolves = new ArrayList<>();

		for (Entity entity : level.entitiesForRendering()) {
			if (entity instanceof Wolf wolf) {
				wolves.add(wolf);
				continue;
			}
			if (!(entity instanceof ArmorStand stand) || !stand.hasCustomName()) {
				continue;
			}
			String plain = TextUtil.plain(stand.getCustomName());
			if (plain.isEmpty()) {
				continue;
			}
			stands.add(new NamedStand(stand, plain, TextUtil.lower(plain)));
		}

		boolean anyFightTag = false;
		boolean sawOwnSpawn = false;
		boolean sawOtherSpawn = false;
		for (NamedStand stand : stands) {
			if (isBossName(stand.lower) || isChiefName(stand.lower)) {
				anyFightTag = true;
			}
			if (stand.lower.startsWith("spawned by:")) {
				if (stand.lower.contains(playerName)) {
					sawOwnSpawn = true;
				} else {
					sawOtherSpawn = true;
				}
			}
		}

		if (!anyFightTag) {
			return snapshot;
		}

		if (config.onlyOwnSlayer) {
			// Prefer own "Spawned by" tag. If none is visible yet, still track so first possession works.
			// If only someone else's tag is present, stay out.
			if (!sawOwnSpawn && sawOtherSpawn) {
				return snapshot;
			}
		}

		for (NamedStand stand : stands) {
			if (isBossName(stand.lower)) {
				snapshot.bossStandPos = stand.stand.position();
				Wolf linked = nearestWolf(wolves, stand.stand.position(), 3.0);
				if (linked != null) {
					snapshot.boss = linked;
				}
			} else if (isChiefName(stand.lower)) {
				Wolf linked = nearestWolf(wolves, stand.stand.position(), 3.0);
				if (linked != null) {
					snapshot.chiefs.add(new Chief(linked, labelFor(stand.lower)));
				}
			}
		}

		// Deduplicate chiefs that share the same wolf entity.
		List<Chief> unique = new ArrayList<>();
		for (Chief chief : snapshot.chiefs) {
			boolean seen = false;
			for (Chief existing : unique) {
				if (existing.wolf.getId() == chief.wolf.getId()) {
					seen = true;
					break;
				}
			}
			if (!seen) {
				unique.add(chief);
			}
		}
		snapshot.chiefs = unique;

		return snapshot;
	}

	private static Integer resolvePossessed(FightSnapshot snapshot, PacksightConfig config) {
		if (snapshot.chiefs.isEmpty()) {
			return null;
		}

		Vec3 bossPos = null;
		boolean bossInvisible = false;
		Wolf bossWolf = snapshot.boss;

		if (bossWolf != null) {
			bossPos = bossWolf.position();
			bossInvisible = bossWolf.isInvisible();
		} else if (snapshot.bossStandPos != null) {
			bossPos = snapshot.bossStandPos;
		}

		Chief best = null;
		double bestDist = Double.MAX_VALUE;

		if (bossPos != null) {
			for (Chief chief : snapshot.chiefs) {
				if (bossWolf != null && chief.wolf.getId() == bossWolf.getId()) {
					continue;
				}
				double dist = chief.wolf.position().distanceTo(bossPos);
				if (dist < bestDist) {
					bestDist = dist;
					best = chief;
				}
			}
		}

		boolean possessing = false;
		if (best != null) {
			possessing = bossInvisible || bestDist <= config.possessDistance;

			// Floating-into cue: boss moving toward nearest chief.
			if (!possessing && bossWolf != null && bestDist <= config.possessDistance * 2.5) {
				Vec3 motion = bossWolf.position().subtract(bossWolf.oldPosition());
				if (motion.lengthSqr() > 0.0004) {
					Vec3 toChief = best.wolf.position().subtract(bossWolf.position());
					if (toChief.lengthSqr() > 1.0E-4) {
						double alignment = motion.normalize().dot(toChief.normalize());
						if (alignment > 0.55) {
							possessing = true;
						}
					}
				}
			}
		}

		if (possessing && best != null) {
			snapshot.possessedLabel = best.label;
			return best.wolf.getId();
		}

		// Sticky highlight through Dematerialization / brief boss despawns.
		if (highlightedEntityId != null) {
			boolean stillAlive = false;
			for (Chief chief : snapshot.chiefs) {
				if (chief.wolf.getId() == highlightedEntityId) {
					stillAlive = true;
					snapshot.possessedLabel = chief.label;
					break;
				}
			}
			if (stillAlive) {
				// Drop sticky only when boss is clearly out and separated (vulnerable window).
				boolean bossOut = bossWolf != null && !bossWolf.isInvisible() && bestDist > config.possessDistance * 2.0;
				if (!bossOut) {
					return highlightedEntityId;
				}
			}
		}

		return null;
	}

	private static Wolf nearestWolf(List<Wolf> wolves, Vec3 pos, double maxDist) {
		Wolf best = null;
		double bestDist = maxDist * maxDist;
		for (Wolf wolf : wolves) {
			double d = wolf.distanceToSqr(pos);
			if (d <= bestDist) {
				bestDist = d;
				best = wolf;
			}
		}
		return best;
	}

	private static boolean isBossName(String lower) {
		for (String name : BOSS_NAMES) {
			if (lower.contains(name)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isChiefName(String lower) {
		for (String name : CHIEF_NAMES) {
			if (lower.contains(name)) {
				return true;
			}
		}
		return false;
	}

	private static String labelFor(String lower) {
		if (lower.contains("warrior")) {
			return "Warrior Wolf";
		}
		if (lower.contains("ranger")) {
			return "Ranger Wolf";
		}
		if (lower.contains("howling")) {
			return "Howling Wolf";
		}
		if (lower.contains("explosive")) {
			return "Explosive Wolf";
		}
		return "Alpha Chief";
	}

	private static final class NamedStand {
		final ArmorStand stand;
		final String plain;
		final String lower;

		NamedStand(ArmorStand stand, String plain, String lower) {
			this.stand = stand;
			this.plain = plain;
			this.lower = lower;
		}
	}

	private static final class Chief {
		final Wolf wolf;
		final String label;

		Chief(Wolf wolf, String label) {
			this.wolf = wolf;
			this.label = label;
		}
	}

	private static final class FightSnapshot {
		Wolf boss;
		Vec3 bossStandPos;
		List<Chief> chiefs = new ArrayList<>();
		String possessedLabel;
	}
}
