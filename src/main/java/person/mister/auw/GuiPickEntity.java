package person.mister.auw;

import static person.mister.auw.Draw.*;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.feline.Ocelot;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.entity.vehicle.minecart.MinecartFurnace;
import net.minecraft.world.entity.vehicle.minecart.MinecartHopper;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import person.mister.auw.tileEntity.GuiEditSpawner;
import person.mister.auw.tileEntity.GuiEditTileEntity;

/** Edits an entity, or creates one, together with everything it rides on. */
public class GuiPickEntity extends GuiWithTextBoxes {
	/** An entity of 1.7.10 with its id. Some of them are several types now, the first one is the standard. */
	private record Kind(int id, String name, EntityType<?>... types) {
	}

	private static final List<Kind> KINDS = List.of(
		new Kind(1, "Item", EntityTypes.ITEM),
		new Kind(2, "XP Orb", EntityTypes.EXPERIENCE_ORB),
		new Kind(8, "Leash", EntityTypes.LEASH_KNOT),
		new Kind(9, "Painting", EntityTypes.PAINTING),
		new Kind(10, "Arrow", EntityTypes.ARROW, EntityTypes.SPECTRAL_ARROW),
		new Kind(11, "Snowball", EntityTypes.SNOWBALL),
		new Kind(12, "Large Fireball", EntityTypes.FIREBALL),
		new Kind(13, "Small Fireball", EntityTypes.SMALL_FIREBALL),
		new Kind(14, "Ender Pearl", EntityTypes.ENDER_PEARL),
		new Kind(15, "Ender Eye", EntityTypes.EYE_OF_ENDER),
		new Kind(16, "Potion", EntityTypes.SPLASH_POTION, EntityTypes.LINGERING_POTION),
		new Kind(17, "XP Bottle", EntityTypes.EXPERIENCE_BOTTLE),
		new Kind(18, "Item Frame", EntityTypes.ITEM_FRAME, EntityTypes.GLOW_ITEM_FRAME),
		new Kind(19, "Wither Skull", EntityTypes.WITHER_SKULL),
		new Kind(20, "TNT", EntityTypes.TNT),
		new Kind(21, "Falling Sand", EntityTypes.FALLING_BLOCK),
		new Kind(22, "Firework Rocket", EntityTypes.FIREWORK_ROCKET),
		new Kind(41, "Boat", EntityTypes.OAK_BOAT),
		new Kind(42, "Minecart", EntityTypes.MINECART),
		new Kind(43, "Chest Minecart", EntityTypes.CHEST_MINECART),
		new Kind(44, "Furnace Minecart", EntityTypes.FURNACE_MINECART),
		new Kind(45, "TNT Minecart", EntityTypes.TNT_MINECART),
		new Kind(46, "Hopper Minecart", EntityTypes.HOPPER_MINECART),
		new Kind(47, "Spawner Minecart", EntityTypes.SPAWNER_MINECART),
		new Kind(50, "Creeper", EntityTypes.CREEPER),
		new Kind(51, "Skeleton", EntityTypes.SKELETON, EntityTypes.WITHER_SKELETON, EntityTypes.STRAY),
		new Kind(52, "Spider", EntityTypes.SPIDER),
		new Kind(53, "Giant", EntityTypes.GIANT),
		new Kind(54, "Zombie", EntityTypes.ZOMBIE, EntityTypes.ZOMBIE_VILLAGER),
		new Kind(55, "Slime", EntityTypes.SLIME),
		new Kind(56, "Ghast", EntityTypes.GHAST),
		new Kind(57, "Zombie Pigman", EntityTypes.ZOMBIFIED_PIGLIN),
		new Kind(58, "Enderman", EntityTypes.ENDERMAN),
		new Kind(59, "Cave Spider", EntityTypes.CAVE_SPIDER),
		new Kind(60, "Silverfish", EntityTypes.SILVERFISH),
		new Kind(61, "Blaze", EntityTypes.BLAZE),
		new Kind(62, "Magma Cube", EntityTypes.MAGMA_CUBE),
		new Kind(63, "Ender Dragon", EntityTypes.ENDER_DRAGON),
		new Kind(64, "Wither", EntityTypes.WITHER),
		new Kind(65, "Bat", EntityTypes.BAT),
		new Kind(66, "Witch", EntityTypes.WITCH),
		new Kind(90, "Pig", EntityTypes.PIG),
		new Kind(91, "Sheep", EntityTypes.SHEEP),
		new Kind(92, "Cow", EntityTypes.COW),
		new Kind(93, "Chicken", EntityTypes.CHICKEN),
		new Kind(94, "Squid", EntityTypes.SQUID),
		new Kind(95, "Wolf", EntityTypes.WOLF),
		new Kind(96, "Mooshroom", EntityTypes.MOOSHROOM),
		new Kind(97, "Snow Golem", EntityTypes.SNOW_GOLEM),
		new Kind(98, "Ocelot", EntityTypes.OCELOT, EntityTypes.CAT),
		new Kind(99, "Iron Golem", EntityTypes.IRON_GOLEM),
		new Kind(100, "Horse", EntityTypes.HORSE, EntityTypes.DONKEY, EntityTypes.MULE, EntityTypes.ZOMBIE_HORSE, EntityTypes.SKELETON_HORSE),
		new Kind(120, "Villager", EntityTypes.VILLAGER),
		new Kind(200, "Ender Crystal", EntityTypes.END_CRYSTAL)
	);
	private static final int TABS = 41;
	private static final int FAVORITES = 40;
	private static final String WRONG_NUMBER = "One of the numbers is formated wrong.";
	private static final String[] COLORS = {
		"White", "Orange", "Magenta", "Light Blue", "Yellow", "Lime", "Pink", "Gray",
		"Silver", "Cyan", "Purple", "Blue", "Brown", "Green", "Red", "Black"
	};
	private static final String[] PAINTINGS = {
		"Kebab", "Aztec", "Alban", "Aztec2", "Bomb", "Plant", "Wasteland", "Pool", "Courbet", "Sea", "Sunset", "Creebet", "Wanderer",
		"Graham", "Match", "Bust", "Stage", "Void", "SkullAndRoses", "Wither", "Fighters", "Pointer", "Pigscene", "BurningSkull",
		"Skeleton", "DonkeyKong"
	};
	private static final List<String> PAINTING_IDS = Arrays.stream(PAINTINGS)
		.map(name -> "minecraft:" + name.replaceAll("(?<=[a-z])(?=[A-Z])", "_").toLowerCase(Locale.ROOT)).toList();
	private static final List<String> CATS = List.of("", "minecraft:black", "minecraft:red", "minecraft:siamese");
	/** The professions each one of 1.7.10 became, the first is the one without a career. */
	private static final List<List<String>> PROFESSIONS = List.of(
		List.of("minecraft:farmer", "minecraft:fisherman", "minecraft:shepherd", "minecraft:fletcher"),
		List.of("minecraft:librarian", "minecraft:cartographer"),
		List.of("minecraft:cleric"),
		List.of("minecraft:armorer", "minecraft:weaponsmith", "minecraft:toolsmith"),
		List.of("minecraft:butcher", "minecraft:leatherworker"),
		List.of("minecraft:nitwit")
	);
	private static final String[] HORSE_COLORS = {"White", "Creamy", "Chestnut", "Brown", "Black", "Gray", "DarkBrown"};
	private static final String[] HORSE_MARKINGS = {"None", "White", "WhiteField", "WhiteDots", "BlackDots"};
	private static final EquipmentSlot[] EQUIPMENT = {
		EquipmentSlot.MAINHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.SADDLE, EquipmentSlot.BODY
	};
	private static final String[] EQUIPMENT_NAMES = {"Hand", "Feet", "Legs", "Chest", "Head"};
	private static final int HAND = 0;
	private static final int SADDLE = 5;
	private static final int HORSE_ARMOR = 6;
	private static final int POTION_ID = 373;
	/** Offset of the block in a minecart that does not say something else. */
	private static final int DEFAULT_OFFSET = 6;
	private static final Logger LOGGER = LoggerFactory.getLogger("alluwant");
	/** Potion colours from here on are RGB values, the ones below are damage values of 1.7.10. */
	private static final int RGB = 0x1000000;

	/** Each entity is stored alone, without the ones it rides on. */
	public static List<List<CompoundTag>> favoritePages = new ArrayList<>(List.of(new ArrayList<>()));

	private static Map<Integer, PotionContents> legacyPotions;
	private final Screen parent;
	private final Consumer<CompoundTag> save;
	/** The riders come before the entities they ride on. */
	private final List<CompoundTag> ridingList = new ArrayList<>();
	private int currentRiding;
	/** Data of the selected entity, null until a type is chosen. */
	private CompoundTag entity;
	private EntityType<?> type;
	private Kind kind;
	/** An untouched entity of the type, tells what the type is. */
	private Entity sample;
	private Entity model;
	private final Map<CompoundTag, Entity> favoriteModels = new IdentityHashMap<>();
	private int tabIndex;
	private int prevTab;
	private final List<List<Object>> tabs = new ArrayList<>();
	private final int[] buttonTabs = new int[8];
	private final List<NBTGuiElement> guis = new ArrayList<>();
	private int addX;
	private int addY;
	/** What is wrong with the values, null if they are fine. */
	private String formatError;
	private int rotation;
	private int pageNum;
	private GuiScrollBox favBox;
	private GuiScrollBox ridingBox;
	private GuiNamedTextField uuidMost;
	private GuiNamedTextField uuidLeast;
	private GuiNamedTextField livingHealth;
	private GuiNamedTextField potionDamage;
	private GuiButton sandTileEButton;
	private ItemStack itemItem = ItemStack.EMPTY;
	private final ItemStack[] equipment = new ItemStack[EQUIPMENT.length];
	private final ItemStack[] inventory = new ItemStack[27];

