package person.mister.auw;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import person.mister.auw.tileEntity.GuiEditTileEntity;

/** Runs the real game and uses the screens of the mod in it. Start it with "gradlew runClientGameTest". */
public class AllUWantTest implements FabricClientGameTest {
	private static final BlockPos FLOOR = new BlockPos(0, -61, 5);
	/** The place the player builds at when looking at the floor block, whose middle is behind the edge of this one. */
	private static final BlockPos TARGET = new BlockPos(0, -60, 4);
	private static final AABB AREA = new AABB(TARGET).inflate(12.0);
	private GuiButton cycled;
	private final List<String> failures = new ArrayList<>();
	private final Set<EntityType<?>> spawned = ConcurrentHashMap.newKeySet();
	private ClientGameTestContext game;
	private TestSingleplayerContext world;

	@Override
	public void runTest(ClientGameTestContext context) {
		game = context;
		// Some entities, like snowballs, are gone again at once.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> spawned.add(entity.getType()));
		try (TestSingleplayerContext created = context.worldBuilder().create()) {
			world = created;
			command("gamerule minecraft:advance_time false");
			command("gamerule minecraft:spawn_mobs false");
			command("gamerule minecraft:tnt_explodes false");
			command("time set noon");
			command("gamemode creative @a");
			command("tp @a 0 -60 0 0 0");
			context.waitTicks(20);
			section("data", () -> context.runOnClient(mc -> testData()));
			section("blocks", this::testNewBlocks);
			section("blocks", this::testEditedBlock);
			section("blocks", this::testUnusualBlocks);
			section("values", this::testValues);
			section("values", this::testLists);
			section("objects", () -> testAllEntities(101, 127));
			section("mobs", () -> testAllEntities(128, 154));
			section("screens", this::testEditedEntity);
			section("screens", this::testInventory);
			section("screens", this::testFavorites);
			section("screens", this::testDebugMode);
		}

		check(failures.isEmpty(), failures.size() + " failures:\n" + String.join("\n", failures));
	}

	/** Goes on after a failure. ALLUWANT_TEST can name the only sections to run, so several games can share the work. */
	private void section(String name, Runnable test) {
		String chosen = System.getenv("ALLUWANT_TEST");
		if (chosen != null && !List.of(chosen.split(",")).contains(name)) {
			return;
		}

		try {
			test.run();
		} catch (AssertionError | RuntimeException e) {
			e.printStackTrace();
			failures.add(name + ": " + e);
			picture("failure_" + failures.size());
		}

		game.runOnClient(mc -> mc.gui.setScreen(null));
		removeEntities();
	}

	private static void check(boolean condition, String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}

	private static void same(Object expected, Object actual) {
		check(Objects.equals(expected, actual), "expected " + expected + " but got " + actual);
	}

	private void command(String command) {
		world.getServer().runCommand(command);
	}

	/** Pictures are in build/run/clientGameTest/screenshots. */
	private void picture(String name) {
		game.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
	}

	private Screen screen() {
		return game.computeOnClient(mc -> mc.gui.screen());
	}

	/** Clicks a button of the open screen with the mouse. */
	private void click(int id) {
		double[] cursor = game.computeOnClient(mc -> {
			GuiButton button = ((GuiWithTextBoxes)mc.gui.screen()).getButtonFromId(id);
			check(button != null && button.enabled && button.visible, "button " + id + " can't be clicked in " + mc.gui.screen());
			double scale = mc.getWindow().getGuiScale();
			return new double[]{(button.xPosition + button.width / 2.0) * scale, (button.yPosition + button.height / 2.0) * scale};
		});
		game.getInput().setCursorPos(cursor[0], cursor[1]);
		game.getInput().pressMouse(1);
		game.waitTick();
	}

	private void type(String name, String text) {
		double[] cursor = game.computeOnClient(mc -> {
			GuiNamedTextField field = ((GuiWithTextBoxes)mc.gui.screen()).textFields.stream()
				.filter(f -> name.equals(f.aboveText) && f.isVisible()).findFirst().orElseThrow(() -> new AssertionError("no field " + name));
			field.setText("");
			double scale = mc.getWindow().getGuiScale();
			return new double[]{(field.getX() + 5) * scale, (field.getY() + 3) * scale};
		});
		game.getInput().setCursorPos(cursor[0], cursor[1]);
		game.getInput().pressMouse(1);
		game.getInput().typeChars(text);
		game.waitTick();
	}

