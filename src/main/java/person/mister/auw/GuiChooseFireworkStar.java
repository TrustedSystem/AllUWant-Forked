package person.mister.auw;

import static person.mister.auw.Draw.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.FireworkExplosion;

public class GuiChooseFireworkStar extends GuiFireworkColors {
	private final Screen parent;
	private final Consumer<FireworkExplosion> save;

	/** @param save gets null when there are no colors, then the star has no explosion */
	public GuiChooseFireworkStar(FireworkExplosion explosion, Screen parent, Consumer<FireworkExplosion> save) {
		this.parent = parent;
		this.save = save;
		if (explosion != null) {
			setExplosion(explosion);
		}
	}

	@Override
	public void initGui() {
		super.initGui();
		addExplosionButtons(21, 60, 42, 55);
		updateButtons();
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (button.id == 7200) {
			save.accept(colors.isEmpty() ? null : getExplosion());
			show(parent);
			return;
		}

		super.actionPerformed(button);
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		super.mouseClicked(x, y, button);
		checkColor();
	}

	@Override
	protected void keyTyped(char character, int key) {
		super.keyTyped(character, key);
		checkColor();
	}

	private void checkColor() {
		try {
			Integer.parseInt(color.getText(), 16);
			formatError = false;
		} catch (NumberFormatException e) {
			formatError = true;
		}
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		super.drawScreen(x, y, partial);
		if (colors.isEmpty()) {
			drawString("No Explosion", addX + 222, addY + 5, 16777215);
			return;
		}

		List<String> lines = new ArrayList<>();
		getExplosion().addToTooltip(Item.TooltipContext.EMPTY, line -> lines.add(line.getString()), TooltipFlag.NORMAL, DataComponentMap.EMPTY);
		drawString(lines.getFirst(), addX + 222, addY + 5, 16777215);
		List<String> strings = new ArrayList<>();
		lines.forEach(line -> strings.addAll(List.of(line.split(", "))));
		for (int i = 1; i < strings.size(); i++) {
			drawString(strings.get(i) + ",", addX + 230, addY + 16 + i * 10, 16777215);
		}
	}
}
