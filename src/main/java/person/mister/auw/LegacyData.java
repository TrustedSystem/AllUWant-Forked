package person.mister.auw;

import com.mojang.datafixers.DSL;
import com.mojang.serialization.Dynamic;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.BlockStateData;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Reads the numeric ids and the saved data of 1.7.10 with the converters the game uses for old worlds. */
public final class LegacyData {
	/** The oldest version the converters know, it stands for everything before 1.9. */
	public static final int VERSION = 99;
	/** The version whose block names {@link BlockStateData} has. */
	private static final int FLATTENING = 1451;
	private static final Map<Long, CompoundTag> ITEMS = new HashMap<>();

	private LegacyData() {
	}

	public static RegistryOps<Tag> ops() {
		return Minecraft.getInstance().level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
	}

	public static int currentVersion() {
		return SharedConstants.getCurrentVersion().dataVersion().version();
	}

	public static CompoundTag upgradeItem(CompoundTag item, int version) {
		return upgrade(References.ITEM_STACK, item, version);
	}

	public static CompoundTag upgradeEntity(CompoundTag entity, int version) {
		CompoundTag single = entity.copy();
		single.remove("Riding");
		CompoundTag upgraded = upgrade(References.ENTITY, single, version);
		entity.getCompound("Riding").ifPresent(riding -> upgraded.put("Riding", upgradeEntity(riding, version)));
		return upgraded;
	}

	private static CompoundTag upgrade(DSL.TypeReference type, CompoundTag tag, int version) {
		return (CompoundTag)DataFixers.getDataFixer().update(type, new Dynamic<Tag>(NbtOps.INSTANCE, tag), version, currentVersion()).getValue();
	}

	/** The item that had this id and damage value, empty if there was none. */
	public static ItemStack item(int id, int damage) {
		if (id <= 0 || id > Short.MAX_VALUE) {
			return ItemStack.EMPTY;
		}

		CompoundTag upgraded = ITEMS.computeIfAbsent((long)id << 32 | damage & 0xFFFFFFFFL, key -> {
			CompoundTag item = new CompoundTag();
			item.putShort("id", (short)id);
			item.putByte("Count", (byte)1);
			item.putShort("Damage", (short)damage);
			return upgradeItem(item, VERSION);
		});
		return ItemStack.OPTIONAL_CODEC.parse(ops(), upgraded).result().orElse(ItemStack.EMPTY);
	}

	/** The item with this name, or with this 1.7.10 id if it is a number. Empty if there is none. */
	public static ItemStack item(String id, int damage) {
		String name = id.trim().toLowerCase(Locale.ROOT);
		if (isNumber(name)) {
			return item(Integer.parseInt(name), damage);
		}

		Identifier key = Identifier.tryParse(name);
		return key == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(key).map(ItemStack::new).orElse(ItemStack.EMPTY);
	}

	/**
	 * The block with this name, or with this 1.7.10 id if it is a number. Null if there is none.
	 * The metadata of a named block counts through its states, 0 is the default one.
	 */
	public static BlockState block(String id, int metadata) {
		String name = id.trim().toLowerCase(Locale.ROOT);
		if (isNumber(name)) {
			int number = Integer.parseInt(name);
			if (number > 255 || metadata < 0 || metadata > 15) {
				return null;
			}

			CompoundTag tag = (CompoundTag)BlockStateData.getTag(number << 4 | metadata).convert(NbtOps.INSTANCE).getValue();
			return BlockState.CODEC.parse(NbtOps.INSTANCE, upgrade(References.BLOCK_STATE, tag, FLATTENING)).result().orElse(null);
		}

		Identifier key = Identifier.tryParse(name);
		Block block = key == null ? null : BuiltInRegistries.BLOCK.getOptional(key).orElse(null);
		if (block == null) {
			return null;
		}

		List<BlockState> states = block.getStateDefinition().getPossibleStates();
		return metadata >= 0 && metadata < states.size() ? states.get((states.indexOf(block.defaultBlockState()) + metadata) % states.size()) : null;
	}

	/** The number {@link #block} has for this state of a named block. */
	public static int metadata(BlockState state) {
		List<BlockState> states = state.getBlock().getStateDefinition().getPossibleStates();
		return Math.floorMod(states.indexOf(state) - states.indexOf(state.getBlock().defaultBlockState()), states.size());
	}

	/** Short name of an item, a block or an entity type. */
	public static <T> String name(Registry<T> registry, T value) {
		return name(registry.getKey(value).toString());
	}

	public static String name(String id) {
		return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
	}

	private static boolean isNumber(String text) {
		return text.matches("\\d{1,9}");
	}
}
