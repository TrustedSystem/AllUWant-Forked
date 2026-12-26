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
import net.minecraft.world.item.component.Fireworks;

public class GuiChooseFireworks extends GuiFireworkColors {
	private final Screen parent;
	private final Consumer<List<FireworkExplosion>> save;
	private final List<FireworkExplosion> explosions;
	private GuiScrollBox explosionsBox;
	private boolean editing;

	public GuiChooseFireworks(List<FireworkExplosion> explosions, Screen parent, Consumer<List<FireworkExplosion>> save) {
		this.explosions = new ArrayList<>(explosions);
		this.parent = parent;
		this.save = save;
		colors.add(RED);
	}

	@Override
	public void initGui() {
		super.initGui();
		explosionsBox = new GuiScrollBox(addX + 210, addY + 54, 110, 160, explosions.size(), 85, 25) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				List<String> lines = new ArrayList<>();
				explosions.get(index)
					.addToTooltip(Item.TooltipContext.EMPTY, line -> lines.add(line.getString()), TooltipFlag.NORMAL, DataComponentMap.EMPTY);
				drawString(lines.getFirst(), xPosition + xOffset + 2, yPosition + yOffset + 2, 16777215);
				String rest = String.join(" ", lines.subList(1, lines.size()));
				drawString(rest, xPosition + xOffset + 10, yPosition + yOffset + 13, 16777215);
			}

			@Override
			public void moveElement(int from, int to) {
				explosions.add(to, explosions.remove(from));
			}
		};
		explosionsBox.selected = 0;
		addExplosionButtons(42, 55, 21, 60);
		buttonList.add(new GuiButton(7201, addX + 225, addY, 78, 20, "Add Explosion"));
		buttonList.add(new GuiButton(7202, addX + 225, addY + 21, 93, 20, "Remove Explosion"));
		buttonList.add(new GuiButton(7206, addX + 175, addY + 70, 30, 20, ""));
		updateButtons();
	}

	@Override
	protected void updateButtons() {
		super.updateButtons();
		editing &= !explosions.isEmpty();
		getButtonFromId(7201).enabled = !colors.isEmpty();
		getButtonFromId(7202).enabled = !explosions.isEmpty();
		getButtonFromId(7206).enabled = !explosions.isEmpty() && !(editing && colors.isEmpty());
		getButtonFromId(7206).displayString = editing ? "Done" : "Edit";
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (button.id == 7200) {
			save.accept(explosions);
			show(parent);
			return;
		} else if (button.id == 7201) {
			formatError = explosions.size() >= Fireworks.MAX_EXPLOSIONS;
			if (!formatError) {
				explosions.add(getExplosion());
				explosionsBox.add();
			}
		} else if (button.id == 7202) {
			explosions.remove(explosionsBox.selected);
			explosionsBox.remove();
		} else if (button.id == 7206) {
			if (editing) {
				explosions.set(explosionsBox.selected, getExplosion());
			} else {
				setExplosion(explosions.get(explosionsBox.selected));
			}

			editing = !editing;
		}

		super.actionPerformed(button);
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		super.mouseClicked(x, y, button);
		explosionsBox.mouseClick(x, y);
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		drawCenteredString("Explosions", 265 + addX, 42 + addY, 16777215);
		super.drawScreen(x, y, partial);
		explosionsBox.draw(x, y);
		explosionsBox.update(x, y);
	}
}
