package network.twink.aichatplugin;

import network.twink.aichatplugin.util.yml.ConfigSection;
import network.twink.aichatplugin.util.yml.YMLParser;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class AIChatPluginConfiguration {

    public static String gptApiKey;
    public static int scoreThreshold;
    public static int preCheckScoreThreshold;
    public static boolean cacheEnabled;
    public static int cacheSamplesPerHash;
    public static long cacheInvalidateAfterMillis;
    public static Map<String, String> preCheckScoreMap = new HashMap<String, String>();

    public static boolean read(File config) {
        YMLParser parser = new YMLParser(config);
        gptApiKey = parser.getString("gpt-api-key");
        scoreThreshold = parser.getInt("score-threshold");
        preCheckScoreThreshold = parser.getInt("precheck-score-threshold");
        cacheEnabled = parser.getBoolean("cache.enabled");
        cacheSamplesPerHash = parser.getInt("cache.samples-per-hash");
        if (parser.isBoolean("cache.invalidate-after")) {
            cacheInvalidateAfterMillis = Long.MAX_VALUE; // we'd be fucking dead before these caches ever invalidate
        } else {
            cacheInvalidateAfterMillis = parser.getLong("cache.invalidate-after");
        }
        ConfigSection section = parser.getSection("precheck-filter-words");
        for (String key : section.getKeys(false)) {
            preCheckScoreMap.put(key.toLowerCase(), section.getString(key));
        }
        return true;
    }
}
