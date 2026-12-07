/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.module.modules.render;

import net.aoba.Aoba;
import net.aoba.event.events.Render3DEvent;
import net.aoba.event.listeners.Render3DListener;
import net.aoba.gui.colors.Color;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.ShaderSetting;
import net.aoba.settings.types.FloatSetting;
import net.aoba.settings.types.EnumSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.aoba.utils.ModuleUtils;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;
import net.minecraft.world.phys.AABB;

public class ChestESP extends Module implements Render3DListener {

	private final ShaderSetting color = ShaderSetting.builder().id("chestesp_color").displayName("Color")
			.description("Color").defaultValue(Shader.solid(new Color(0, 1f, 1f, 0.3f))).build();

	private final FloatSetting lineThickness = FloatSetting.builder().id("chestesp_linethickness")
			.displayName("Line Thickness").description("Adjust the thickness of the ESP box lines").defaultValue(2f)
			.minValue(0f).maxValue(5f).step(0.1f).build();

	private final EnumSetting<EspDrawMode> mode = EnumSetting.<EspDrawMode>builder().id("storageesp_mode")
			.displayName("Draw Mode").description("Boxes, tracers, or both.").defaultValue(EspDrawMode.Boxes).build();
	private final FloatSetting range = FloatSetting.builder().id("storageesp_range").displayName("Range")
			.description("Maximum storage distance.").defaultValue(64f).minValue(8f).maxValue(128f).step(4f).build();

	public ChestESP() {
		super("StorageESP");
		setCategory(Category.of("Render"));
		setDescription("Highlights chests, barrels, shulker boxes, hoppers and dispensers.");

		addSettings(color, lineThickness, mode, range);
	}

	@Override
	public void onDisable() {
		Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class, this);
	}

	@Override
	public void onEnable() {
		Aoba.getInstance().eventManager.AddListener(Render3DListener.class, this);
	}

	@Override
	public void onToggle() {

	}

	@Override
	public void onRender(Render3DEvent event) {
		if (MC.player == null || MC.level == null) return;
		Entity camera = MC.getCameraEntity() == null ? MC.player : MC.getCameraEntity();
		Vec3 start = camera.getEyePosition().add(camera.getViewVector(1f));
		ModuleUtils.getTileEntities().forEach(blockEntity -> {
			if (blockEntity instanceof ChestBlockEntity || blockEntity instanceof TrappedChestBlockEntity
					|| blockEntity instanceof BarrelBlockEntity || blockEntity instanceof EnderChestBlockEntity
					|| blockEntity instanceof ShulkerBoxBlockEntity || blockEntity instanceof HopperBlockEntity
					|| blockEntity instanceof DispenserBlockEntity) {
				AABB box = new AABB(blockEntity.getBlockPos());
				if (MC.player.position().distanceToSqr(box.getCenter()) > range.getValueSqr()) return;
				if (mode.getValue() != EspDrawMode.Tracers)
					event.getRenderer().drawBox(box, color.getValue(), lineThickness.getValue());
				if (mode.getValue() != EspDrawMode.Boxes)
					event.getRenderer().drawLine(start, box.getCenter(), color.getValue(), lineThickness.getValue());
			}
		});
	}
}
