package network.twink.aichatplugin.ai;

import com.openai.client.OpenAIClientAsync;
import com.openai.client.okhttp.OpenAIOkHttpClientAsync;
import com.openai.models.ChatModel;
import com.openai.models.Reasoning;
import com.openai.models.ReasoningEffort;
import com.openai.models.responses.ResponseCreateParams;
import com.openai.models.responses.StructuredResponseCreateParams;
import net.kyori.adventure.audience.Audience;
import network.twink.aichatplugin.AIChatPluginConfiguration;
import network.twink.aichatplugin.cache.ScoreCache;
import network.twink.aichatplugin.event.ChatFullyScoredEvent;
import network.twink.aichatplugin.scoring.FullScoredChatMessage;
import network.twink.aichatplugin.scoring.PreScoredChatMessage;
import network.twink.aichatplugin.util.Hash;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

public class ChatGpt {

    private String apiToken;
    private final OpenAIClientAsync client;
    private final Prompts prompts;
    private final ExecutorService executor = Executors.newFixedThreadPool(10);
    private final Plugin plugin;
    private ScoreCache scoreCache;
    private String promptCacheKey = null;

    public ChatGpt(Plugin pl, String apiToken, Prompts prompts) {
        File dir = new File(pl.getDataFolder(), "cache");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        this.scoreCache = new ScoreCache(dir);
        this.plugin = pl;
        this.apiToken = apiToken;
        this.prompts = prompts;
        client = OpenAIOkHttpClientAsync.builder()
                .apiKey(apiToken)
                .build();
    }

    public PreScoredChatMessage doPreFiltering(PreScoredChatMessage preScoredChatMessage) {
        String checkingMessage = preScoredChatMessage.getMessage().replaceAll("[^a-zA-Z\\d.,:;/!@#$%^&'*()\\-_+=?\\s]", "");
        for (Map.Entry<String, String> stringStringEntry : AIChatPluginConfiguration.preCheckScoreMap.entrySet()) {
            StringBuilder regexQuote = new StringBuilder();
            for (char c : stringStringEntry.getKey().toCharArray()) {
                regexQuote.append(Pattern.quote(String.valueOf(c)));
                regexQuote.append("+[\\s\\W]*");
            }
            String theRegex = regexQuote.substring(0, regexQuote.length() - 7) + "(?=(\\b))";
            checkingMessage = checkingMessage.replaceAll("(?i)" + theRegex, stringStringEntry.getValue());
        }
        preScoredChatMessage.setMessage(checkingMessage);
        return preScoredChatMessage;
    }

    public void submitForFullScoring(PreScoredChatMessage preScoredChatMessage, Set<Audience> audience) {
        String hash = Hash.hashMessage(preScoredChatMessage.getMessage());
        if (AIChatPluginConfiguration.cacheEnabled && scoreCache.isCached(hash)) {
            int score = scoreCache.getCachedScore(hash);
            boolean violating = score >= AIChatPluginConfiguration.scoreThreshold;
            FullScoredChatMessage fs = new FullScoredChatMessage();
            fs.message = preScoredChatMessage.getMessage();
            fs.sender = preScoredChatMessage.getSender();
            fs.score = score;
            String compliance = scoreCache.getCachedReplacement(hash);
            if (violating && !compliance.isEmpty()) {
                fs.compliantChatMessage = compliance;
            }
            ChatFullyScoredEvent ev = new ChatFullyScoredEvent(fs, audience);
            fs.sender.getScheduler().run(plugin, task -> Bukkit.getPluginManager().callEvent(ev), null);
            return;
        }
        StructuredResponseCreateParams<FullScoredChatMessage> createParams;
        if (promptCacheKey != null) {
            createParams = ResponseCreateParams.builder()
                    .input(prompts.getFullPrompt() + "\n```" + preScoredChatMessage.getMessage() + "```")
                    .text(FullScoredChatMessage.class)
                    .model(ChatModel.GPT_5_NANO)
                    .reasoning(Reasoning.builder().effort(ReasoningEffort.LOW).build())
                    .maxOutputTokens(1000L)
                    .promptCacheKey(promptCacheKey)
                    .build();
        } else {
            createParams = ResponseCreateParams.builder()
                    .input(prompts.getFullPrompt() + "\n```\n" + preScoredChatMessage.getMessage() + "\n```")
                    .text(FullScoredChatMessage.class)
                    .model(ChatModel.GPT_5_NANO)
                    .reasoning(Reasoning.builder().effort(ReasoningEffort.LOW).build())
                    .maxOutputTokens(1000L)
                    .build();
        }
        client.responses().create(createParams).thenAccept(response -> {
            response.output().stream()
                    .flatMap(item -> item.message().stream())
                    .flatMap(message -> message.content().stream())
                    .flatMap(content -> content.outputText().stream())
                    .forEach(scoredChatMessage -> {
                        scoredChatMessage.sender = preScoredChatMessage.getSender();
                        scoredChatMessage.message = preScoredChatMessage.getMessage();
                        ChatFullyScoredEvent ev = new ChatFullyScoredEvent(scoredChatMessage, audience);
                        if (AIChatPluginConfiguration.cacheEnabled) {
                            if (scoredChatMessage.score >= AIChatPluginConfiguration.scoreThreshold && scoredChatMessage.compliantChatMessage != null) {
                                scoreCache.cache(scoredChatMessage.message, scoredChatMessage.score, scoredChatMessage.compliantChatMessage);
                            } else {
                                scoreCache.cache(scoredChatMessage.message, scoredChatMessage.score);
                            }
                        }
                        response.promptCacheKey().ifPresent(promptCacheKey -> this.promptCacheKey = promptCacheKey);
                        scoredChatMessage.sender.getScheduler().run(plugin, task -> Bukkit.getPluginManager().callEvent(ev), null);
                    });
        });
    }

    public ExecutorService getExecutor() {
        return executor;
    }
}