	private void press() {
		game.getInput().holdKeyFor(BaseMod.key, 2);
		game.waitTicks(5);
	}

	private void look(BlockPos pos) {
		game.getInput().lookAt(pos);
		game.waitTicks(2);
	}

	private BlockState block(BlockPos pos) {
		return world.getServer().computeOnServer(server -> server.overworld().getBlockState(pos));
	}

	private List<Entity> entities() {
		return world.getServer().computeOnServer(server -> server.overworld().getEntitiesOfClass(Entity.class, AREA, entity -> !(entity instanceof Player)));
	}

	private void removeEntities() {
		world.getServer().runOnServer(server -> entitiesOf(server.overworld()).forEach(Entity::discard));
		game.waitTicks(2);
	}

	private static List<Entity> entitiesOf(net.minecraft.server.level.ServerLevel level) {
		List<Entity> entities = new ArrayList<>();
		level.getAllEntities().forEach(entity -> {
			if (!(entity instanceof Player)) {
				entities.add(entity);
			}
		});
		return entities;
	}

	private static void testData() {
		same("1.49", BaseMod.round(1.499, 2));
		same("0.000", BaseMod.round(0.0, 3));
		same("-0.24", BaseMod.round(-0.25, 2));
		same(Blocks.GRANITE.defaultBlockState(), LegacyData.block("1", 1));
		same(null, LegacyData.block("no_such_block", 0));
		BlockState slab = Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
		same(slab, LegacyData.block("oak_slab", LegacyData.metadata(slab)));
		check(LegacyData.item(351, 4).is(Items.LAPIS_LAZULI), "dye 4 is lapis lazuli");

		CompoundTag rider = new CompoundTag();
		rider.putString("id", "minecraft:zombie");
		CompoundTag middle = new CompoundTag();
		middle.putString("id", "minecraft:pig");
		CompoundTag vehicle = new CompoundTag();
		vehicle.putString("id", "minecraft:minecart");
		middle.put(EntityData.RIDING, vehicle);
		rider.put(EntityData.RIDING, middle);
		CompoundTag passengers = EntityData.toPassengers(rider);
		same("minecraft:minecart", passengers.getStringOr("id", ""));
		same(rider, EntityData.fromPassengers(passengers));
	}

	/** Every button for a new block, saved without changes. */
	private void testNewBlocks() {
		for (int id = 19; id <= 35; id++) {
			command("setblock 0 -60 4 air");
			look(FLOOR);
			press();
			check(screen() instanceof GuiPickAction, "the key opens the menu, not " + screen());
			if (id == 19) {
				picture("menu_block");
			}

			click(id);
			check(screen() instanceof GuiEditTileEntity, "button " + id + " opens " + screen());
			if (id == 27) {
				// The piston has to move something, else nothing is left after its movement.
				type("Block ID", "stone");
			}

			picture("block_" + id);
			boolean needsEntity = id == 19;
			if (!needsEntity) {
				click(0);
				game.waitTicks(3);
				same(null, screen());
				check(!block(TARGET).isAir(), "button " + id + " places a block");
			} else {
				game.runOnClient(mc -> mc.gui.setScreen(null));
			}
		}
	}

	private CompoundTag blockData() {
		return world.getServer().computeOnServer(server ->
			server.overworld().getBlockEntity(TARGET).saveWithoutMetadata(server.registryAccess()));
	}

	/** Blocks with values the menus of the game do not allow. */
	private void testUnusualBlocks() {
		command("setblock 0 -60 4 air");
		look(FLOOR);
		press();
		click(31);
		type("Primary Effect", "20");
		picture("beacon_wither");
		click(0);
		game.waitTicks(3);
		same("minecraft:wither", blockData().getStringOr("primary_effect", ""));

		command("setblock 0 -60 4 air");
		look(FLOOR);
		press();
		click(19);
		click(2);
		click(125);
		click(1);
		check(screen() instanceof GuiEditTileEntity, "the entity returns to the spawner, not to " + screen());
		type("Weight", "7");
		type("Spawn Range", "9");
		picture("spawner_creeper");
		click(0);
		game.waitTicks(3);
		CompoundTag spawner = blockData();
		CompoundTag potential = spawner.getListOrEmpty("SpawnPotentials").getCompoundOrEmpty(0);
		same(7, potential.getIntOr("weight", 0));
		same("minecraft:creeper", potential.getCompoundOrEmpty("data").getCompoundOrEmpty("entity").getStringOr("id", ""));
		same(9, (int)spawner.getShortOr("SpawnRange", (short)0));
		command("setblock 0 -60 4 air");
	}

