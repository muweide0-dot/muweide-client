package net.qrxclient.qrx.client.modules.qol;

import net.qrxclient.qrx.client.sound.SoundVolumeBridge;
import net.qrxclient.qrx.client.sound.SoundVolumeScreen;
import net.qrxclient.qrx.client.sound.SoundVolumes;
import net.qrxclient.qrx.module.AbstractModule;
import net.qrxclient.qrx.module.ConfigField;
import net.qrxclient.qrx.module.Configurable;
import net.qrxclient.qrx.module.ModuleCategory;
import net.qrxclient.qrx.module.ModuleRegistry;
import net.qrxclient.qrx.module.SafetyTag;

import java.util.List;

/**
 * A volume slider for every single sound (lightning at 20 %, rain at 100 %...), plus one per group. The values live in
 * {@link SoundVolumes} (saved as this module's extra state); the editor is {@link SoundVolumeScreen}.
 */
public final class SoundVolumeModule extends AbstractModule implements Configurable {

	public static final String ID = "sound-volume";

	public SoundVolumeModule() {
		super("sound-volume", "Sound Volume", "A volume slider for every single sound - lightning at 20 %, rain at 100 %. Search, groups and a preview button.",
				ModuleCategory.QOL, SafetyTag.ALWAYS_SAFE, false);
	}

	public static SoundVolumeModule get() {
		return ModuleRegistry.get(ID).filter(SoundVolumeModule.class::isInstance).map(SoundVolumeModule.class::cast).orElse(null);
	}

	@Override
	public void onEnable() {
		SoundVolumes.setActive(true);
		SoundVolumeBridge.refreshPlaying();
	}

	@Override
	public void onDisable() {
		SoundVolumes.setActive(false);
		SoundVolumeBridge.refreshPlaying();
	}

	@Override
	public String extraState() {
		return SoundVolumes.save();
	}

	@Override
	public void restoreExtraState(String state) {
		if (state != null && !state.isBlank()) {
			SoundVolumes.load(state);
		}
	}

	/** Everything lives in the extra state; the fields below only open the editor. */
	@Override
	public boolean persistField(String label) {
		return false;
	}

	@Override
	public List<ConfigField> configFields() {
		return List.of(new ConfigField.ActionButtonField("Open Sound Volume...", SoundVolumeScreen::open),
				new ConfigField.ActionButtonField("Reset All Sounds", () -> {
					SoundVolumes.resetAll();
					SoundVolumeBridge.refreshPlaying();
					net.qrxclient.qrx.client.profile.QrxProfileStore.saveActive();
				}));
	}
}
