package com.configurabledaysnights.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.client.gui.screens.options.WorldOptionsScreen;
//?} elif >=1.20.5 {
/*import net.minecraft.client.gui.screens.options.OptionsScreen;
*///?} else {
/*import net.minecraft.client.gui.screens.OptionsScreen;
*///?}

/** The "Day and Night Length..." button on World Options (Minecraft 26.2) or Options (older versions), and where it goes. */
public final class LengthButton {
	private static final Component LABEL = Component.literal("Day and Night Length...");
	/**
	 * Centered and as wide as Done, so it doesn't line up with either column. Soft Foliage puts its own
	 * button next to the lowest left-column button at least 100 wide, and must not mistake ours for one.
	 */
	private static final int ROW_WIDTH = 200;
	private static final int CORNER_WIDTH = 98;
	private static final int BUTTON_HEIGHT = 20;
	private static final int GAP = 4;
	/** Height of the title line at the top and of the bar with Done at the bottom. */
	private static final int BAR_HEIGHT = 33;

	private LengthButton() {
	}

	public static boolean belongsOn(Screen screen) {
		//? if >=26.1 {
		return screen instanceof WorldOptionsScreen;
		//?} else {
		/*return screen instanceof OptionsScreen;
		*///?}
	}

	/** On someone else's server the local config file does nothing, so only the world's owner gets the button. */
	public static boolean isWorldOwner(Minecraft minecraft) {
		IntegratedServer server = minecraft.getSingleplayerServer();
		//? if >=26.1 {
		return server != null && minecraft.player != null && server.isSingleplayerOwner(minecraft.player.nameAndId());
		//?} else {
		/*return server != null && minecraft.player != null && server.isSingleplayerOwner(minecraft.player.getGameProfile());
		*///?}
	}

	public static Button create(Screen parent) {
		return Button.builder(LABEL, button -> DayNightSettingsScreen.show(new DayNightSettingsScreen(parent))).build();
	}

	/** Puts the button in its own row, or in the nearest free spot if that row doesn't fit. */
	public static void place(Button button, Screen screen) {
		int footerTop = screen.height - BAR_HEIGHT;
		int contentBottom = BAR_HEIGHT;
		int topRowBottom = footerTop;
		List<ScreenRectangle> taken = new ArrayList<>();
		for (GuiEventListener listener : screen.children()) {
			if (listener == button || listener instanceof AbstractWidget widget && !widget.visible) {
				continue;
			}
			ScreenRectangle area = listener.getRectangle();
			if (area.width() <= 0 || area.height() <= 0) {
				continue;
			}
			taken.add(area);
			topRowBottom = Math.min(topRowBottom, area.bottom());
			if (area.top() < footerTop) {
				contentBottom = Math.max(contentBottom, area.bottom());
			}
		}

		List<Integer> rows = new ArrayList<>();
		int lastRow = footerTop - BUTTON_HEIGHT;
		//? if >=1.20.5 {
		// Under the other buttons, then work up in case there is a gap between them.
		for (int y = Math.min(contentBottom + GAP, lastRow); y >= BAR_HEIGHT; y--) {
			rows.add(y);
		}
		//?} else {
		/*// Done comes right after the other buttons here, so use the gap under the top row, then work down.
		for (int y = topRowBottom + GAP; y <= lastRow; y++) {
			rows.add(y);
		}
		*///?}
		ScreenRectangle spot = findSpot(taken, rows, footerTop, screen.width);
		button.setX(spot.left());
		button.setY(spot.top());
		button.setWidth(spot.width());
	}

	private static ScreenRectangle findSpot(List<ScreenRectangle> taken, List<Integer> rows, int footerTop, int width) {
		int left = (width - ROW_WIDTH) / 2;
		for (int y : rows) {
			if (isFree(new ScreenRectangle(left, y - GAP + 1, ROW_WIDTH, BUTTON_HEIGHT + 2 * (GAP - 1)), taken)) {
				return new ScreenRectangle(left, y, ROW_WIDTH, BUTTON_HEIGHT);
			}
		}
		// The middle is full: use a corner beside the title or beside Done.
		int right = width - CORNER_WIDTH - GAP;
		int barOffset = (BAR_HEIGHT - BUTTON_HEIGHT) / 2;
		ScreenRectangle topLeft = new ScreenRectangle(GAP, barOffset, CORNER_WIDTH, BUTTON_HEIGHT);
		for (ScreenRectangle corner : List.of(
			topLeft,
			new ScreenRectangle(right, barOffset, CORNER_WIDTH, BUTTON_HEIGHT),
			new ScreenRectangle(GAP, footerTop + barOffset, CORNER_WIDTH, BUTTON_HEIGHT),
			new ScreenRectangle(right, footerTop + barOffset, CORNER_WIDTH, BUTTON_HEIGHT)
		)) {
			if (isFree(corner, taken)) {
				return corner;
			}
		}
		return topLeft;
	}

	private static boolean isFree(ScreenRectangle spot, List<ScreenRectangle> taken) {
		return taken.stream().noneMatch(other -> spot.left() < other.right() && spot.right() > other.left()
			&& spot.top() < other.bottom() && spot.bottom() > other.top());
	}
}