	private void testEditedBlock() {
		command("setblock 0 -60 4 chest{Items:[{Slot:3b,id:\"minecraft:diamond\",count:5}]}");
		look(TARGET);
		press();
		click(12);
		picture("chest");
		click(0);
		game.waitTicks(3);
		same("minecraft:diamond", blockData().getListOrEmpty("Items").getCompoundOrEmpty(0).getStringOr("id", ""));
		command("setblock 0 -60 4 air");
	}

	/** Creates every entity with its standard values and looks at all of its tabs. */
	private void testAllEntities(int first, int last) {
		for (int id = first; id <= last; id++) {
			removeEntities();
			look(FLOOR);
			press();
			click(14);
			if (id > 127) {
				click(99);
			}

			if (id == 101 || id == 128) {
				picture("entity_types_" + id);
			}

			click(id);
			picture("entity_" + id + "_basics");
			for (int tab = 5; tab <= 7; tab++) {
				int button = tab;
				if (game.computeOnClient(mc -> ((GuiPickEntity)mc.gui.screen()).getButtonFromId(button).enabled)) {
					click(tab);
					picture("entity_" + id + "_tab" + tab);
				}
			}

			int current = id;
			spawned.clear();
			String name = game.computeOnClient(mc -> ((GuiPickEntity)mc.gui.screen()).getButtonFromId(0).displayString);
			click(1);
			if (screen() != null) {
				picture("entity_" + current + "_error");
				failures.add(name + " can't be saved");
				game.runOnClient(mc -> mc.gui.setScreen(null));
				continue;
			}

			game.waitTicks(2);
			if (spawned.isEmpty()) {
				failures.add(name + " is not in the world");
			}
		}

	}

	/** Creates an entity after the changes and returns its data on the server. */
	private CompoundTag created(int kind, Runnable changes) {
		removeEntities();
		look(FLOOR);
		press();
		click(14);
		if (kind > 127) {
			click(99);
		}

		click(kind);
		changes.run();
		click(1);
		check(screen() == null, "entity " + kind + " can't be saved");
		game.waitTicks(3);
		return world.getServer().computeOnServer(server -> {
			List<Entity> entities = entitiesOf(server.overworld());
			check(!entities.isEmpty(), "entity " + kind + " is not in the world");
			TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
			entities.getFirst().save(output);
			return output.buildResult();
		});
	}

	private void clickTimes(String label, int times) {
		for (int i = 0; i < times; i++) {
			String current = i == 0 ? label : null;
			int[] button = game.computeOnClient(mc -> {
				GuiPickEntity editor = (GuiPickEntity)mc.gui.screen();
				if (current != null) {
					cycled = editor.buttonList.stream().filter(b -> b.visible && b.displayString.equals(current)).findFirst()
						.orElseThrow(() -> new AssertionError("no button " + current));
				}

				double scale = mc.getWindow().getGuiScale();
				return new int[]{(int)((cycled.xPosition + cycled.width / 2) * scale), (int)((cycled.yPosition + cycled.height / 2) * scale)};
			});
			game.getInput().setCursorPos(button[0], button[1]);
			game.getInput().pressMouse(1);
			game.waitTick();
		}
	}

