package network.twink.aichatplugin.event;

import net.kyori.adventure.audience.Audience;
import network.twink.aichatplugin.scoring.FullScoredChatMessage;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

public class ChatFullyScoredEvent extends Event {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private FullScoredChatMessage message;
    private Set<Audience> audience;

    public ChatFullyScoredEvent(FullScoredChatMessage message, Set<Audience> audience) {
        this.message = message;
        this.audience = audience;
    }

    public FullScoredChatMessage getMessage() {
        return message;
    }

    public Set<Audience> getAudience() {
        return audience;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
