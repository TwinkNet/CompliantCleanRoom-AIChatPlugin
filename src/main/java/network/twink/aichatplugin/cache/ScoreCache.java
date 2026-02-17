package network.twink.aichatplugin.cache;

import network.twink.aichatplugin.AIChatPluginConfiguration;
import network.twink.aichatplugin.util.Hash;
import network.twink.aichatplugin.util.yml.YMLParser;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ScoreCache {

    private File directory;
    private ConcurrentLinkedQueue<String> lock = new ConcurrentLinkedQueue<>();

    public ScoreCache(File directory) {
        if (!directory.exists() ||  !directory.isDirectory()) {
            throw new IllegalArgumentException(directory.getAbsolutePath() + " is not a valid directory.");
        }
        this.directory = directory;
    }

    public boolean isCached(String hash) {
        File file = new File(directory, hash + ".yml");
        if (!file.exists()) {
            return false;
        }
        YMLParser parser = new YMLParser(file);
        long lastUpdated = parser.getLong("last-updated");
        if (System.currentTimeMillis() - lastUpdated > AIChatPluginConfiguration.cacheInvalidateAfterMillis) {
            file.delete();
            return false;
        }
        List<Integer> scores = parser.getIntegerList("scores");
        return scores.size() >= AIChatPluginConfiguration.cacheSamplesPerHash;
    }

    public int getCachedScore(String hash) {
        if (!isCached(hash)) {
            throw new IllegalArgumentException(directory.getAbsolutePath() + " is not cached.");
        }
        File file = new File(directory, hash + ".yml");
        YMLParser parser = new YMLParser(file);
        List<Integer> scores = parser.getIntegerList("scores");
        int avg = 0;
        for (Integer score : scores) {
            avg += score;
        }
        return avg / scores.size();
    }

    public String getCachedReplacement(String hash) {
        if (!isCached(hash)) {
            return "";
        }
        File file = new File(directory, hash + ".yml");
        YMLParser parser = new YMLParser(file);
        List<String> replacements = parser.getStringList("replace");
        if (replacements.isEmpty()) {
            return "";
        }
        Random random = new Random();
        return replacements.get(random.nextInt(replacements.size()));
    }

    public boolean cache(String message, int score, String replacement) {
        String hash = Hash.hashMessage(message);
        int tries = 0;
        while(lock.contains(hash)) {
            tries++;
            if (tries > 100000) {
                throw new RuntimeException(hash + ": could not acquire lock.");
            }
        }
        try {
            lock.add(hash);
            File file = new File(directory, hash + ".yml");
            boolean exists = file.exists();
            if (!exists) {
                exists = file.createNewFile();
            }
            if (exists) {
                YMLParser parser = new YMLParser(file);
                if (parser.exists("scores")) {
                    List<Integer> scores = parser.getIntegerList("scores");
                    scores.add(score);
                    parser.set("scores", scores);
                } else {
                    List<Integer> scores = new ArrayList<>();
                    scores.add(score);
                    parser.set("scores", scores);
                }
                if (replacement != null) {
                    if (parser.exists("replace")) {
                        List<String> replace = parser.getStringList("replace");
                        replace.add(replacement);
                        parser.set("replace", replace);
                    } else {
                        List<String> replace = new ArrayList<>();
                        replace.add(replacement);
                        parser.set("replace", replace);
                    }
                }
                parser.set("last-updated", System.currentTimeMillis());
                lock.remove(hash);
                return parser.save();
            }
            lock.remove(hash);
            return false;
        } catch (Exception e) {
            lock.remove(hash);
            return false;
        }
    }

    public boolean cache(String message, int score) {
        return cache(message, score, null);
    }
}