	/** Changes values in the tabs and looks for them in the world. */
	private void testValues() {
		command("time set midnight");
		CompoundTag creeper = created(125, () -> {
			click(5);
			type("Name", "Bob");
			type("Health", "11");
			clickTimes("Despawns", 1);
			click(6);
			clickTimes("Not Powered", 1);
			type("Fuse Length", "77");
			type("Explosion radius", "1");
		});
		same(77, (int)creeper.getShortOr("Fuse", (short)0));
		same(1, (int)creeper.getByteOr("ExplosionRadius", (byte)0));
		check(creeper.getBooleanOr("powered", false), "the creeper is powered");
		check(creeper.getBooleanOr("PersistenceRequired", false), "the creeper stays");
		same(11.0F, creeper.getFloatOr("Health", 0.0F));
		same("Bob", creeper.getStringOr("CustomName", ""));

		same("minecraft:wither_skeleton", created(126, () -> {
			click(6);
			clickTimes("Regular Skeleton", 1);
		}).getStringOr("id", ""));
		CompoundTag sheep = created(143, () -> {
			click(7);
			clickTimes("Not Sheared", 1);
			clickTimes("White", 4);
		});
		check(sheep.getBooleanOr("Sheared", false), "the sheep is sheared");
		same(4, (int)sheep.getByteOr("Color", (byte)0));
		CompoundTag cat = created(150, () -> {
			click(7);
			clickTimes("Ocelot Skin", 3);
		});
		same("minecraft:cat", cat.getStringOr("id", ""));
		same("minecraft:siamese", cat.getStringOr("variant", ""));
		CompoundTag horse = created(152, () -> {
			click(7);
			clickTimes("White", 2);
			clickTimes("None", 1);
			clickTimes("Not Tame", 1);
		});
		same(2 | 1 << 8, horse.getIntOr("Variant", 0));
		check(horse.getBooleanOr("Tame", false), "the horse is tame");
		CompoundTag mule = created(152, () -> {
			click(7);
			clickTimes("Regular", 2);
			clickTimes("No Chest", 1);
		});
		same("minecraft:mule", mule.getStringOr("id", ""));
		check(mule.getBooleanOr("ChestedHorse", false), "the mule has a chest");
		CompoundTag villager = created(153, () -> {
			click(6);
			clickTimes("Farmer", 3);
			picture("villager");
		});
		same("minecraft:armorer", villager.getCompoundOrEmpty("VillagerData").getStringOr("profession", ""));
		CompoundTag enderman = created(133, () -> {
			click(6);
			type("Carried Block ID", "35");
			type("Carried Block Metadata", "14");
		});
		same("minecraft:red_wool", blockName(enderman, "carriedBlockState"));
		CompoundTag cart = created(119, () -> {
			click(5);
			clickTimes("Doesn't Contain Block", 1);
			type("Block ID", "gold_block");
			type("Offset", "9");
		});
		same("minecraft:gold_block", blockName(cart, "DisplayState"));
		same(9, cart.getIntOr("DisplayOffset", 0));
		same(3, created(130, () -> {
			click(6);
			type("Slime Size", "3");
		}).getIntOr("Size", 0));
		CompoundTag pigman = created(132, () -> {
			click(6);
			type("Anger Level", "400");
		});
		check(pigman.getLongOr("anger_end_time", -1) > 0, "the pigman is angry");
		same("minecraft:golden_sword", pigman.getCompoundOrEmpty("equipment").getCompoundOrEmpty("mainhand").getStringOr("id", ""));
		command("time set noon");
	}

	private static String blockName(CompoundTag tags, String tag) {
		return tags.read(tag, BlockState.CODEC).map(state -> BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()).orElse("");
	}

	/** The screens for lists inside of the entity data. */
	private void testLists() {
		command("time set midnight");
		CompoundTag zombie = created(129, () -> {
			click(5);
			click(39);
			click(7201);
			picture("potion_added");
			click(7200);
			click(36);
			picture("attributes");
			click(0);
		});
		same("minecraft:speed", zombie.getListOrEmpty("active_effects").getCompoundOrEmpty(0).getStringOr("id", ""));

		CompoundTag villager = created(153, () -> {
			click(6);
			click(34);
			click(1);
			picture("trades");
			click(0);
		});
		same(1, villager.getCompoundOrEmpty("Offers").getListOrEmpty("Recipes").size());
		CompoundTag rocket = created(117, () -> {
			click(5);
			type("Age To Explode", "2000");
			click(35);
			click(7201);
			picture("firework");
			click(7200);
		});
		check(("" + rocket.get("FireworksItem")).contains("small_ball"), "the rocket has an explosion: " + rocket);
		CompoundTag spawnerCart = created(124, () -> {
			click(6);
			click(33);
			picture("spawner_cart");
			click(1);
			check(screen() instanceof GuiPickEntity, "the spawner returns to the entity, not to " + screen());
		});
		same("minecraft:spawner_minecart", spawnerCart.getStringOr("id", ""));
		command("time set noon");
	}