	/** The entity is null to create a new one. The edited data has the form of {@link EntityData}. */
	public GuiPickEntity(Screen parent, CompoundTag entity, Consumer<CompoundTag> save) {
		this.parent = parent;
		this.save = save;
		for (int i = 0; i < TABS; i++) {
			tabs.add(new ArrayList<>());
		}

		for (CompoundTag current = entity; current != null; current = current.getCompound(EntityData.RIDING).orElse(null)) {
			CompoundTag single = current.copy();
			single.remove(EntityData.RIDING);
			ridingList.add(single);
		}

		if (ridingList.isEmpty()) {
			ridingList.add(null);
		}

		select(0);
		tabIndex = entity == null ? 0 : 2;
	}

	private void select(int riding) {
		currentRiding = riding;
		setEntity(ridingList.get(riding));
	}

	private void setEntity(CompoundTag tags) {
		entity = tags;
		setType(tags == null ? null : typeOf(tags));
		model = tags == null ? null : createModel(tags);
		if (tags == null) {
			return;
		}

		itemItem = readStack(tags, "Item");
		for (int i = 0; i < equipment.length; i++) {
			equipment[i] = readEquipment(tags, i);
		}

		Arrays.fill(inventory, ItemStack.EMPTY);
		for (ItemStackWithSlot item : readList(tags, "Items", ItemStackWithSlot.CODEC)) {
			if (item.isValidInContainer(inventory.length)) {
				inventory[item.slot()] = item.stack();
			}
		}
	}

	private void setType(EntityType<?> type) {
		if (type == this.type) {
			return;
		}

		this.type = type;
		kind = kindOf(type);
		sample = null;
		if (type != null) {
			CompoundTag tags = new CompoundTag();
			tags.putString(Entity.TAG_ID, id(type));
			sample = EntityData.create(tags, mc.level);
		}
	}

	private static Kind kindOf(EntityType<?> type) {
		return KINDS.stream().filter(kind -> Arrays.asList(kind.types).contains(type)).findFirst().orElse(null);
	}

	/** The type of an entity in the form of {@link EntityData}, null if the game does not know it. */
	private static EntityType<?> typeOf(CompoundTag tags) {
		return tags.read(Entity.TAG_ID, EntityType.CODEC).orElse(null);
	}

	private static String id(EntityType<?> type) {
		return EntityType.getKey(type).toString();
	}

	private static String nameOf(EntityType<?> type) {
		Kind kind = kindOf(type);
		return kind != null ? kind.name : type == null ? "" : type.getDescription().getString();
	}

	private static String nameOf(CompoundTag entity) {
		return entity == null ? "" : nameOf(typeOf(entity));
	}

	private int kindId() {
		return kind == null ? 0 : kind.id;
	}

	private NBTGuiElement text(int tab, int x, int y, int fieldWidth, Object initial, String tag, Predicate<Entity> applies, String label) {
		NBTGuiElement element = new NBTGuiElement(field(tab, x, y, fieldWidth, label), initial, applies, tag);
		guis.add(element);
		return element;
	}

	private void text(GuiNamedTextField field, Object initial, Predicate<Entity> applies, Function<CompoundTag, String> reader, BiConsumer<CompoundTag, String> writer) {
		guis.add(new NBTGuiElement(field, initial, applies, reader, writer));
	}

	private GuiNamedTextField field(int tab, int x, int y, int fieldWidth, String label) {
		GuiNamedTextField field = new GuiNamedTextField(addX + x, addY + y, fieldWidth, 10, label);
		tabs.get(tab).add(field);
		return field;
	}

	private GuiButton button(int tab, int id, int x, int y, int buttonWidth, String label) {
		GuiButton button = new GuiButton(id, addX + x, addY + y, buttonWidth, 20, label);
		tabs.get(tab).add(button);
		return button;
	}

	/** As in 1.7.10 the button is 10 pixels above the given position. */
	private NBTGuiElement choice(
		int tab, int x, int y, int buttonWidth, int initial, Predicate<Entity> applies,
		Function<CompoundTag, Integer> reader, BiConsumer<CompoundTag, Integer> writer, String... names
	) {
		GuiButton button = button(tab, 500 + guis.size(), x, y - 10, buttonWidth, "");
		NBTGuiElement element = new NBTGuiElement(button, names, initial, applies, reader, writer);
		guis.add(element);
		return element;
	}

	private void toggle(int tab, int x, int y, int buttonWidth, boolean initial, String tag, Predicate<Entity> applies, String off, String on) {
		choice(
			tab, x, y, buttonWidth, initial ? 1 : 0, applies,
			tags -> tags.getBooleanOr(tag, initial) ? 1 : 0, (tags, index) -> tags.putBoolean(tag, index == 1), off, on
		);
	}

	private static Predicate<Entity> ofKind(int id) {
		return entity -> entity != null && kindOf(entity.getType()) != null && kindOf(entity.getType()).id == id;
	}

	/** Chooses between the types an entity of 1.7.10 has become. */
	private void typeChoice(int tab, int x, int y, int buttonWidth, int kindId, String... names) {
		List<EntityType<?>> types = Arrays.asList(KINDS.stream().filter(kind -> kind.id == kindId).findFirst().orElseThrow().types);
		choice(
			tab, x, y, buttonWidth, 0, ofKind(kindId),
			tags -> types.indexOf(typeOf(tags)),
			(tags, index) -> tags.putString(Entity.TAG_ID, id(types.get(index))), names
		);
	}

	/** One number of the list of numbers in the tag. */
	private void listText(GuiNamedTextField field, Object initial, Predicate<Entity> applies, String tag, int index, int size, boolean isFloat) {
		text(field, initial, applies, tags -> BaseMod.round(tags.getListOrEmpty(tag).getDoubleOr(index, 0.0), 2), (tags, text) -> {
			ListTag old = tags.getListOrEmpty(tag);
			ListTag list = new ListTag();
			for (int i = 0; i < size; i++) {
				double value = i == index ? Double.parseDouble(text) : old.getDoubleOr(i, 0.0);
				list.add(isFloat ? FloatTag.valueOf((float)value) : DoubleTag.valueOf(value));
			}

			tags.put(tag, list);
		});
	}

	/** The id and the metadata of a block that is stored as block state now. No block is stored if it fails the test. */
	private void blockTexts(
		GuiNamedTextField id, GuiNamedTextField metadata, String initialId, Predicate<Entity> applies, String tag, Predicate<BlockState> isStored
	) {
		BiConsumer<CompoundTag, String> writer = (tags, text) -> writeBlock(tags, tag, id, metadata, isStored);
		Function<CompoundTag, Optional<BlockState>> reader = tags -> tags.read(tag, BlockState.CODEC);
		text(id, initialId, applies, tags -> reader.apply(tags).map(state -> LegacyData.name(BuiltInRegistries.BLOCK, state.getBlock())).orElse(initialId), writer);
		text(metadata, "0", applies, tags -> reader.apply(tags).map(state -> "" + LegacyData.metadata(state)).orElse("0"), writer);
	}

	private static void writeBlock(CompoundTag tags, String tag, GuiNamedTextField id, GuiNamedTextField metadata, Predicate<BlockState> isStored) {
		BlockState state = LegacyData.block(id.getText(), Integer.parseInt(metadata.getText()));
		if (state == null) {
			throw new IllegalArgumentException("There is no such block.");
		}

		if (isStored.test(state)) {
			tags.store(tag, BlockState.CODEC, state);
		} else {
			tags.remove(tag);
		}
	}

	private void ownerText(int tab, int x, int y, int fieldWidth, Predicate<Entity> applies, String label) {
		text(field(tab, x, y, fieldWidth, label), "", applies, tags -> tags.read("Owner", UUIDUtil.CODEC).map(owner -> {
			PlayerInfo player = mc.player.connection.getPlayerInfo(owner);
			return player == null ? owner.toString() : player.getProfile().name();
		}).orElse(""), (tags, text) -> {
			tags.remove("Owner");
			if (!text.isEmpty()) {
				tags.store("Owner", UUIDUtil.CODEC, findPlayer(text));
			}

			if (sample instanceof Ocelot) {
				// Ocelots have no owner any more, but they can trust the players.
				tags.putBoolean("Trusting", !text.isEmpty());
			}
		});
	}

	/** Owners are stored by UUID now, the names are only known for players that are online. */
	private UUID findPlayer(String text) {
		PlayerInfo player = mc.player.connection.getPlayerInfoIgnoreCase(text);
		if (player != null) {
			return player.getProfile().id();
		}

		try {
			return UUID.fromString(text);
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("This player is not online, use the UUID.");
		}
	}

