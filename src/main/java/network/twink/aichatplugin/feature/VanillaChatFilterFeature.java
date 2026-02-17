package network.twink.aichatplugin.feature;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.TextComponent;
import network.twink.aichatplugin.AIChatPluginConfiguration;
import network.twink.aichatplugin.CompliantCleanRoomAIChatPlugin;
import network.twink.aichatplugin.ai.ChatGpt;
import network.twink.aichatplugin.event.ChatFullyScoredEvent;
import network.twink.aichatplugin.scoring.PreScoredChatMessage;
import network.twink.aichatplugin.util.Hash;
import network.twink.smpcleanroom.feature.IFeature;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Set;
import java.util.stream.Collectors;

public class VanillaChatFilterFeature implements IFeature {

    private final Plugin plugin;
    public static final HashMap<String, Set<Audience>> AUDIENCE_LOOKUP = new HashMap<>();

    public VanillaChatFilterFeature(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onStartup() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public void onShutdown() {

    }

    @Override
    public Plugin getPlugin() {
        return plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncChatEvent event) {
        if (event.message() instanceof TextComponent textComponent) {
            String content = textComponent.content();
            String key = Hash.generateHash(event.getPlayer().getName() + textComponent.content());
            Set<Audience> everyoneElse = AUDIENCE_LOOKUP.get(key);
            if (everyoneElse != null) {
                AUDIENCE_LOOKUP.remove(key);
                event.viewers().clear();
                event.viewers().addAll(everyoneElse);
                return;
            }
            ChatGpt ai = CompliantCleanRoomAIChatPlugin.gpt;
            Player sender = event.getPlayer();
            PreScoredChatMessage preScoredChatMessage = new PreScoredChatMessage(sender, content);
            if (!CompliantCleanRoomAIChatPlugin.bypassManager.isCriteriaMet(sender)) {
                Set<Audience> everybodyElse = new java.util.HashSet<>(Set.copyOf(event.viewers()));
                everybodyElse.remove(sender);
                event.viewers().clear();
                event.viewers().add(sender);
                PreScoredChatMessage p = ai.doPreFiltering(preScoredChatMessage);
                if (p.getMessage().isEmpty()) return;
                ai.submitForFullScoring(p, everybodyElse);
                return;
            }
            Set<Audience> toRemove = event.viewers().stream().filter(audienceMember -> {
                if (audienceMember instanceof Player p) {
                    return !CompliantCleanRoomAIChatPlugin.bypassManager.isCriteriaMet(p) && !p.equals(sender);
                    // don't send this to them if they aren't eligible
                }
                return false;
            }).collect(Collectors.toSet());
            event.viewers().removeAll(toRemove);
            // now check it and send it to everyone who missed it if it's appropriate enough to send anyway.
            // if it's not appropriate we will let the AI re-write it into something more suitable.
            // If appropriateness is marginal, the message will normally retain similar meaning.
            // we do not like blocking chats entirely.
            PreScoredChatMessage p = ai.doPreFiltering(preScoredChatMessage);
            if (p.getMessage().isEmpty()) return;
            ai.submitForFullScoring(p, toRemove /* the audience members who weren't eligible to see it */ );
        }
    }

    @EventHandler
    public void onScored(ChatFullyScoredEvent event) {
        if (event.getMessage().score >= AIChatPluginConfiguration.scoreThreshold) {
            plugin.getLogger().warning("\n" + event.getMessage().sender.getName() + "'s message tallied " + event.getMessage().score + " points\ncontent: " + event.getMessage().message + "\nwhy? " + event.getMessage().scoreReason);
            String hash = Hash.generateHash(event.getMessage().sender.getName() + event.getMessage().compliantChatMessage);
            AUDIENCE_LOOKUP.put(hash, event.getAudience());
            event.getMessage().sender.chat(event.getMessage().compliantChatMessage);
        } else {
            plugin.getLogger().info("\n" + event.getMessage().sender.getName() + "'s message tallied " + event.getMessage().score + " points\ncontent > " + event.getMessage().message + "\nwhy? > " + event.getMessage().scoreReason);
            String hash = Hash.generateHash(event.getMessage().sender.getName() + event.getMessage().message);
            AUDIENCE_LOOKUP.put(hash, event.getAudience());
            event.getMessage().sender.chat(event.getMessage().message);
        }
    }
}
