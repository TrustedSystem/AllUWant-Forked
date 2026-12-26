package person.mister.auw;

import static person.mister.auw.Draw.*;

import com.mojang.serialization.DynamicOps;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

public class GuiEditVillagerTrades extends GuiWithTextBoxes {
	private final Screen parent;
	private final Consumer<List<MerchantOffer>> save;
	private final List<MerchantOffer> recipeList;
	private final ItemStack[] stacks = {new ItemStack(Items.STONE), ItemStack.EMPTY, new ItemStack(Items.STONE)};
	private GuiScrollBox recipes;
	private GuiNamedTextField uses;
	private GuiNamedTextField maxUses;
	private String usesText = "0";
	private String maxUsesText = "7";
	private int selected = -1;
	private int formatError = 0;
	private int addX;
	private int addY;
	private int mouseX;
	private int mouseY;

	public GuiEditVillagerTrades(List<MerchantOffer> recipes, Screen parent, Consumer<List<MerchantOffer>> save) {
		this.recipeList = new ArrayList<>(recipes);
		this.parent = parent;
		this.save = save;
	}

	@Override
	public void initGui() {
		super.initGui();
		addX = width / 2 - 160;
		addY = height / 2 - 120;
		buttonList.add(new GuiButton(0, width / 2 - 50, height - addY - 20, 100, 20, "Save"));
		buttonList.add(new GuiButton(1, addX + 185, addY + 5, 30, 20, "Add"));
		buttonList.add(new GuiButton(2, addX + 220, addY + 5, 50, 20, "Remove"));
		buttonList.add(new GuiButton(3, addX + 275, addY + 5, 40, 20, selected > -1 ? "Done" : "Edit"));
		recipes = new GuiScrollBox(addX + 5, addY + 5, 175, 200, recipeList.size(), 150, 20) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				MerchantOffer recipe = recipeList.get(index);
				int left = xPosition + xOffset;
				int top = yPosition + yOffset;
				drawStack(recipe.getItemCostA().itemStack(), left + 5, top + 2, mouseX, mouseY, true, false);
				drawString("+", left + 25, top + 6, 16777215);
				ItemStack second = recipe.getItemCostB().map(ItemCost::itemStack).orElse(ItemStack.EMPTY);
				drawStack(second, left + 35, top + 2, mouseX, mouseY, true, false);
				drawString("-->", left + 55, top + 6, 16777215);
				drawStack(recipe.getResult(), left + 75, top + 2, mouseX, mouseY, true, false);
				drawString(recipe.getUses() + "/" + recipe.getMaxUses() + " Uses", left + 100, top + 6, 16777215);
			}

			@Override
			public void moveElement(int from, int to) {
				recipeList.add(to, recipeList.remove(from));
			}
		};
		recipes.selected = Math.max(selected, 0);
		uses = new GuiNamedTextField(addX + 200, addY + 85, 50, 10, "Uses");
		maxUses = new GuiNamedTextField(addX + 255, addY + 85, 50, 10, "Max Uses");
		uses.setText(usesText);
		maxUses.setText(maxUsesText);
		textFields.add(uses);
		textFields.add(maxUses);
		updateButtons();
	}

	private void updateButtons() {
		getButtonFromId(2).enabled = getButtonFromId(3).enabled = !recipeList.isEmpty();
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		super.actionPerformed(button);
		if (button.id == 0) {
			save.accept(recipeList);
			show(parent);
		} else if (button.id == 1) {
			try {
				CompoundTag tags = new CompoundTag();
				tags.putInt("xp", 1);
				recipeList.add(getRecipe(tags));
				recipes.add();
				formatError = 0;
			} catch (IllegalArgumentException | IllegalStateException e) {
				formatError = 1;
			}
		} else if (button.id == 2) {
			recipeList.remove(recipes.selected);
			recipes.remove();
			if (recipeList.isEmpty()) {
				selected = -1;
				getButtonFromId(3).displayString = "Edit";
			}
		} else if (button.id == 3) {
			MerchantOffer recipe = recipeList.get(recipes.selected);
			if (button.displayString.equals("Edit")) {
				stacks[0] = recipe.getItemCostA().itemStack().copy();
				stacks[1] = recipe.getItemCostB().map(cost -> cost.itemStack().copy()).orElse(ItemStack.EMPTY);
				stacks[2] = recipe.getResult().copy();
				uses.setText("" + recipe.getUses());
				maxUses.setText("" + recipe.getMaxUses());
				button.displayString = "Done";
				selected = recipes.selected;
			} else {
				try {
					Tag tags = MerchantOffer.CODEC.encodeStart(ops(), recipe).getOrThrow();
					recipeList.set(recipes.selected, getRecipe((CompoundTag)tags));
					button.displayString = "Edit";
					selected = -1;
					formatError = 0;
				} catch (IllegalArgumentException | IllegalStateException e) {
					formatError = 1;
				}
			}
		}

		updateButtons();
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		mouseX = x;
		mouseY = y;
		if (BaseMod.debugMode) {
			drawRect(addX, addY, width - addX, height - addY, -2005401788);
		}

		super.drawScreen(x, y, partial);
		recipes.draw(x, y);
		recipes.update(x, y);
		drawString("+", addX + 220, addY + 55, 16777215);
		drawString("-->", addX + 250, addY + 55, 16777215);
		int[] slotX = {200, 230, 270};
		for (int i = 0; i < stacks.length; i++) {
			if (drawEditableStack(stacks[i], addX + slotX[i], addY + 50, x, y, true)) {
				int index = i;
				usesText = uses.getText();
				maxUsesText = maxUses.getText();
				show(new GuiModifySlot(this, stacks[i], stack -> stacks[index] = stack));
			}
		}

		if (formatError > 0) {
			drawCenteredString("One of the numbers is formated wrong.", width / 2, height - 30, 16755370);
		}
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		super.mouseClicked(x, y, button);
		recipes.mouseClick(x, y);
	}

	private DynamicOps<Tag> ops() {
		return mc.level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
	}

	/** Puts what was entered into the tags of a trade, throws if something is wrong or a required item is missing. */
	private MerchantOffer getRecipe(CompoundTag tags) {
		tags.store("buy", ItemCost.CODEC, ops(), cost(stacks[0]));
		tags.remove("buyB");
		if (!stacks[1].isEmpty()) {
			tags.store("buyB", ItemCost.CODEC, ops(), cost(stacks[1]));
		}

		tags.store("sell", ItemStack.CODEC, ops(), stacks[2]);
		tags.putInt("uses", Integer.parseInt(uses.getText()));
		tags.putInt("maxUses", Integer.parseInt(maxUses.getText()));
		return MerchantOffer.CODEC.parse(ops(), tags).getOrThrow();
	}

	private static ItemCost cost(ItemStack stack) {
		DataComponentType<?>[] changed = stack.getComponentsPatch().split().added().keySet().toArray(DataComponentType[]::new);
		return new ItemCost(stack.typeHolder(), stack.getCount(), DataComponentExactPredicate.someOf(stack.getComponents(), changed));
	}
}
