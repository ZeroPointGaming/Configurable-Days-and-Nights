package com.configurabledaysnights.client;

import com.configurabledaysnights.ConfigurableDaysNights;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Pause menu > Options > Day and Night Length, or Mods > Configurable Days and Nights > Config.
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
	private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
	private String preset = ConfigurableDaysNights.preset();
	private double dayMinutes = ConfigurableDaysNights.dayMinutes();
	private double nightMinutes = ConfigurableDaysNights.nightMinutes();
	private CycleButton<String> presetButton;
	private MinutesSlider daySlider;
	private MinutesSlider nightSlider;
	/** True while a preset moves the sliders, so that move doesn't switch the preset to custom. */
	private boolean applyingPreset;

	public DayNightSettingsScreen(Screen parent) {
		super(TITLE);
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.layout.addTitleHeader(TITLE, this.font);
		LinearLayout content = this.layout.addToContents(LinearLayout.vertical().spacing(8));
		content.defaultCellSetting().alignHorizontallyCenter();

		this.presetButton = content.addChild(CycleButton.<String>builder(DayNightSettingsScreen::presetName)
			.withValues(List.copyOf(ConfigurableDaysNights.PRESETS.keySet()))
			.withInitialValue(this.preset)
			.create(0, 0, 210, 20, PRESET, (button, value) -> this.selectPreset(value)));
		this.daySlider = content.addChild(new MinutesSlider("Day", this.dayMinutes, value -> {
			this.dayMinutes = value;
			this.switchToCustom();
		}));
		this.nightSlider = content.addChild(new MinutesSlider("Night", this.nightMinutes, value -> {
			this.nightMinutes = value;
			this.switchToCustom();
		}));
		content.addChild(new MultiLineTextWidget(NOTE, this.font).setMaxWidth(300).setCentered(true));

		LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
		footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> {
			this.save();
			this.onClose();
		}).build());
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
		this.minecraft.setScreen(this.parent);
	}

	private void selectPreset(String name) {
		this.preset = name;
		double[] values = ConfigurableDaysNights.PRESETS.get(name);
		if (values == null) {
			return; // custom keeps whatever the sliders show
		}
		this.applyingPreset = true;
		this.daySlider.setMinutes(values[0]);
		this.nightSlider.setMinutes(values[1]);
		this.applyingPreset = false;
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
		Runnable write = () -> {
			try {
				ConfigurableDaysNights.save(newPreset, newDay, newNight);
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

	/** Plain English text instead of a lang file, the same as the Fabric version. */
	private static Component presetName(String preset) {
		return Component.literal(switch (preset) {
			case "vanilla" -> "Vanilla (10 / 10)";
			case "longer_days" -> "Longer Days (40 / 10)";
			case "long_both" -> "Long Both (40 / 40)";
			case "short_nights" -> "Short Nights (20 / 5)";
			case "long_nights" -> "Long Nights (10 / 40)";
			case "endless_day" -> "Endless Day";
			case "endless_night" -> "Endless Night";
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

		/** Moves the slider without the player touching it (used by presets). */
		void setMinutes(double minutes) {
			this.setValue(positionOf(indexOf(minutes)));
		}

		@Override
		public boolean keyPressed(int key, int scanCode, int modifiers) {
			// One arrow press moves one stop, instead of one pixel.
			boolean left = key == InputConstants.KEY_LEFT;
			if (this.canChangeValue && (left || key == InputConstants.KEY_RIGHT)) {
				int next = Math.clamp(this.index() + (left ? -1 : 1), 0, this.steps.length - 1);
				this.setValue(positionOf(next));
				return true;
			}
			return super.keyPressed(key, scanCode, modifiers);
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.literal(this.label + ": " + describe(this.minutes())));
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
