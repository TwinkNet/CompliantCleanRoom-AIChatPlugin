package network.twink.aichatplugin.scoring;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.bukkit.entity.Player;

public class LightScoredChatMessage {
    @JsonIgnore
    public Player sender;
    public String message;

    public int score;
}