	private void testEditedEntity() {
		// The sun would burn the zombie.
		command("time set midnight");
		command("summon pig 0 -60 4 {NoAI:1b,Passengers:[{id:\"minecraft:zombie\",NoAI:1b,Health:7f}]}");
		game.waitTicks(5);
		look(TARGET);
		press();
		check(screen() instanceof GuiPickAction, "the key opens the menu, not " + screen());
		picture("menu_entity");
		click(10);
		click(4);
		picture("riding");
		click(5);
		picture("edited_zombie");
		click(39);
		picture("potion_effects");
		game.runOnClient(mc -> mc.gui.screen().onClose());
		game.runOnClient(mc -> mc.gui.setScreen(null));
		press();
		click(10);
		click(5);
		type("Health", "12.5");
		click(1);
		game.waitTicks(5);
		List<Entity> entities = entities();
		same(2, entities.size());
		Entity zombie = entities.stream().filter(entity -> entity.getType() == EntityTypes.ZOMBIE).findFirst().orElseThrow();
		same(12.5F, ((LivingEntity)zombie).getHealth());
		same(EntityTypes.PIG, zombie.getVehicle().getType());
		removeEntities();
	}

	private void testInventory() {
		command("gamemode survival @a");
		command("item replace entity @a hotbar.0 with diamond_sword 1");
		game.waitTicks(3);
		game.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
		game.waitTicks(3);
		// The first slot of the hotbar, the window of the inventory is 176x166.
		double[] slot = game.computeOnClient(mc -> {
			double scale = mc.getWindow().getGuiScale();
			return new double[]{((mc.gui.screen().width - 176) / 2 + 16) * scale, ((mc.gui.screen().height - 166) / 2 + 150) * scale};
		});
		game.getInput().setCursorPos(slot[0], slot[1]);
		game.waitTicks(2);
		press();
		check(screen() instanceof GuiModifySlot, "the key opens the item editor, not " + screen());
		picture("item");
		type("Item Name:", "Excalibur");
		type("Count:", "3");
		click(5992);
		type("Enchant Level", "255");
		click(7201);
		picture("enchantments");
		click(7200);
		click(5984);
		picture("item_attributes");
		click(0);
		picture("item_edited");
		click(5999);
		check(screen() instanceof InventoryScreen, "the inventory is open again, not " + screen());
		game.waitTicks(3);
		ItemStack stack = world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory().getItem(0).copy());
		check(stack.is(Items.DIAMOND_SWORD), "the sword is still a sword: " + stack);
		same(3, stack.getCount());
		same("Excalibur", stack.getHoverName().getString());
		same(255, stack.getEnchantments().entrySet().iterator().next().getIntValue());
		game.runOnClient(mc -> mc.gui.setScreen(null));
		command("gamemode creative @a");
	}

	private void testFavorites() {
		game.runOnClient(mc -> GuiScreen.show(new GuiPickEntity(null, null, entity -> { })));
		game.waitTick();
		click(125);
		click(-1);
		int before = game.computeOnClient(mc -> GuiPickEntity.favoritePages.getFirst().size());
		click(42);
		picture("favorites");
		int stored = game.computeOnClient(mc -> GuiPickEntity.favoritePages.getFirst().size());
		same(before + 1, stored);
		click(2);
	}

	private void testDebugMode() {
		look(FLOOR);
		press();
		game.getInput().typeChars("qwertyuiopasdfghjklpoiuytrewqzxcvbnm");
		game.waitTick();
		check(BaseMod.debugMode, "the secret code starts the debug mode");
		game.runOnClient(mc -> mc.gui.setScreen(null));
		press();
		picture("menu_debug");
		click(15);
		picture("pick_block");
		game.runOnClient(mc -> mc.gui.setScreen(null));
		press();
		game.getInput().typeChars("thereisnourflevel");
		picture("urf");
		game.runOnClient(mc -> {
			BaseMod.debugMode = false;
			mc.gui.setScreen(null);
		});
	}
}
