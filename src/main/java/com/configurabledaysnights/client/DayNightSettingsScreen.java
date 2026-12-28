package com.configurabledaysnights.client;

import com.configurabledaysnights.ConfigurableDaysNights;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
//?} else {
/*import com.mojang.blaze3d.platform.InputConstants;
*///?}
//? if <1.20.5 {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.layouts.LayoutSettings;
*///?}

/**
 * Opens from the pause menu, under World Options (Minecraft 26) or Options (older versions).
 * On Forge and NeoForge also from Mods > Configurable Days and Nights > Config.
 *
 * It edits the config file on the player's own computer, so it works with commands turned off.
 * It writes the same config file as /daylength.
 */
public class DayNightSettingsScreen extends Screen {
	private static final Component TITLE = Component.literal("Day and Night Length");
	private static final Component PRESET = Component.literal("Preset");
	private static final Component NOTE = Component.literal("Applies to all your singleplayer worlds and saves to config/configurabledaysnights.json. Commands don't need to be on.");
	private static final String CUSTOM = "custom";

	/** Slider stops, in minutes. 0 means "never ends". The current value is added if it is not one of these. */
	private static final double[] STEPS = {
		0, 1, 2, 3, 4, 5, 6, 8, 10, 12, 15, 20, 25, 30, 40, 50, 60, 75, 90, 120, 150, 180, 240, 300, 360, 480, 600, 720, 1440
	};

	private final Screen parent;
	//? if >=1.20.5 {
	private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
	//?} else {
	/*// A shorter header than the default 36, or the note runs into the buttons in a small window.
	private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this, 24, 33);
	*///?}
	private String preset = ConfigurableDaysNights.preset();
	private double dayMinutes = ConfigurableDaysNights.dayMinutes();
	private double nightMinutes = ConfigurableDaysNights.nightMinutes();
	private CycleButton<String> presetButton;
	private MinutesSlider daySlider;
	private MinutesSlider nightSlider;
	private MultiLineTextWidget realTimeNote;
	private EditBox latitudeBox;
	private EditBox longitudeBox;
	private Button doneButton;
	/** True while a preset moves the sliders, so that move doesn't switch the preset to custom. */
	private boolean applyingPreset;