	private void customName(int tab, int x, int y, int fieldWidth, Predicate<Entity> applies, String label) {
		text(
			field(tab, x, y, fieldWidth, label), "", applies,
			tags -> tags.read("CustomName", ComponentSerialization.CODEC, LegacyData.ops()).map(Component::getString).orElse(""),
			(tags, text) -> {
				tags.remove("CustomName");
				if (!text.isEmpty()) {
					tags.store("CustomName", ComponentSerialization.CODEC, LegacyData.ops(), Component.literal(text));
				}
			}
		);
	}

	/** The number 1.7.10 had for the direction, 4 and 5 are new. */
	private static String directionNumber(Direction direction) {
		return direction == Direction.UP ? "4" : direction == Direction.DOWN ? "5" : "" + direction.get2DDataValue();
	}

	private static String newDirection(boolean horizontal) {
		Direction side = BaseMod.getEntityMouseOver() instanceof BlockHitResult hit ? hit.getDirection() : Direction.SOUTH;
		return directionNumber(horizontal && side.getAxis().isVertical() ? Direction.SOUTH : side);
	}

	/** Position and direction of paintings and item frames. */
	private void hangingTexts(int tab, boolean painting) {
		Predicate<Entity> applies = painting ? Painting.class::isInstance : ItemFrame.class::isInstance;
		BlockPos initial = newPosition();
		String[] labels = {"X Position", "Y Position", "Z Position"};
		int[] initials = {initial.getX(), initial.getY(), initial.getZ()};
		for (int i = 0; i < 3; i++) {
			int index = i;
			text(field(tab, 70 + 60 * i, 40, 50, labels[i]), initials[i], applies, tags -> "" + tags.getIntArray("block_pos").orElse(initials)[index], (tags, text) -> {
				int[] pos = tags.getIntArray("block_pos").orElse(initials).clone();
				pos[index] = Integer.parseInt(text);
				tags.putIntArray("block_pos", pos);
				// The game ignores a block that is far away from the position.
				tags.store(Entity.TAG_POS, Vec3.CODEC, Vec3.atCenterOf(new BlockPos(pos[0], pos[1], pos[2])));
			});
		}

		text(field(tab, 130, 65, 50, "Direction"), newDirection(painting), applies, tags -> {
			if (painting) {
				return "" + tags.getByteOr("facing", (byte)0);
			}

			return directionNumber(Direction.from3DDataValue(tags.getByteOr("Facing", (byte)Direction.SOUTH.get3DDataValue())));
		}, (tags, text) -> {
			byte direction = Byte.parseByte(text);
			if (painting) {
				tags.putByte("facing", direction);
			} else {
				Direction facing = direction == 4 ? Direction.UP : direction == 5 ? Direction.DOWN : Direction.from2DDataValue(direction);
				tags.putByte("Facing", (byte)facing.get3DDataValue());
			}
		});
	}

	@Override
	public void initGui() {
		super.initGui();
		tabs.forEach(List::clear);
		guis.clear();
		addX = width / 2 - 160;
		addY = height / 2 - 120;
		buttonList.add(new GuiButton(0, width / 2 - 50, addY + 2, 100, 20, nameOf(type)));
		buttonList.add(new GuiButton(1, width / 2 - 52, height - addY - 22, 50, 20, "Save"));
		buttonList.add(new GuiButton(2, width / 2 + 2, height - addY - 22, 50, 20, "Cancel"));
		buttonList.add(new GuiButton(3, addX + 5, addY + 5, 50, 20, "Basics"));
		buttonList.add(new GuiButton(4, addX + 5, addY + 30, 50, 20, "Riding"));
		buttonList.add(new GuiButton(5, addX + 5, addY + 55, 50, 20, ""));
		buttonList.add(new GuiButton(6, addX + 5, addY + 80, 50, 20, ""));
		buttonList.add(new GuiButton(7, addX + 5, addY + 105, 50, 20, ""));
		buttonList.add(new GuiButton(-1, width - addX - 103, addY + 2, 100, 20, "Favorites"));
		addTypes();
		addFavorites();
		addBasics();
		addRiding();
		addObjects();
		addProjectiles();
		addLiving();
		addAnimals();
		addMonsters();
		addMinecarts();
		addHanging();
		colorButton(addX + 210, addY + 110);

		for (List<Object> tab : tabs) {
			for (Object gui : tab) {
				if (gui instanceof GuiButton button) {
					buttonList.add(button);
				} else if (gui instanceof GuiNamedTextField field) {
					textFields.add(field);
				}
			}
		}

		resetTextFields();
		showEntity();
		updateTabs();
	}

	private void addTypes() {
		for (int i = 0; i < KINDS.size(); i++) {
			Kind shown = KINDS.get(i);
			int line = i / 3;
			button(line > 8 ? 1 : 0, 101 + i, i % 3 * 105 + 3, line % 9 * 21 + 25, 105, shown.name + " " + shown.id);
		}

		tabs.get(0).add(new GuiButton(99, width - addX - 45, height - addY - 25, 40, 20, ">"));
		tabs.get(1).add(new GuiButton(100, addX + 5, height - addY - 25, 40, 20, "<"));
	}

	private void addFavorites() {
		pageNum = Math.min(pageNum, favoritePages.size() - 1);
		favBox = new GuiScrollBox(addX, addY + 25, 205, 190, favoritePages.get(pageNum).size(), 60, 60) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				Entity favorite = favoriteModels.computeIfAbsent(favoritePages.get(pageNum).get(index), GuiPickEntity.this::createModel);
				drawModel(favorite, xPosition + xOffset + 30, yPosition + yOffset + 55, 0.5F);
			}

