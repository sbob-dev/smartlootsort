package com.sbob.smartlootsort;

import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.slf4j.Logger;

@Mod(SmartLootSortMod.MOD_ID)
public final class SmartLootSortMod {
    public static final String MOD_ID = "smartlootsort";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SmartLootSortMod(IEventBus modEventBus) {
        modEventBus.addListener(SmartLootSortMod::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .optional()
                .playToServer(SortRequestPayload.TYPE, SortRequestPayload.STREAM_CODEC, SmartLootSortMod::handleSortRequest);
    }

    private static void handleSortRequest(SortRequestPayload payload, IPayloadContext context) {
        Player player = context.player();
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        AbstractContainerMenu menu = serverPlayer.containerMenu;
        if (!ChestSorter.isSupportedMenu(menu) || !menu.stillValid(serverPlayer)) {
            return;
        }

        if (!menu.getCarried().isEmpty()) {
            serverPlayer.displayClientMessage(Component.translatable("message.smartlootsort.cursor_not_empty"), true);
            return;
        }

        if (ChestSorter.sortInPlace(menu, serverPlayer, payload.target(), payload.toOptions())) {
            menu.broadcastFullState();
        }
    }
}
