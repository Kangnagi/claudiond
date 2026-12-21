package io.github.kch36.claudiond.oracle;

import io.github.kch36.claudiond.Claudiond;
import io.github.kch36.claudiond.OpenOraclePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.StatType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 신탁을 내리고, 완료를 판정하고, 다음 신탁으로 넘기는 규칙을 모아둔 곳이에요. */
public final class OracleService {
	private OracleService() {
	}

	/**
	 * 월드에 접속했을 때.
	 * - 처음 접속: 최초의 계시를 퀘스트지로 띄움
	 * - 이후 접속: 화면은 안 띄우고 지금 신탁만 조용히 알려줌 (J 키로 볼 수 있게)
	 */
	public static void onJoin(ServerPlayer player) {
		OracleProgress progress = OracleAttachments.get(player);
		OracleBook.get(progress.currentId()).ifPresent(def -> {
			if (!progress.introduced()) {
				send(player, def, true);
				OracleAttachments.set(player, progress.withIntroduced(true));
				Claudiond.LOGGER.info("{} joined first time -> oracle {} shown", name(player), def.id());
			} else {
				send(player, def, false);
			}
		});
	}

	/**
	 * 아침까지 자고 일어났을 때.
	 * - 지금 신탁을 완료했으면 다음 신탁을 새 퀘스트지로 띄움 (잠 한 번에 하나만)
	 * - 아직 진행 중이면 아무것도 안 띄움
	 */
	public static void onWakeUp(ServerPlayer player) {
		OracleProgress progress = OracleAttachments.get(player);
		if (!progress.introduced()) { // 혹시 접속 때 못 받았으면 지금 최초의 계시
			onJoin(player);
			return;
		}

		OracleBook.get(progress.currentId()).ifPresentOrElse(current -> {
			if (!isComplete(player, current)) {
				Claudiond.LOGGER.info("{} woke up, oracle {} still in progress", name(player), current.id());
				return;
			}
			// 완료! 다음 신탁으로 (다음 번호가 아직 main.json에 없어도 번호는 기억해둠)
			String nextId = current.next() == null ? "" : current.next();
			OracleAttachments.set(player, progress.withCurrent(nextId));
			Claudiond.LOGGER.info("{} completed oracle {} -> next {}", name(player), current.id(), nextId);

			OracleBook.get(nextId).ifPresentOrElse(
					next -> send(player, next, true),
					() -> Claudiond.LOGGER.info("oracle {} is not written yet", nextId));
		}, () -> Claudiond.LOGGER.info("{} has no active oracle (id={})", name(player), progress.currentId()));
	}

	/** 신탁의 완료 조건을 채웠는지 확인해요. */
	public static boolean isComplete(ServerPlayer player, OracleDef def) {
		OracleDef.Condition condition = def.condition();
		if (condition == null || condition.type() == null) {
			return false;
		}
		switch (condition.type()) {
			case "advancement" -> {
				AdvancementHolder advancement = player.level().getServer().getAdvancements()
						.get(Identifier.parse(condition.id()));
				if (advancement == null) {
					Claudiond.LOGGER.warn("advancement not found: {}", condition.id());
					return false;
				}
				return player.getAdvancements().getOrStartProgress(advancement).isDone();
			}
			case "item_count" -> {
				// 잠들 때 인벤토리에 그 아이템이 count개 이상 있는지
				Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(condition.item()));
				return countItem(player, item) >= Math.max(1, condition.count());
			}
			case "stat" -> {
				// 바닐라 통계 (예: stat "minecraft:killed", target "minecraft:wither")
				StatType<?> type = BuiltInRegistries.STAT_TYPE.getValue(Identifier.parse(condition.stat()));
				if (type == null) {
					Claudiond.LOGGER.warn("stat type not found: {}", condition.stat());
					return false;
				}
				return statValue(player, type, Identifier.parse(condition.target())) >= Math.max(1, condition.count());
			}
			default -> {
				Claudiond.LOGGER.warn("unknown condition type: {}", condition.type());
				return false;
			}
		}
	}

	/** 인벤토리 전체(핫바·갑옷·보조손 포함)에서 그 아이템 개수를 셈 */
	private static int countItem(ServerPlayer player, Item item) {
		Inventory inventory = player.getInventory();
		int total = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.getItem() == item) {
				total += stack.getCount();
			}
		}
		return total;
	}

	/** 통계 값 읽기. StatType마다 대상의 종류(엔티티, 아이템 등)가 달라서 제네릭으로 처리해요. */
	private static <T> int statValue(ServerPlayer player, StatType<T> type, Identifier targetId) {
		T target = type.getRegistry().getValue(targetId);
		if (target == null) {
			Claudiond.LOGGER.warn("stat target not found: {}", targetId);
			return 0;
		}
		return player.getStats().getValue(type, target);
	}

	/** 신탁을 클라이언트로 보내요. popup이 true면 퀘스트지를 띄워요. */
	private static void send(ServerPlayer player, OracleDef def, boolean popup) {
		ServerPlayNetworking.send(player, new OpenOraclePayload(def.title(), def.oracle(), def.goal() == null ? "" : def.goal(), popup));
	}

	private static String name(ServerPlayer player) {
		return player.getName().getString();
	}
}
