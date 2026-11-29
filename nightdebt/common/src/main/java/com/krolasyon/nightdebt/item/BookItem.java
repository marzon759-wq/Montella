package com.krolasyon.nightdebt.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.BiConsumer;

/** Something written: a journal of the Awake, a tablet of the Sealers, or the journal with no name. Right-click reads it. */
public class BookItem extends Item {
    /** set by the client: open the reading screen for a book */
    public static BiConsumer<String, Integer> OPEN = (id, n) -> {};
    public final String id;

    public BookItem(Item.Properties p, String id) {
        super(p);
        this.id = id;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (level.isClientSide) OPEN.accept(id, com.krolasyon.nightdebt.client.ClientState.debt);
        else if (p instanceof net.minecraft.server.level.ServerPlayer sp) com.krolasyon.nightdebt.story.Story.onRead(sp, id);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }
}
