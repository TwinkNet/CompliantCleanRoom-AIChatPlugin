package network.twink.aichatplugin;

import network.twink.aichatplugin.ai.ChatGpt;
import network.twink.aichatplugin.ai.Prompts;
import network.twink.aichatplugin.feature.VanillaChatFilterFeature;
import network.twink.smpcleanroom.CompliantCleanRoomAdapter;
import network.twink.smpcleanroom.bypass.IBypassManager;
import network.twink.smpcleanroom.feature.IFeatureManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class CompliantCleanRoomAIChatPlugin extends JavaPlugin {

    public static IFeatureManager featureManager;
    public static IBypassManager bypassManager;
    public static ChatGpt gpt;

    @Override
    public void onLoad() {
        this.saveResource("config.yml", false);
        this.saveResource("full_prompt.txt", false);
        // this.saveResource("light_prompt.txt", false);
        File config = new File(this.getDataFolder(), "config.yml");
        File fullPrompt = new File(this.getDataFolder(), "full_prompt.txt");
        // File lightPrompt = new File(this.getDataFolder(), "light_prompt.txt");
        if (!config.exists()) {
            throw new IllegalStateException("config.yml wasn't where we just tried to save it ($). are your filesystem perms messed up?"
                    .replace("$", config.getAbsolutePath()));
        } if (!fullPrompt.exists()/* || !lightPrompt.exists()*/) {
            throw new IllegalStateException("full_prompt.txt wasn't where we just tried to save it");
        }
        boolean flag = AIChatPluginConfiguration.read(config);
        if (flag) {
            getLogger().info("AI Chat Plugin has been configured.");
        } else {
            throw new IllegalStateException("AI Chat Plugin could not be configured.");
        }
        gpt = new ChatGpt(this, AIChatPluginConfiguration.gptApiKey, new Prompts(this, fullPrompt, null));
        CompliantCleanRoomAdapter adapter = new CompliantCleanRoomAdapter();
        adapter.registerFeature(this, new VanillaChatFilterFeature(this));
        featureManager = adapter.getFeatureManager();
        bypassManager = adapter.getBypassManager();
    }

    @Override
    public void onEnable() {
        // Plugin startup logic
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }
}
