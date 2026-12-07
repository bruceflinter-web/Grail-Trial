package com.grailtrial;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class HolyGrailItem extends Item {
	public HolyGrailItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		// The picker is a client-only screen, so we go through a hook the client entrypoint fills in.
		if (level.isClientSide()) {
			ClientHooks.openServantSelect.run();
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
								Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("item.grailtrial.holy_grail.tip1").withStyle(ChatFormatting.GOLD));
		lines.accept(Component.translatable("item.grailtrial.holy_grail.tip2").withStyle(ChatFormatting.GRAY));
	}
}
