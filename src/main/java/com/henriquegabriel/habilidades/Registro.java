package com.henriquegabriel.habilidades;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Itens do mod. */
public final class Registro {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HabilidadesFragmentadas.MODID);

    /** Monóculo do Caçador: vai no slot próprio "monoculo" do Curios. */
    public static final DeferredItem<Item> MONOCULO = ITEMS.register("monoculo_do_cacador",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)) {
                @Override
                public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.habilidadesfragmentadas.monoculo_do_cacador.dica1").withStyle(ChatFormatting.GRAY));
                    tooltip.add(Component.translatable("item.habilidadesfragmentadas.monoculo_do_cacador.dica2").withStyle(ChatFormatting.GRAY));
                    tooltip.add(Component.translatable("item.habilidadesfragmentadas.monoculo_do_cacador.dica3").withStyle(ChatFormatting.DARK_PURPLE));
                }
            });

    /** Aljava da Confusão: vai no slot próprio "aljava_confusao" do Curios. */
    public static final DeferredItem<Item> ALJAVA = ITEMS.register("aljava_da_confusao",
            () -> new AljavaDaConfusao.ItemAljava(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    private Registro() { }

    public static void registrar(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, event -> {
            if (event.getTabKey() == CreativeModeTabs.COMBAT) {
                event.accept(MONOCULO.get());
                event.accept(ALJAVA.get());
            }
        });
    }
}
