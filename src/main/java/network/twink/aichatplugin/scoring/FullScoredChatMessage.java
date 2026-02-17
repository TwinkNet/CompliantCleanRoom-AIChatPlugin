package network.twink.aichatplugin.scoring;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.bukkit.entity.Player;

public class FullScoredChatMessage {
    @JsonIgnore
    public Player sender;
    @JsonIgnore
    public String message;

    public int score;
    public String scoreReason;
    public String compliantChatMessage;
}
