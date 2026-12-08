/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.module.modules.combat;

import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.FloatSetting;

public class Nametags extends Module {

    private final FloatSetting scale = FloatSetting.builder()
		.id("nametags_scale")
		.displayName("Size")
		.description("Nametag size multiplier: 1.0 is normal size.")
		.defaultValue(1.25f)
		.minValue(0.25f)
		.maxValue(5f)
		.step(0.25f)
		.build();

    private final BooleanSetting onlyPlayers = BooleanSetting.builder()
		.id("nametags_onlyPlayers")
		.displayName("Only Players")
		.description("Whether Nametags are only enlarged for players.")
		.defaultValue(false)
		.build();

    private final BooleanSetting alwaysVisible = BooleanSetting.builder()
		.id("nametags_alwaysVisible")
		.displayName("Always Visible")
		.description("Show nearby visible player names even when vanilla hides them. Does not reveal invisible players.")
		.defaultValue(true)
		.build();

    public Nametags() {
    	super("Nametags");

        setCategory(Category.of("Combat"));
        setDescription("Scales the nametags to be larger.");
        
        addSetting(scale);
        addSetting(onlyPlayers);
        addSetting(alwaysVisible);
    }

    @Override
    public void onDisable() {

    }

    @Override
    public void onEnable() {

    }

    @Override
    public void onToggle() {

    }

    public double getNametagScale() {
        return Math.max(0.25, scale.getValue());
    }

    public boolean getPlayersOnly() {
        return onlyPlayers.getValue();
    }

    public boolean getAlwaysVisible() {
        return alwaysVisible.getValue();
    }
}