			@Override
			public void moveElement(int from, int to) {
				List<CompoundTag> page = favoritePages.get(pageNum);
				page.add(to, page.remove(from));
			}
		};
		favBox.selected = 0;
		button(FAVORITES, 42, 210, 40, 100, "Add Entity");
		button(FAVORITES, 43, 210, 65, 100, "Remove Entity");
		button(FAVORITES, 44, 210, 90, 100, "Use Entity");
		tabs.get(FAVORITES).add(new GuiButtonMoreItems(45, addX + 210, addY + 115, false));
		tabs.get(FAVORITES).add(new GuiButtonMoreItems(46, addX + 286, addY + 115, true));
	}

	private void addBasics() {
		text(2, 60, 110, 60, 0.0, "fall_distance", Entity.class::isInstance, "Fall Distance");
		text(2, 130, 110, 60, (short)0, "Fire", Entity.class::isInstance, "Fire Ticks");
		text(2, 60, 135, 60, (short)300, "Air", Entity.class::isInstance, "Air Ticks");
		text(2, 130, 135, 60, 0, "PortalCooldown", Entity.class::isInstance, "Portal Cooldown");
		int dimension = mc.level.dimension() == Level.NETHER ? -1 : mc.level.dimension() == Level.END ? 1 : 0;
		text(2, 210, 35, 80, dimension, "Dimension", Entity.class::isInstance, "Dimension*");
		toggle(2, 60, 160, 130, true, "OnGround", Entity.class::isInstance, "On Ground: false", "On Ground: true");
		toggle(2, 60, 185, 130, false, "Invulnerable", Entity.class::isInstance, "Invulnerable: false", "Invulnerable: true");
		Vec3 pos = Vec3.atBottomCenterOf(newPosition());
		listText(field(2, 60, 35, 40, ""), pos.x, Entity.class::isInstance, Entity.TAG_POS, 0, 3, false);
		listText(field(2, 105, 35, 40, "Position: x, y, z"), pos.y, Entity.class::isInstance, Entity.TAG_POS, 1, 3, false);
		listText(field(2, 150, 35, 40, ""), pos.z, Entity.class::isInstance, Entity.TAG_POS, 2, 3, false);
		listText(field(2, 60, 60, 40, ""), 0, Entity.class::isInstance, "Motion", 0, 3, false);
		listText(field(2, 105, 60, 40, "Velocity: x, y, z"), 0, Entity.class::isInstance, "Motion", 1, 3, false);
		listText(field(2, 150, 60, 40, ""), 0, Entity.class::isInstance, "Motion", 2, 3, false);
		GuiNamedTextField rotP = new GuiNamedTextField(addX + 60, addY + 85, 60, 10, "Rotation: Pitch, Yaw", 35, 0);
		tabs.get(2).add(rotP);
		listText(rotP, 0, Entity.class::isInstance, "Rotation", 0, 2, true);
		listText(field(2, 130, 85, 60, ""), 0, Entity.class::isInstance, "Rotation", 1, 2, true);
		uuidMost = field(2, 200, 60, 100, "UUID Most*");
		uuidLeast = field(2, 200, 85, 100, "UUID Least*");
		BiConsumer<CompoundTag, String> uuidWriter = (tags, text) -> {
			try {
				tags.store(Entity.TAG_UUID, UUIDUtil.CODEC, new UUID(Long.parseLong(uuidMost.getText()), Long.parseLong(uuidLeast.getText())));
			} catch (NumberFormatException e) {
				// The entity keeps the UUID it has.
			}
		};
		text(uuidMost, "", Entity.class::isInstance, tags -> "" + uuid(tags).getMostSignificantBits(), uuidWriter);
		text(uuidLeast, "", Entity.class::isInstance, tags -> "" + uuid(tags).getLeastSignificantBits(), uuidWriter);
	}

	private static UUID uuid(CompoundTag tags) {
		return tags.read(Entity.TAG_UUID, UUIDUtil.CODEC).orElseGet(UUID::randomUUID);
	}

	private static BlockPos newPosition() {
		HitResult hit = BaseMod.getEntityMouseOver();
		return hit instanceof BlockHitResult block ? block.getBlockPos().relative(block.getDirection()) : BlockPos.containing(hit.getLocation());
	}

	private void addRiding() {
		button(3, 32, 185, 50, 50, "Add");
		button(3, 48, 185, 75, 50, "Remove");
		ridingBox = new GuiScrollBox(addX + 60, addY + 28, 120, 185, ridingList.size(), 95, 15) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				drawString(nameOf(ridingList.get(index)), xPosition + xOffset + 5, yPosition + yOffset + 4, -1);
			}

			@Override
			public void selectElement() {
				updateEntity();
				selectRiding(selected);
				updateTabs();
			}

			@Override
			public void moveElement(int from, int to) {
				ridingList.add(to, ridingList.remove(from));
				selected = to;
				currentRiding = to;
			}
		};
		ridingBox.selected = currentRiding;
	}

	private void addObjects() {
		text(4, 100, 80, 75, (short)5, "Health", ItemEntity.class::isInstance, "Item Health");
		text(4, 100, 110, 75, (short)0, "Age", ItemEntity.class::isInstance, "Item Age");
		Predicate<Entity> orb = ExperienceOrb.class::isInstance;
		text(5, 100, 80, 75, (short)5, "Health", orb, "XP Health");
		text(5, 100, 110, 75, (short)0, "Age", orb, "XP Age");
		text(5, 100, 140, 75, (short)0, "Value", orb, "XP Value");
		text(6, 100, 80, 75, (short)0, "fuse", PrimedTnt.class::isInstance, "TNT Fuse");
		blockTexts(field(7, 100, 40, 75, "Block ID"), field(7, 100, 65, 75, "Block Metadata(damage)"), "sand", FallingBlockEntity.class::isInstance, "BlockState", state -> true);
		text(7, 100, 90, 75, 1, "Time", FallingBlockEntity.class::isInstance, "Age In Ticks");
		text(7, 100, 115, 75, 2.0F, "FallHurtAmount", FallingBlockEntity.class::isInstance, "Damage Per Block");
		text(7, 100, 140, 75, 40, "FallHurtMax", FallingBlockEntity.class::isInstance, "Max Damage");
		toggle(7, 100, 165, 75, false, "HurtEntities", FallingBlockEntity.class::isInstance, "Damage: off", "Damage: on");
		toggle(7, 100, 190, 75, true, "DropItem", FallingBlockEntity.class::isInstance, "Drop: off", "Drop: on");
		sandTileEButton = button(7, 47, 200, 50, 80, "Edit Tile Entity");
		text(8, 100, 80, 75, 0, "Life", FireworkRocketEntity.class::isInstance, "Age");
		text(8, 100, 110, 75, 15, "LifeTime", FireworkRocketEntity.class::isInstance, "Age To Explode");
		button(8, 35, 100, 140, 90, "Edit Explosions");
	}

	private void addProjectiles() {
		// Thrown items don't stick in blocks any more, so most of these values do nothing.
		Predicate<Entity> thrown = ThrowableItemProjectile.class::isInstance;
		text(9, 100, 40, 75, (short)-1, "xTile", thrown, "X Tile*");
		text(9, 100, 65, 75, (short)-1, "yTile", thrown, "Y Tile*");
		text(9, 100, 90, 75, (short)-1, "zTile", thrown, "Z Tile*");
		text(9, 100, 115, 75, (byte)0, "inTile", thrown, "In Tile Block ID*");
		text(9, 100, 140, 75, (byte)0, "shake", thrown, "Shake*");
		ownerText(9, 100, 165, 75, thrown, "Thrower Name");
		toggle(9, 95, 195, 85, false, "inGround", thrown, "In Ground*: no", "In Ground*: yes");
		potionDamage = field(10, 100, 80, 75, "Potion Color");
		text(potionDamage, "0", AbstractThrownPotion.class::isInstance, tags -> potionDamage(potion(tags)), (tags, text) ->
			setPotion(tags, Integer.parseInt(text), potion(tags).customEffects()));
		button(10, 37, 100, 100, 75, "Potion Effects");

		Predicate<Entity> fireball = AbstractHurtingProjectile.class::isInstance;
		text(11, 90, 40, 40, (short)-1, "xTile", fireball, "X Tile*");
		text(11, 140, 40, 40, (short)-1, "yTile", fireball, "Y Tile*");
		text(11, 190, 40, 40, (short)-1, "zTile", fireball, "Z Tile*");
		text(11, 90, 90, 75, (byte)0, "inTile", fireball, "In Tile*");
		toggle(11, 90, 115, 85, false, "inGround", fireball, "In Ground*: no", "In Ground*: yes");
		listText(field(11, 90, 65, 40, ""), 0, fireball, "Motion", 0, 3, false);
		listText(field(11, 140, 65, 40, "Velocity: x, y, z (same as in basics tab)"), 0, fireball, "Motion", 1, 3, false);
		listText(field(11, 190, 65, 40, ""), 0, fireball, "Motion", 2, 3, false);
		text(12, 95, 105, 85, (byte)1, "ExplosionPower", LargeFireball.class::isInstance, "Explosion Power");

		Predicate<Entity> arrow = AbstractArrow.class::isInstance;
		text(37, 70, 40, 50, (short)-1, "xTile", arrow, "X Tile*");
		text(37, 130, 40, 50, (short)-1, "yTile", arrow, "Y Tile*");
		text(37, 190, 40, 50, (short)-1, "zTile", arrow, "Z Tile*");
		blockTexts(field(37, 70, 65, 70, "In Tile Block ID"), field(37, 170, 65, 70, "In Tile Metadata"), "0", arrow, "inBlockState", state -> !state.isAir());
		text(37, 120, 90, 70, (byte)0, "shake", arrow, "Shake Time");
		toggle(37, 118, 115, 74, false, "inGround", arrow, "Not In Ground", "In Ground");
		text(37, 120, 140, 70, (byte)0, "pickup", arrow, "Can Be Picked Up");
		text(37, 120, 165, 70, 2.0, "damage", arrow, "Damage");
	}

	private void addLiving() {
		Predicate<Entity> living = Mob.class::isInstance;
		livingHealth = field(13, 70, 35, 60, "Health");
		text(livingHealth, "ERROR", living, tags -> "" + tags.getFloatOr("Health", 0.0F), (tags, text) -> tags.putFloat("Health", Float.parseFloat(text)));
		text(field(13, 140, 35, 60, "Absorption"), 0.0F, living, tags -> BaseMod.round(tags.getFloatOr("AbsorptionAmount", 0.0F), 2), (tags, text) -> {
			float amount = Float.parseFloat(text);
			tags.putFloat("AbsorptionAmount", amount);
			raiseMaxAbsorption(tags, amount);
		});
		text(13, 70, 60, 60, (short)0, "HurtTime", living, "Hurt Time");
		text(13, 140, 60, 60, (short)0, "DeathTime", living, "Death Time");
		text(13, 70, 85, 60, (short)0, "AttackTime", living, "Attack Time*");
		customName(13, 140, 85, 60, living, "Name");
		toggle(13, 138, 110, 64, false, "CustomNameVisible", living, "Name Hidden", "Name Shown");
		toggle(13, 66, 110, 68, false, "PersistenceRequired", living, "Despawns", "Persistant");
		toggle(13, 210, 65, 100, false, "CanPickUpLoot", living, "Can't Pick Up Loot", "Can Pick Up Loot");
		for (int i = 0; i < EQUIPMENT_NAMES.length; i++) {
			String slot = EQUIPMENT[i].getSerializedName();
			text(
				field(13, 125, 125 + 18 * i, 50, ""), ".085", living,
				tags -> "" + tags.getCompoundOrEmpty("drop_chances").getFloatOr(slot, 0.085F),
				(tags, text) -> {
					CompoundTag chances = tags.getCompoundOrEmpty("drop_chances").copy();
					chances.putFloat(slot, Float.parseFloat(text));
					tags.put("drop_chances", chances);
				}
			);
		}

		button(13, 36, 210, 80, 100, "Attributes");
		button(13, 39, 210, 30, 90, "Potion Effects");
	}

	/** The game cuts the absorption to an attribute that did not exist in 1.7.10. */
	private static void raiseMaxAbsorption(CompoundTag tags, float amount) {
		List<AttributeInstance.Packed> attributes = new ArrayList<>(readList(tags, "attributes", AttributeInstance.Packed.CODEC));
		for (AttributeInstance.Packed attribute : attributes) {
			if (attribute.attribute().equals(Attributes.MAX_ABSORPTION)) {
				if (attribute.baseValue() >= amount) {
					return;
				}

				attributes.remove(attribute);
				attributes.add(new AttributeInstance.Packed(Attributes.MAX_ABSORPTION, amount, attribute.modifiers()));
				storeList(tags, "attributes", AttributeInstance.Packed.CODEC, attributes);
				return;
			}
		}

		if (amount > 0.0F) {
			attributes.add(new AttributeInstance.Packed(Attributes.MAX_ABSORPTION, amount, List.of()));
			storeList(tags, "attributes", AttributeInstance.Packed.CODEC, attributes);
		}
	}

	private void addAnimals() {
		toggle(14, 100, 90, 100, false, "BatFlags", Bat.class::isInstance, "Not Hanging", "Hanging");
		text(15, 100, 80, 100, 0, "Age", Animal.class::isInstance, "Age (Negative = Baby)");
		text(15, 100, 120, 100, 0, "InLove", Animal.class::isInstance, "In Love");
		choice(
			16, 100, 90, 100, 0, Pig.class::isInstance, tags -> readEquipment(tags, SADDLE).isEmpty() ? 0 : 1,
			(tags, index) -> storeEquipment(tags, SADDLE, index == 0 ? ItemStack.EMPTY : new ItemStack(Items.SADDLE)), "Not Saddled", "Saddled"
		);
		toggle(17, 100, 90, 100, false, "Sheared", Sheep.class::isInstance, "Not Sheared", "Sheared");
		byteChoice(17, 100, 115, 100, 0, "Color", Sheep.class::isInstance, COLORS);

		Predicate<Entity> wolf = Wolf.class::isInstance;
		ownerText(18, 100, 60, 90, wolf, "Owner Name");
		toggle(18, 100, 85, 90, false, "Sitting", wolf, "Not Sitting", "Sitting");
		choice(
			18, 100, 110, 90, 0, wolf, tags -> anger(tags) > 0 ? 1 : 0, (tags, index) -> setAnger(tags, index * Integer.MAX_VALUE), "Not Angry", "Angry"
		);
		String[] collars = Arrays.stream(COLORS).map(color -> "Collar: " + color).toArray(String[]::new);
		byteChoice(18, 100, 135, 90, 14, "CollarColor", wolf, collars);

		Predicate<Entity> ocelot = ofKind(98);
		ownerText(19, 100, 60, 80, ocelot, "Owner Name");
		toggle(19, 100, 85, 80, false, "Sitting", ocelot, "Not Sitting", "Sitting");
		choice(19, 100, 110, 80, 0, ocelot, tags -> {
			return tags.getStringOr(Entity.TAG_ID, "").equals(id(EntityTypes.CAT)) ? CATS.indexOf(tags.getStringOr("variant", "")) : 0;
		}, (tags, index) -> {
			tags.putString(Entity.TAG_ID, id(index == 0 ? EntityTypes.OCELOT : EntityTypes.CAT));
			tags.putString("variant", CATS.get(index));
		}, "Ocelot Skin", "Black Cat Skin", "Red Cat Skin", "Siamese Skin");
		addHorse();
	}

	private void byteChoice(int tab, int x, int y, int buttonWidth, int initial, String tag, Predicate<Entity> applies, String... names) {
		choice(
			tab, x, y, buttonWidth, initial, applies,
			tags -> (int)tags.getByteOr(tag, (byte)initial), (tags, index) -> tags.putByte(tag, index.byteValue()), names
		);
	}

	private void addHorse() {
		Predicate<Entity> horse = AbstractHorse.class::isInstance;
		toggle(29, 60, 40, 120, false, "EatingHaystack", horse, "Not Eating Haystack", "Eating Haystack");
		toggle(29, 60, 65, 50, false, "Bred", horse, "Not Bred", "Bred");
		toggle(29, 112, 65, 50, false, "ChestedHorse", horse, "No Chest", "Chest");
		toggle(29, 190, 40, 120, false, "HasReproduced", horse, "Hasn't Reproduced*", "Has Reproduced*");
		typeChoice(29, 164, 65, 45, 100, "Regular", "Donkey", "Mule", "Zombie", "Skeleton");
		ownerText(29, 60, 90, 80, horse, "Owner Name");
		text(29, 145, 90, 40, 0, "Temper", horse, "Tame Chance");
		toggle(29, 200, 90, 50, false, "Tame", horse, "Not Tame", "Tame");
		Predicate<Entity> colored = Horse.class::isInstance;
		choice(
			29, 211, 65, 55, 0, colored, tags -> tags.getIntOr("Variant", 0) & 255,
			(tags, index) -> tags.putInt("Variant", tags.getIntOr("Variant", 0) & ~255 | index), HORSE_COLORS
		);
		choice(
			29, 268, 65, 50, 0, colored, tags -> tags.getIntOr("Variant", 0) >> 8,
			(tags, index) -> tags.putInt("Variant", tags.getIntOr("Variant", 0) & 255 | index << 8), HORSE_MARKINGS
		);
	}

	private void addMonsters() {
		toggle(20, 100, 85, 120, false, "PlayerCreated", IronGolem.class::isInstance, "Not Created By Player", "Created By Player");
		Predicate<Entity> creeper = Creeper.class::isInstance;
		toggle(21, 100, 60, 120, false, "powered", creeper, "Not Powered", "Powered");
		text(21, 100, 85, 80, (short)30, "Fuse", creeper, "Fuse Length");
		text(21, 100, 110, 80, (byte)3, "ExplosionRadius", creeper, "Explosion radius");
		blockTexts(
			field(22, 100, 60, 80, "Carried Block ID"), field(22, 100, 85, 80, "Carried Block Metadata"),
			"0", Enderman.class::isInstance, "carriedBlockState", state -> !state.isAir()
		);
		typeChoice(23, 100, 80, 120, 51, "Regular Skeleton", "Wither Skeleton", "Stray");
		text(24, 100, 85, 80, 220, "Invul", WitherBoss.class::isInstance, "Invulnerable ticks left");
		typeChoice(25, 100, 60, 120, 54, "Regular Zombie", "Villager Zombie");
		toggle(25, 100, 85, 120, false, "IsBaby", ofKind(54), "Adult", "Baby");
		text(25, 100, 110, 80, -1, "ConversionTime", ofKind(54), "Conversion Time");
		Predicate<Entity> pigZombie = ZombifiedPiglin.class::isInstance;
		toggle(26, 100, 60, 120, false, "IsVillager", pigZombie, "Regular Zombie*", "Villager Zombie*");
		toggle(26, 100, 85, 120, false, "IsBaby", pigZombie, "Adult", "Baby");
		text(field(26, 100, 110, 80, "Anger Level"), 0, pigZombie, tags -> "" + anger(tags), (tags, text) -> setAnger(tags, Integer.parseInt(text)));
		text(26, 100, 135, 80, -1, "ConversionTime", pigZombie, "Conversion Time*");
		text(27, 100, 85, 80, (byte)1, "ExplosionPower", Ghast.class::isInstance, "Explosion Power");
		text(28, 100, 85, 80, 1, "Size", AbstractCubeMob.class::isInstance, "Slime Size");

		button(36, 34, 110, 70, 80, "Edit Trades");
		choice(36, 110, 105, 80, 0, Villager.class::isInstance, GuiPickEntity::profession, (tags, index) -> {
			CompoundTag data = tags.getCompoundOrEmpty("VillagerData");
			data.putString("profession", PROFESSIONS.get(index).getFirst());
			tags.put("VillagerData", data);
			if (tags.getIntOr("Xp", 0) == 0) {
				// A villager without experience loses its profession when it has no workstation.
				tags.putInt("Xp", 1);
			}
		}, "Farmer", "Librarian", "Priest", "Blacksmith", "Butcher", "Generic");
		text(36, 110, 130, 80, 0, "Riches", Villager.class::isInstance, "Riches*");
	}

	private static int profession(CompoundTag tags) {
		String profession = tags.getCompoundOrEmpty("VillagerData").getStringOr("profession", "");
		for (int i = 0; i < PROFESSIONS.size(); i++) {
			if (PROFESSIONS.get(i).contains(profession)) {
				return i;
			}
		}

		return -1;
	}

	/** Ticks the entity stays angry. The game stores the time when it calms down. */
	private int anger(CompoundTag tags) {
		long ticks = tags.getLong("anger_end_time").map(end -> end - mc.level.getGameTime()).orElse((long)tags.getIntOr("AngerTime", 0));
		return (int)Math.clamp(ticks, 0, Integer.MAX_VALUE);
	}

	private void setAnger(CompoundTag tags, int ticks) {
		tags.putLong("anger_end_time", ticks > 0 ? mc.level.getGameTime() + ticks : -1);
		if (ticks <= 0) {
			tags.remove("angry_at");
		}
	}

	private void addMinecarts() {
		Predicate<Entity> minecart = AbstractMinecart.class::isInstance;
		GuiNamedTextField block = field(30, 100, 95, 45, "Block ID");
		GuiNamedTextField metadata = field(30, 150, 95, 45, "Metadata");
		NBTGuiElement containsBlock = choice(
			30, 100, 70, 145, 0, minecart, tags -> tags.contains("DisplayState") ? 1 : 0,
			(tags, index) -> writeBlock(tags, "DisplayState", block, metadata, state -> index == 1), "Doesn't Contain Block", "Contains Block"
		);
		blockTexts(block, metadata, "stone", minecart, "DisplayState", state -> containsBlock.value().equals("1"));
		text(
			field(30, 200, 95, 45, "Offset"), 0, minecart, tags -> "" + tags.getIntOr("DisplayOffset", DEFAULT_OFFSET),
			(tags, text) -> tags.putInt("DisplayOffset", Integer.parseInt(text))
		);
		customName(30, 100, 120, 145, minecart, "Custom Name");
		text(31, 100, 70, 45, 0.0, "PushX", MinecartFurnace.class::isInstance, "Push X");
		text(31, 150, 70, 45, 0.0, "PushZ", MinecartFurnace.class::isInstance, "Push Z");
		text(31, 100, 95, 95, (short)0, "Fuel", MinecartFurnace.class::isInstance, "Fuel");
		text(32, 100, 95, 70, -1, "fuse", MinecartTNT.class::isInstance, "Fuse");
		button(33, 33, 100, 80, 80, "Edit Spawner");
		text(35, 100, 95, 70, -1, "TransferCooldown", MinecartHopper.class::isInstance, "Transfer Cooldown*");
	}

	private void addHanging() {
		hangingTexts(38, true);
		choice(
			38, 100, 90, 110, 0, Painting.class::isInstance, tags -> PAINTING_IDS.indexOf(tags.getStringOr("variant", "")),
			(tags, index) -> tags.putString("variant", PAINTING_IDS.get(index)), PAINTINGS
		);
		hangingTexts(39, false);
		text(39, 130, 90, 50, (byte)0, "ItemRotation", ItemFrame.class::isInstance, "Item Rotation");
		text(39, 130, 115, 50, 1.0F, "ItemDropChance", ItemFrame.class::isInstance, "Drop Chance");
	}

	private static ItemStack readStack(CompoundTag tags, String tag) {
		return tags.read(tag, ItemStack.CODEC, LegacyData.ops()).orElse(ItemStack.EMPTY);
	}

	private static void storeStack(CompoundTag tags, String tag, ItemStack stack) {
		tags.remove(tag);
		if (!stack.isEmpty()) {
			tags.store(tag, ItemStack.CODEC, LegacyData.ops(), stack);
		}
	}

	private static ItemStack readEquipment(CompoundTag tags, int slot) {
		return readStack(tags.getCompoundOrEmpty("equipment"), EQUIPMENT[slot].getSerializedName());
	}

	private static void storeEquipment(CompoundTag tags, int slot, ItemStack stack) {
		CompoundTag stacks = tags.getCompoundOrEmpty("equipment");
		storeStack(stacks, EQUIPMENT[slot].getSerializedName(), stack);
		tags.put("equipment", stacks);
	}

	private void storeInventory(CompoundTag tags, int slot, ItemStack stack) {
		List<ItemStackWithSlot> stacks = new ArrayList<>(readList(tags, "Items", ItemStackWithSlot.CODEC));
		stacks.removeIf(item -> item.slot() == slot);
		if (!stack.isEmpty()) {
			stacks.add(new ItemStackWithSlot(slot, stack));
		}

		storeList(tags, "Items", ItemStackWithSlot.CODEC, stacks);
		// The game would replace the items with the loot of a chest nobody opened yet.
		tags.remove("LootTable");
		tags.remove("LootTableSeed");
	}

	private static <T> List<T> readList(CompoundTag tags, String tag, Codec<T> codec) {
		return tags.read(tag, codec.listOf(), LegacyData.ops()).orElse(List.of());
	}

	private static <T> void storeList(CompoundTag tags, String tag, Codec<T> codec, List<T> list) {
		tags.store(tag, codec.listOf(), LegacyData.ops(), list);
	}

	private static PotionContents potion(CompoundTag tags) {
		return readStack(tags, "Item").getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
	}

	/** The potions of 1.7.10 by the damage of their item. */
	private static Map<Integer, PotionContents> legacyPotions() {
		if (legacyPotions == null) {
			legacyPotions = new LinkedHashMap<>();
			for (int damage : new int[]{0, 16, 32, 64}) {
				legacyPotions.put(damage, legacyPotion(damage));
			}

			for (int modifier : new int[]{8192, 8192 + 32, 8192 + 64}) {
				for (int effect = 0; effect < 16; effect++) {
					legacyPotions.put(modifier + effect, legacyPotion(modifier + effect));
				}
			}
		}

		return legacyPotions;
	}

	private static PotionContents legacyPotion(int damage) {
		return LegacyData.item(POTION_ID, damage).getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
	}

	private static String potionDamage(PotionContents potion) {
		for (Map.Entry<Integer, PotionContents> legacy : legacyPotions().entrySet()) {
			boolean same = potion.customEffects().isEmpty() && potion.customColor().isEmpty()
				? potion.potion().equals(legacy.getValue().potion())
				: potion.getColor() == legacy.getValue().getColor();
			if (same) {
				return "" + legacy.getKey();
			}
		}

		return "" + (RGB | potion.getColor() & 0xFFFFFF);
	}

	/** Custom effects replace the ones of the damage, which then only is the colour. */
	private static void setPotion(CompoundTag tags, int damage, List<MobEffectInstance> effects) {
		if (damage < 0 || damage > Short.MAX_VALUE && damage < RGB) {
			throw new NumberFormatException();
		}

		PotionContents potion = damage < RGB ? legacyPotion(damage) : null;
		if (potion == null || !effects.isEmpty()) {
			int color = potion == null ? damage & 0xFFFFFF : potion.getColor();
			potion = new PotionContents(Optional.empty(), Optional.of(color), effects, Optional.empty());
		}

		ItemStack stack = readStack(tags, "Item");
		if (stack.isEmpty()) {
			stack = new ItemStack(Items.SPLASH_POTION);
		}

		stack.set(DataComponents.POTION_CONTENTS, potion);
		storeStack(tags, "Item", stack);
	}

	private void resetTextFields() {
		guis.forEach(NBTGuiElement::reset);
		UUID uuid = UUID.randomUUID();
		uuidMost.setText("" + uuid.getMostSignificantBits());
		uuidLeast.setText("" + uuid.getLeastSignificantBits());
		formatError = null;
	}

	private void showEntity() {
		if (entity != null) {
			guis.forEach(element -> element.setFromNBT(entity, sample));
		}
	}

	/** Changes the data of the selected entity. */
	private void edit(Consumer<CompoundTag> change) {
		CompoundTag tags = entity.copy();
		change.accept(tags);
		setEntity(tags);
		ridingList.set(currentRiding, tags);
	}

	private Entity createModel(CompoundTag tags) {
		try {
			Entity created = EntityData.create(tags, mc.level);
			if (created != null && !(created instanceof Projectile)) {
				created.setYRot(0.0F);
				created.setXRot(0.0F);
				created.setYBodyRot(0.0F);
				created.setYHeadRot(0.0F);
			}

			return created;
		} catch (RuntimeException e) {
			LOGGER.warn("Can't create the edited entity", e);
			return null;
		}
	}

	private void chooseKind(Kind chosen) {
		tabIndex = 2;
		if (chosen != kind) {
			CompoundTag tags = new CompoundTag();
			tags.putString(Entity.TAG_ID, id(chosen.types[0]));
			boolean wasMob = sample instanceof Mob;
			setType(chosen.types[0]);
			if (wasMob && sample instanceof Mob) {
				for (String kept : List.of("equipment", "active_effects", "attributes")) {
					if (entity.contains(kept)) {
						tags.put(kept, entity.get(kept).copy());
					}
				}
			}

			ItemStack hand = readEquipment(tags, HAND);
			if (chosen.id == 51) {
				storeEquipment(tags, HAND, new ItemStack(Items.BOW));
			} else if (chosen.id == 57) {
				storeEquipment(tags, HAND, new ItemStack(Items.GOLDEN_SWORD));
			} else if (ItemStack.matches(hand, new ItemStack(Items.BOW)) || ItemStack.matches(hand, new ItemStack(Items.GOLDEN_SWORD))) {
				storeEquipment(tags, HAND, ItemStack.EMPTY);
			}

			if (chosen.id == 1) {
				storeStack(tags, "Item", new ItemStack(Items.STONE));
			}

			if (sample instanceof LivingEntity living) {
				livingHealth.setText("" + living.getMaxHealth() / (chosen.id == 64 ? 3.0F : 1.0F));
			}

			guis.forEach(NBTGuiElement::forgetStored);
			entity = tags;
			model = null;
		}

		updateTabs();
	}

	/** Reads the fields into the data of the entity, which stays as it was if one of them is wrong. */
	private void updateEntity() {
		if (sample == null) {
			return;
		}

		getButtonFromId(0).displayString = nameOf(type);
		CompoundTag tags = entity.copy();
		try {
			guis.forEach(element -> element.addToTags(tags, sample));
			EntityType<?> chosen = typeOf(tags);
			if (chosen != type) {
				// The new type can have values the old one did not have.
				setType(chosen);
				guis.forEach(NBTGuiElement::forgetStored);
				guis.forEach(element -> element.addToTags(tags, sample));
			}
		} catch (NumberFormatException e) {
			formatError = WRONG_NUMBER;
			return;
		} catch (IllegalArgumentException e) {
			formatError = e.getMessage();
			return;
		}

		guis.forEach(element -> element.setStored(sample));
		if (model == null || !tags.equals(entity)) {
			setEntity(tags);
			ridingList.set(currentRiding, tags);
		}

		if (kindId() == 1 && itemItem.isEmpty()) {
			formatError = "The item must not be empty.";
		} else {
			formatError = model == null ? "The game can't create this entity." : null;
		}

		if (kindId() == 21) {
			sandTileEButton.enabled = sandTileEButton.visible && sandEditor() != null;
		}
	}

	/** The editor for the tile entity of a falling block, null if there is none. */
	private GuiEditTileEntity sandEditor() {
		BlockState state = entity.read("BlockState", BlockState.CODEC).orElse(Blocks.SAND.defaultBlockState());
		BlockPos pos = BlockPos.containing(entity.read(Entity.TAG_POS, Vec3.CODEC).orElse(Vec3.ZERO));
		CompoundTag data = entity.getCompound("TileEntityData").orElseGet(() -> GuiEditTileEntity.defaultTags(pos, state));
		return GuiEditTileEntity.forBlock(this, pos, state, data);
	}

	private void setTabButton(int id, String label, int tab) {
		GuiButton button = getButtonFromId(id);
		button.displayString = label;
		button.visible = tabIndex >= 2 && tabIndex < FAVORITES;
		button.enabled = button.visible && !label.isEmpty() && tabIndex != tab;
		buttonTabs[id] = tab;
	}

	private void setTabButtons() {
		setTabButton(3, "Basics", 2);
		setTabButton(4, "Riding", 3);
		switch (kindId()) {
			case 1 -> setTabButton(5, "Item", 4);
			case 2 -> setTabButton(5, "XP orb", 5);
			case 20 -> setTabButton(5, "Fuse", 6);
			case 21 -> setTabButton(5, "Sand", 7);
			case 22 -> setTabButton(5, "Fireworks", 8);
			case 9 -> setTabButton(5, "Painting", 38);
			case 18 -> setTabButton(5, "Frame", 39);
			default -> {
				switch (sample) {
					case ThrowableItemProjectile _ -> setTabButton(5, "Projectile", 9);
					case AbstractHurtingProjectile _ -> setTabButton(5, "Fireball", 11);
					case Mob _ -> setTabButton(5, "Living", 13);
					case AbstractMinecart _ -> setTabButton(5, "Minecart", 30);
					case AbstractArrow _ -> setTabButton(5, "Arrow", 37);
					case null, default -> setTabButton(5, "", 0);
				}
			}
		}

		switch (kindId()) {
			case 16 -> setTabButton(6, "Potion", 10);
			case 12 -> setTabButton(6, "Power", 12);
			case 65 -> setTabButton(6, "Bat", 14);
			case 99 -> setTabButton(6, "Golem", 20);
			case 50 -> setTabButton(6, "Creeper", 21);
			case 58 -> setTabButton(6, "Enderman", 22);
			case 51 -> setTabButton(6, "Skeleton", 23);
			case 64 -> setTabButton(6, "Wither", 24);
			case 54 -> setTabButton(6, "Zombie", 25);
			case 57 -> setTabButton(6, "Pig Zombie", 26);
			case 56 -> setTabButton(6, "Ghast", 27);
			case 44 -> setTabButton(6, "Furnace", 31);
			case 45 -> setTabButton(6, "TNT", 32);
			case 47 -> setTabButton(6, "Spawner", 33);
			case 43 -> setTabButton(6, "Chest", 34);
			case 46 -> setTabButton(6, "Hopper", 35);
			case 120 -> setTabButton(6, "Villager", 36);
			default -> {
				switch (sample) {
					case Animal _ -> setTabButton(6, "Breeding", 15);
					case AbstractCubeMob _ -> setTabButton(6, "Slime", 28);
					case null, default -> setTabButton(6, "", 0);
				}
			}
		}

		switch (kindId()) {
			case 90 -> setTabButton(7, "Pig", 16);
			case 91 -> setTabButton(7, "Sheep", 17);
			case 95 -> setTabButton(7, "Wolf", 18);
			case 98 -> setTabButton(7, "Ocelot", 19);
			default -> {
				if (sample instanceof AbstractHorse) {
					setTabButton(7, "Horse", 29);
				} else {
					setTabButton(7, "", 0);
				}
			}
		}
	}

	private void updateTabs() {
		for (int i = 0; i < TABS; i++) {
			boolean shown = i == tabIndex;
			for (Object gui : tabs.get(i)) {
				if (gui instanceof GuiButton button) {
					button.enabled = shown;
					button.visible = shown;
				} else if (gui instanceof GuiNamedTextField field) {
					field.setEnabled(shown);
					field.setVisible(shown);
					if (!shown) {
						field.setFocused(false);
					}
				}
			}
		}

		setTabButtons();
		getButtonFromId(9016).visible = getButtonFromId(3).visible;
		getButtonFromId(9016).enabled = getButtonFromId(3).visible;
		getButtonFromId(0).displayString = nameOf(type);
		updateEntity();
		if (formatError == null) {
			// Two tabs show the velocity.
			showEntity();
		}

		getButtonFromId(48).enabled &= ridingList.size() > 1;
		boolean hasFavorites = !favoritePages.get(pageNum).isEmpty();
		getButtonFromId(42).enabled &= entity != null;
		getButtonFromId(43).enabled &= hasFavorites;
		getButtonFromId(44).enabled &= hasFavorites;
		getButtonFromId(45).enabled &= pageNum > 0;
		favBox.numElements = favoritePages.get(pageNum).size();
		favBox.selected = Math.clamp(favBox.selected, 0, Math.max(0, favBox.numElements - 1));
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		super.actionPerformed(button);
		guis.forEach(element -> element.actionPerformed(button));
		if (button.id > 100 && button.id <= 100 + KINDS.size()) {
			chooseKind(KINDS.get(button.id - 101));
			return;
		}

		switch (button.id) {
			case -1 -> {
				if (tabIndex == FAVORITES) {
					tabIndex = prevTab;
				} else {
					prevTab = tabIndex;
					tabIndex = FAVORITES;
				}
			}
			case 0 -> tabIndex = kindId() > 53 ? 1 : 0;
			case 1 -> {
				updateEntity();
				if (formatError == null) {
					save();
				}

				return;
			}
			case 2 -> {
				show(parent);
				return;
			}
			case 3, 4, 5, 6, 7 -> tabIndex = buttonTabs[button.id];
			case 32 -> {
				updateEntity();
				ridingList.addFirst(null);
				selectRiding(0);
				tabIndex = 0;
			}
			case 48 -> {
				ridingList.remove(currentRiding);
				selectRiding(Math.min(currentRiding, ridingList.size() - 1));
			}
			case 42 -> favoritePages.get(pageNum).add(entity.copy());
			case 43 -> favoritePages.get(pageNum).remove(favBox.selected);
			case 44 -> {
				CompoundTag favorite = favoritePages.get(pageNum).get(favBox.selected).copy();
				ridingList.set(currentRiding, favorite);
				setEntity(favorite);
				resetTextFields();
				showEntity();
				prevTab = 2;
			}
			case 45 -> {
				if (favoritePages.get(pageNum).isEmpty()) {
					favoritePages.remove(pageNum);
				}

				pageNum--;
				favBox.selected = 0;
			}
			case 46 -> {
				pageNum++;
				if (pageNum == favoritePages.size()) {
					favoritePages.add(new ArrayList<>());
				}

				favBox.selected = 0;
			}
			case 99 -> tabIndex = 1;
			case 100 -> tabIndex = 0;
			case 33, 34, 35, 36, 37, 39, 47 -> {
				updateEntity();
				if (formatError == null) {
					openEditor(button.id);
				}

				return;
			}
			default -> {
				return;
			}
		}

		updateTabs();
	}

	private void selectRiding(int riding) {
		select(riding);
		ridingBox.numElements = ridingList.size();
		ridingBox.selected = riding;
		resetTextFields();
		showEntity();
	}

	/** Opens the screen for a part of the data. */
	private void openEditor(int button) {
		if (button == 33) {
			BlockPos pos = BlockPos.containing(entity.read(Entity.TAG_POS, Vec3.CODEC).orElse(Vec3.ZERO));
			show(new GuiEditSpawner(this, pos, Blocks.SPAWNER.defaultBlockState(), entity).onSave((state, data) -> {
				setEntity(data);
				ridingList.set(currentRiding, data);
			}));
		} else if (button == 34) {
			List<MerchantOffer> offers = readList(entity.getCompoundOrEmpty("Offers"), "Recipes", MerchantOffer.CODEC);
			show(new GuiEditVillagerTrades(offers, this, changed -> edit(tags -> {
				CompoundTag stored = new CompoundTag();
				storeList(stored, "Recipes", MerchantOffer.CODEC, changed);
				tags.put("Offers", stored);
			})));
		} else if (button == 35) {
			ItemStack rocket = readStack(entity, "FireworksItem");
			ItemStack edited = rocket.isEmpty() ? new ItemStack(Items.FIREWORK_ROCKET) : rocket;
			Fireworks fireworks = edited.getOrDefault(DataComponents.FIREWORKS, new Fireworks(1, List.<FireworkExplosion>of()));
			show(new GuiChooseFireworks(fireworks.explosions(), this, changed -> edit(tags -> {
				edited.set(DataComponents.FIREWORKS, new Fireworks(fireworks.flightDuration(), List.copyOf(changed)));
				storeStack(tags, "FireworksItem", edited);
			})));
		} else if (button == 36) {
			show(new GuiEditBaseAttributes((LivingEntity)EntityData.create(entity, mc.level), this, changed -> edit(tags ->
				storeList(tags, "attributes", AttributeInstance.Packed.CODEC, changed))));
		} else if (button == 37) {
			int damage = Integer.parseInt(potionDamage.getText());
			show(new GuiChoosePotions(potion(entity).customEffects(), this, changed -> edit(tags -> setPotion(tags, damage, List.copyOf(changed)))));
		} else if (button == 39) {
			show(new GuiChoosePotions(readList(entity, "active_effects", MobEffectInstance.CODEC), this, changed -> edit(tags ->
				storeList(tags, "active_effects", MobEffectInstance.CODEC, changed))));
		} else if (button == 47) {
			show(sandEditor().onSave((state, data) -> edit(tags -> {
				tags.store("BlockState", BlockState.CODEC, state);
				tags.put("TileEntityData", data);
			})));
		}
	}

	private void save() {
		CompoundTag saved = null;
		for (CompoundTag current : ridingList.reversed()) {
			if (current != null) {
				CompoundTag rider = current.copy();
				if (saved != null) {
					rider.put(EntityData.RIDING, saved);
				}

				saved = rider;
			}
		}

		if (saved != null) {
			save.accept(saved);
		}

		show(parent);
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		super.mouseClicked(x, y, button);
		if (mc.gui.screen() != this) {
			return;
		}

		if (tabIndex == FAVORITES) {
			favBox.mouseClick(x, y);
		} else if (tabIndex == 3) {
			ridingBox.mouseClick(x, y);
		}

		updateEntity();
	}

	@Override
	protected void keyTyped(char key, int keyCode) {
		super.keyTyped(key, keyCode);
		if (mc.gui.screen() == this) {
			updateEntity();
		}
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		if (BaseMod.debugMode) {
			drawRect(addX, addY, width - addX, height - addY, -2005401788);
		}

		rotation++;
		if (tabIndex > 1 && model != null) {
			drawModel(model, addX + 281, addY + 221, 1.0F);
		}

		super.drawScreen(x, y, partial);
		if (tabIndex == 2 && formatError == null) {
			drawString("Things with * either do nothing", addX + 60, addY + 200, 16777215);
			drawString("or scould screw stuff up.", addX + 60, addY + 210, 16777215);
		}

		if (formatError != null) {
			drawString(formatError, addX + 60, addY + 200, 16711680);
		}

		if (tabIndex == 2 && (kindId() == 13 || kindId() == 19)) {
			drawString("WARNING:", addX + 200, addY + 100, 16737894);
			drawString(kindId() == 13 ? "Small fireball buggy" : "Wither skull buggy", addX + 200, addY + 110, 16737894);
		}

		if (tabIndex == 3) {
			drawString("null", addX + 60, addY + 200, 16777215);
			ridingBox.draw(x, y);
			ridingBox.update(x, y);
		} else if (tabIndex == FAVORITES) {
			favBox.draw(x, y);
			favBox.update(x, y);
			drawCenteredString("Page " + (pageNum + 1) + "/" + favoritePages.size(), addX + 261, addY + 118, 16777215);
		} else {
			drawSlots(x, y);
		}

		if (isMouseDown()) {
			drawString(x - addX + " " + (y - addY), 0, 0, -1);
		}
	}

	private void drawSlots(int x, int y) {
		if (tabIndex == 4) {
			drawString("Item", addX + 129, addY + 140, -1);
			drawSlot(itemItem, 130, 150, x, y, (tags, stack) -> storeStack(tags, "Item", stack));
		} else if (tabIndex == 13) {
			for (int i = 0; i < EQUIPMENT_NAMES.length; i++) {
				drawString(EQUIPMENT_NAMES[i], addX + 70, addY + 130 + 18 * i, -1);
				drawEquipment(i, 100, 125 + 18 * i, x, y);
			}
		} else if (tabIndex == 29) {
			drawCenteredString("Saddle", addX + 110, addY + 105, -1);
			drawCenteredString("Armor", addX + 160, addY + 105, -1);
			drawEquipment(SADDLE, 100, 115, x, y);
			drawEquipment(HORSE_ARMOR, 150, 115, x, y);
			if (sample instanceof AbstractChestedHorse && entity.getBooleanOr("ChestedHorse", false)) {
				drawString("Inventory", addX + 120, addY + 138, -1);
				drawInventory(15, 5, 100, 150, x, y);
			} else {
				for (int i = 0; i < 15; i++) {
					drawStack(ItemStack.EMPTY, addX + 100 + 18 * (i % 5), addY + 150 + 18 * (i / 5), x, y, true, false);
				}

				drawGradientRect(addX + 99, addY + 149, addX + 190, addY + 204, -1440603613, -1440603613);
				drawString("Inventory", addX + 120, addY + 138, 6710886);
			}
		} else if (tabIndex == 34) {
			drawInventory(27, 9, 80, 75, x, y);
		} else if (tabIndex == 35) {
			drawInventory(5, 5, 100, 60, x, y);
			boolean inside = x > addX + 100 && x < addX + 190 && y > addY + 60 && y < addY + 80;
			drawString("" + (inside ? (x - addX - 100) / 18 : -1), 50, 50, 16777215);
		}
	}

	private void drawSlot(ItemStack stack, int left, int top, int x, int y, BiConsumer<CompoundTag, ItemStack> store) {
		if (drawEditableStack(stack, addX + left, addY + top, x, y, true)) {
			show(new GuiModifySlot(this, stack, changed -> edit(tags -> store.accept(tags, changed))));
		}
	}

	private void drawEquipment(int slot, int left, int top, int x, int y) {
		drawSlot(equipment[slot], left, top, x, y, (tags, stack) -> storeEquipment(tags, slot, stack));
	}

	private void drawInventory(int size, int columns, int left, int top, int x, int y) {
		for (int i = 0; i < size; i++) {
			int slot = i;
			drawSlot(inventory[i], left + 18 * (i % columns), top + 18 * (i / columns), x, y, (tags, stack) -> storeInventory(tags, slot, stack));
		}
	}

	/** Draws the turning entity. The numbers are the ones of 1.7.10, x and y are the place most entities stand at. */
	private void drawModel(Entity shown, int x, int y, float factor) {
		if (shown == null) {
			return;
		}

		Kind shownKind = kindOf(shown.getType());
		int id = shownKind == null ? 0 : shownKind.id;
		float scale = 50.0F;
		int rotate1 = 30;
		int rotate2 = 0;
		int modelX = 0;
		int modelY = 0;
		switch (id) {
			case 1 -> {
				scale = 150.0F;
				modelY = -10;
			}
			case 2, 11, 13, 14, 15, 16, 17, 22 -> {
				rotate1 = 0;
				scale = 150.0F;
			}
			case 9 -> {
				scale = 40.0F;
				modelX = -10;
				modelY = -50;
				rotation = 220;
			}
			case 10 -> {
				rotate1 = 45;
				rotate2 = -90;
				modelX = 15;
				modelY = -30;
				scale = 75.0F;
			}
			case 12 -> rotate1 = 0;
			case 18 -> {
				scale = 100.0F;
				modelY = -30;
			}
			case 19 -> scale = 100.0F;
			case 20 -> {
				modelX = -20;
				modelY = -30;
			}
			case 21 -> modelY = -30;
			case 41, 42, 43, 44, 45, 46, 47 -> {
				modelX = -10;
				modelY = -20;
			}
			case 52 -> {
				modelX = -20;
				modelY = -10;
			}
			case 53 -> scale = 11.0F;
			case 56 -> {
				scale = 12.0F;
				modelX = -10;
				modelY = -30;
			}
			case 63 -> {
				scale = 8.0F;
				modelX = -10;
				modelY = -30;
				rotate2 = 60;
			}
			case 64 -> {
				scale = 25.0F;
				modelX = -10;
				modelY = 15;
			}
			case 65 -> {
				scale = 120.0F;
				modelX = -10;
				modelY = 10;
			}
			case 94 -> modelY = -45;
			case 200 -> {
				scale = 35.0F;
				modelY = -30;
			}
			default -> {
			}
		}

		if (!(shown instanceof LivingEntity)) {
			shown.tickCount = rotation / 2;
		}

		Quaternionf turn = new Quaternionf()
			.rotateX((float)Math.toRadians(rotate1))
			.rotateY((float)Math.toRadians(-rotation))
			.rotateX((float)Math.toRadians(rotate2));
		if (shown instanceof Painting) {
			// The front is always visible, whatever the direction of the painting is.
			turn.rotateY((float)Math.toRadians(shown.getDirection().get2DDataValue() * 90 - 180));
		}

		drawEntity(shown, x + (int)(modelX * factor), y + (int)(modelY * factor), scale * factor, new Vector3f(), turn);
	}

	@Override
	public void removed() {
		super.removed();
		while (favoritePages.size() > 1 && favoritePages.getLast().isEmpty()) {
			favoritePages.removeLast();
		}

		BaseMod.saveConfigs();
	}
}
