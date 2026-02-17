package network.twink.aichatplugin.event;

import network.twink.aichatplugin.scoring.LightScoredChatMessage;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

public class ChatLightlyScoredEvent extends Event {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private LightScoredChatMessage message;

    public ChatLightlyScoredEvent(LightScoredChatMessage message) {
        this.message = message;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
