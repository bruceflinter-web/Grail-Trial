package com.grailtrial;

import com.grailtrial.fx.Pal;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Function;

public final class ModItems {
	private ModItems() {}

	public static final ResourceKey<Item> HOLY_GRAIL_KEY =
			ResourceKey.create(Registries.ITEM, GrailTrial.id("holy_grail"));

	public static final Item HOLY_GRAIL = register(
			HOLY_GRAIL_KEY,
			HolyGrailItem::new,
			new Item.Properties()
					.stacksTo(1)
					.rarity(Rarity.EPIC)
					.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
	);

	private static Item register(ResourceKey<Item> key, Function<Item.Properties, Item> factory, Item.Properties props) {
		Item item = factory.apply(props.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	/** Sprite items used only as models by display entities (magic circles, rings, slashes, starbursts). */
	private static void registerFxItems() {
		for (Pal p : Pal.ALL) {
			for (String kind : new String[]{"circle", "ring", "slash", "star"}) {
				ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, GrailTrial.id("fx_" + kind + "_" + p.name()));
				register(key, Item::new, new Item.Properties().stacksTo(1));
			}
		}
	}

	/** Called from the mod initializer so the static fields above get evaluated. */
	public static void init() {
		registerFxItems();
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(tab -> tab.accept(HOLY_GRAIL));
	}
}