	public DayNightSettingsScreen(Screen parent) {
		super(TITLE);
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.layout.addToHeader(new StringWidget(TITLE, this.font));
		GridLayout grid = new GridLayout().rowSpacing(8);
		//? if >=1.20.5 {
		this.layout.addToContents(grid);
		//?} else {
		/*this.layout.addToContents(grid, LayoutSettings.defaults().align(0.5F, 0.5F));
		*///?}
		GridLayout.RowHelper content = grid.createRowHelper(1);
		content.defaultCellSetting().alignHorizontallyCenter();

		//? if >=1.21.11 {
		CycleButton.Builder<String> presets = CycleButton.builder(DayNightSettingsScreen::presetName, this.preset);
		//?} else {
		/*CycleButton.Builder<String> presets = CycleButton.<String>builder(DayNightSettingsScreen::presetName).withInitialValue(this.preset);
		*///?}
		this.presetButton = content.addChild(presets
			.withValues(List.copyOf(ConfigurableDaysNights.PRESETS.keySet()))
			.create(0, 0, 210, 20, PRESET, (button, value) -> this.selectPreset(value)));
		this.daySlider = content.addChild(new MinutesSlider("Day", this.dayMinutes, value -> {
			this.dayMinutes = value;
			this.switchToCustom();
		}));
		this.nightSlider = content.addChild(new MinutesSlider("Night", this.nightMinutes, value -> {
			this.nightMinutes = value;
			this.switchToCustom();
		}));
		GridLayout.RowHelper location = content.addChild(new GridLayout().columnSpacing(10)).createRowHelper(2);
		this.latitudeBox = location.addChild(this.coordinateBox("Latitude", ConfigurableDaysNights.latitude()));
		this.longitudeBox = location.addChild(this.coordinateBox("Longitude", ConfigurableDaysNights.longitude()));
		this.realTimeNote = content.addChild(new MultiLineTextWidget(realTimeNote(), this.font).setMaxWidth(300).setCentered(true));
		content.addChild(new MultiLineTextWidget(NOTE, this.font).setMaxWidth(300).setCentered(true));

		GridLayout.RowHelper footer = this.layout.addToFooter(new GridLayout().columnSpacing(8)).createRowHelper(2);
		this.doneButton = footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> {
			this.save();
			this.onClose();
		}).build());
		this.showRealTime();
		footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose()).build());

		this.layout.visitWidgets(this::addRenderableWidget);
		this.repositionElements();
	}

	@Override
	protected void repositionElements() {
		this.layout.arrangeElements();
	}

	@Override
	public void onClose() {
		show(this.parent);
	}

	public static void show(Screen screen) {
		//? if >=26.2 {
		Minecraft.getInstance().gui.setScreen(screen);
		//?} else {
		/*Minecraft.getInstance().setScreen(screen);
		*///?}
	}

	//? if <1.20.5 {
	/*@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
	}
	*///?}

	private void selectPreset(String name) {
		this.preset = name;
		this.showRealTime();
		double[] values = ConfigurableDaysNights.PRESETS.get(name);
		if (values == null) {
			return; // custom keeps whatever the sliders show, real_time ignores them
		}
		this.applyingPreset = true;
		this.daySlider.setMinutes(values[0]);
		this.nightSlider.setMinutes(values[1]);
		this.applyingPreset = false;
	}

	/** Real time sets both lengths from the sun, so the sliders lock and the location boxes show instead. */
	private void showRealTime() {
		boolean realTime = ConfigurableDaysNights.REAL_TIME.equals(this.preset);
		this.daySlider.setFollowsClock(realTime);
		this.nightSlider.setFollowsClock(realTime);
		setVisible(this.realTimeNote, realTime);
		setVisible(this.latitudeBox, realTime);
		setVisible(this.longitudeBox, realTime);
		this.checkLocation();
	}

	private static void setVisible(AbstractWidget widget, boolean visible) {
		//? if >=26.4 {
		/*widget.setVisible(visible);
		*///?} else {
		widget.visible = visible;
		//?}
	}

	private EditBox coordinateBox(String name, double value) {
		EditBox box = new EditBox(this.font, 0, 0, 100, 20, Component.literal(name));
		box.setMaxLength(12);
		box.setHint(Component.literal(name));
		if (!Double.isNaN(value)) {
			box.setValue(ConfigurableDaysNights.format(value));
		}
		box.setResponder(text -> this.checkLocation());
		return box;
	}

	/** Done only works when both boxes are blank or both hold a real latitude and longitude. */
	private void checkLocation() {
		if (this.doneButton != null) {
			this.doneButton.active = !ConfigurableDaysNights.REAL_TIME.equals(this.preset) || this.typedLocation() != null;
		}
	}

	/** {latitude, longitude} from the boxes, NaN for both when blank (use the time zone), or null if they aren't valid. */
	private double[] typedLocation() {
		String lat = this.latitudeBox.getValue().trim().replace(',', '.');
		String lon = this.longitudeBox.getValue().trim().replace(',', '.');
		if (lat.isEmpty() && lon.isEmpty()) {
			return new double[] {Double.NaN, Double.NaN};
		}
		try {
			double latitude = Double.parseDouble(lat);
			double longitude = Double.parseDouble(lon);
			if (Math.abs(latitude) <= 90 && Math.abs(longitude) <= 180) {
				return new double[] {latitude, longitude};
			}
		} catch (NumberFormatException e) {
			// Not a number yet: fall through.
		}
		return null;
	}

	private static Component realTimeNote() {
		String guess = ConfigurableDaysNights.locationFromTimeZone()
			? " Blank uses your time zone's city (" + ConfigurableDaysNights.coordinates() + ")."
			: " Blank uses your time zone's city.";
		return Component.literal("Sunrise and sunset follow the real sun where you are." + guess
			+ " For exact times, enter your latitude and longitude. South and west are negative.");
	}

	private void switchToCustom() {
		if (!this.applyingPreset && !CUSTOM.equals(this.preset)) {
			this.preset = CUSTOM;
			this.presetButton.setValue(CUSTOM);
		}
	}

	private void save() {
		String newPreset = this.preset;
		double newDay = this.dayMinutes;
		double newNight = this.nightMinutes;
		double[] location = ConfigurableDaysNights.REAL_TIME.equals(newPreset) ? this.typedLocation() : null;
		Runnable write = () -> {
			try {
				if (location != null) {
					ConfigurableDaysNights.saveLocation(newPreset, location[0], location[1]);
				} else {
					ConfigurableDaysNights.save(newPreset, newDay, newNight);
				}
			} catch (IOException e) {
				ConfigurableDaysNights.LOGGER.warn("Configurable Days and Nights: could not write {}: {}", ConfigurableDaysNights.configPath(), e.toString());
			}
		};
		// The clock runs on the integrated server's thread, so apply the change there.
		IntegratedServer server = this.minecraft.getSingleplayerServer();
		if (server != null) {
			server.execute(write);
		} else {
			write.run();
		}
	}

	/**
	 * Plain English text instead of a lang file: without Fabric API, Minecraft doesn't load a mod's
	 * assets, so translation keys would show up raw. The mod stays free of Fabric API on purpose.
	 */
	private static Component presetName(String preset) {
		return Component.literal(switch (preset) {
			case "vanilla" -> "Vanilla (10 / 10)";
			case "longer_days" -> "Longer Days (40 / 10)";
			case "long_both" -> "Long Both (40 / 40)";
			case "short_nights" -> "Short Nights (20 / 5)";
			case "long_nights" -> "Long Nights (10 / 40)";
			case "endless_day" -> "Endless Day";
			case "endless_night" -> "Endless Night";
			case "real_time" -> "Real Time";
			case CUSTOM -> "Custom";
			default -> preset;
		});
	}

	static String describe(double minutes) {
		if (minutes == 0) {
			return "Never ends";
		}
		if (minutes >= 60 && minutes % 60 == 0) {
			long hours = (long) (minutes / 60);
			return hours == 1 ? "1 hour" : hours + " hours";
		}
		return ConfigurableDaysNights.format(minutes) + " min";
	}

	/** A slider that snaps to the STEPS list. */
	private static final class MinutesSlider extends AbstractSliderButton {
		private final String label;
		private final double[] steps;
		private final DoubleConsumer onChange;
		private double lastMinutes;
		private boolean followsClock;

		MinutesSlider(String label, double minutes, DoubleConsumer onChange) {
			super(0, 0, 210, 20, Component.empty(), 0);
			this.label = label;
			this.steps = stepsWith(minutes);
			this.onChange = onChange;
			this.value = positionOf(indexOf(minutes));
			this.lastMinutes = this.minutes();
			this.updateMessage();
		}

		private static double[] stepsWith(double minutes) {
			List<Double> list = new ArrayList<>();
			for (double step : STEPS) {
				list.add(step);
			}
			if (!list.contains(minutes)) {
				list.add(minutes);
				list.sort(Double::compare);
			}
			return list.stream().mapToDouble(Double::doubleValue).toArray();
		}

		private int indexOf(double minutes) {
			int best = 0;
			for (int i = 0; i < this.steps.length; i++) {
				if (Math.abs(this.steps[i] - minutes) < Math.abs(this.steps[best] - minutes)) {
					best = i;
				}
			}
			return best;
		}

		private int index() {
			return (int) Math.round(this.value * (this.steps.length - 1));
		}

		private double positionOf(int index) {
			return (double) index / (this.steps.length - 1);
		}

		double minutes() {
			return this.steps[this.index()];
		}

		/** Locks the slider while the real_time preset is on. */
		void setFollowsClock(boolean followsClock) {
			this.followsClock = followsClock;
			this.active = !followsClock;
			this.updateMessage();
		}

		/** Moves the slider without the player touching it (used by presets). */
		void setMinutes(double minutes) {
			this.moveTo(indexOf(minutes));
		}

		private void moveTo(int index) {
			this.value = positionOf(Math.max(0, Math.min(index, this.steps.length - 1)));
			this.applyValue();
			this.updateMessage();
		}

		// One arrow press moves one stop, instead of one pixel. The slider only takes the key while it can be changed.
		//? if >=1.21.9 {
		@Override
		public boolean keyPressed(KeyEvent event) {
			int before = this.index();
			boolean used = super.keyPressed(event);
			if (used && (event.isLeft() || event.isRight())) {
				this.moveTo(before + (event.isLeft() ? -1 : 1));
			}
			return used;
		}
		//?} else {
		/*@Override
		public boolean keyPressed(int key, int scanCode, int modifiers) {
			int before = this.index();
			boolean used = super.keyPressed(key, scanCode, modifiers);
			boolean left = key == InputConstants.KEY_LEFT;
			if (used && (left || key == InputConstants.KEY_RIGHT)) {
				this.moveTo(before + (left ? -1 : 1));
			}
			return used;
		}
		*///?}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.literal(this.label + ": " + (this.followsClock ? "Follows the sun" : describe(this.minutes()))));
		}

		@Override
		protected void applyValue() {
			// Dragging inside one stop changes the position but not the minutes: ignore that.
			double minutes = this.minutes();
			if (minutes != this.lastMinutes) {
				this.lastMinutes = minutes;
				this.onChange.accept(minutes);
			}
		}
	}
}
