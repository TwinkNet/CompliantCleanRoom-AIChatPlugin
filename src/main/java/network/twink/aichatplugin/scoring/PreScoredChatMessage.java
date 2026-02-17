package network.twink.aichatplugin.scoring;

import org.bukkit.entity.Player;

public class PreScoredChatMessage {

    private Player sender;
    private String message;

    public PreScoredChatMessage(Player sender, String message) {
        this.sender = sender;
        this.message = message;
    }

    public Player getSender() {
        return sender;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
