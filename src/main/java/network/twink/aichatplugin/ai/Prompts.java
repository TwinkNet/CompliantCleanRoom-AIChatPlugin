package network.twink.aichatplugin.ai;

import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.stream.Stream;

public class Prompts {

    private String fullPrompt = "";
    private String lightPrompt = "";

    public Prompts(Plugin plugin, File fullPromptFile, File lightPromptFile) {
        if (fullPromptFile != null) {
            try (Stream<String> lines = Files.lines(fullPromptFile.toPath())) {
                lines.forEach(line -> {
                    fullPrompt += line + "\n";
                });
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (lightPromptFile != null) {
            try (Stream<String> lines = Files.lines(lightPromptFile.toPath())) {
                lines.forEach(line -> {
                    lightPrompt += line + "\n";
                });
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        plugin.getLogger().info("Using prompt: " + fullPrompt);
    }

    public String getFullPrompt() {
        return fullPrompt;
    }

    public String getLightPrompt() {
        return lightPrompt;
    }
}
