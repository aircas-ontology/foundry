package com.aircas.ptr.foundry.ontology.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/**
 * 离线中英词表：领域术语表优先，CC-CEDICT 兜底。
 * <p>词表在首次使用时加载并常驻内存，不依赖网络。</p>
 */
public final class ApiNameLexicon {

    private static final String TERM_TABLE_RESOURCE = "/dict/api-name-term-table.properties";
    private static final String CEDICT_RESOURCE = "/dict/cedict_ts.u8.gz";
    private static final int MAX_HEADWORD_LENGTH = 8;
    private static final int MAX_GLOSS_WORDS = 4;

    /** 单字/虚词，出现在名称里不应产生英文片段 */
    private static final Set<String> STOPWORDS = Set.of(
            "的", "了", "着", "和", "与", "及", "或", "之", "在", "对", "为", "是",
            "被", "把", "从", "向", "以", "而", "其", "此", "该", "这", "那", "个",
            "各", "每", "等", "所", "就", "也", "还", "又", "很", "更", "都", "只",
            "却", "并", "且", "由", "于", "按", "依", "据", "第");

    private static final Pattern CJK = Pattern.compile(".*[\\u3400-\\u4DBF\\u4E00-\\u9FFF].*");
    private static final Pattern LATIN = Pattern.compile(".*[A-Za-z].*");
    private static final Pattern LEADING_ARTICLE = Pattern.compile("^(a|an|the)\\s+", Pattern.CASE_INSENSITIVE);
    private static final Pattern LEADING_VERB = Pattern.compile("^to\\s+", Pattern.CASE_INSENSITIVE);
    private static final Pattern LEADING_TAG = Pattern.compile("^(lit|fig|coll|arch|dial|onom)\\.\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern PARENTHETICAL = Pattern.compile("[（(][^（()）]*[)）]");
    private static final Pattern VARIANT_MARKERS = Pattern.compile(
            "^(variant of|old variant of|archaic variant of|also written|see |used in|surname |abbr\\. for|cl:|classifier)",
            Pattern.CASE_INSENSITIVE);

    private static volatile ApiNameLexicon instance;

    private final Map<String, String> termTable;
    private final Map<String, String> dictionary;
    private final int maxWordLength;

    public static ApiNameLexicon getInstance() {
        var local = instance;
        if (local == null) {
            synchronized (ApiNameLexicon.class) {
                local = instance;
                if (local == null) {
                    local = new ApiNameLexicon();
                    instance = local;
                }
            }
        }
        return local;
    }

    private ApiNameLexicon() {
        this.termTable = loadTermTable();
        this.dictionary = loadCedict();
        int max = 1;
        for (var key : termTable.keySet()) {
            max = Math.max(max, key.length());
        }
        for (var key : dictionary.keySet()) {
            max = Math.max(max, key.length());
        }
        this.maxWordLength = Math.min(max, MAX_HEADWORD_LENGTH);
    }

    public String term(String word) {
        return termTable.get(word);
    }

    public String dictionary(String word) {
        return dictionary.get(word);
    }

    public boolean isStopword(String word) {
        return STOPWORDS.contains(word);
    }

    public int maxWordLength() {
        return maxWordLength;
    }

    private Map<String, String> loadTermTable() {
        var properties = new Properties();
        try (var in = ApiNameLexicon.class.getResourceAsStream(TERM_TABLE_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("缺少领域术语表资源: " + TERM_TABLE_RESOURCE);
            }
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("加载领域术语表失败: " + TERM_TABLE_RESOURCE, e);
        }
        var map = new LinkedHashMap<String, String>(properties.size());
        for (var name : properties.stringPropertyNames()) {
            var key = name.trim();
            var value = properties.getProperty(name).trim();
            if (!key.isEmpty() && !value.isEmpty()) {
                map.put(key, value);
            }
        }
        return Map.copyOf(map);
    }

    private Map<String, String> loadCedict() {
        var map = new HashMap<String, String>(200_000);
        try (var raw = ApiNameLexicon.class.getResourceAsStream(CEDICT_RESOURCE)) {
            if (raw == null) {
                throw new IllegalStateException("缺少离线词典资源: " + CEDICT_RESOURCE);
            }
            InputStream in = new GZIPInputStream(raw, 1 << 16);
            try (var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8), 1 << 16)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty() || line.charAt(0) == '#') {
                        continue;
                    }
                    int firstSlash = line.indexOf('/');
                    if (firstSlash < 0) {
                        continue;
                    }
                    var head = line.substring(0, firstSlash).trim().split("\\s+");
                    if (head.length < 2) {
                        continue;
                    }
                    var simplified = head[1];
                    if (simplified.length() > MAX_HEADWORD_LENGTH || !CJK.matcher(simplified).matches()) {
                        continue;
                    }
                    var gloss = chooseGloss(line.substring(firstSlash));
                    if (gloss != null) {
                        map.putIfAbsent(simplified, gloss);
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("加载离线词典失败: " + CEDICT_RESOURCE, e);
        }
        return Map.copyOf(map);
    }

    private static String chooseGloss(String glossPart) {
        String best = null;
        int bestWords = Integer.MAX_VALUE;
        for (var gloss : glossPart.split("/")) {
            var text = gloss.trim();
            if (text.isEmpty() || VARIANT_MARKERS.matcher(text).find()) {
                continue;
            }
            for (var chunk : text.split(";")) {
                var candidate = normalizeChunk(chunk);
                if (candidate == null) {
                    continue;
                }
                int words = candidate.split(" ").length;
                if (words < bestWords) {
                    best = candidate;
                    bestWords = words;
                }
            }
        }
        return best;
    }

    private static String normalizeChunk(String chunk) {
        var text = PARENTHETICAL.matcher(chunk).replaceAll(" ").trim();
        text = LEADING_TAG.matcher(text).replaceAll("");
        text = LEADING_VERB.matcher(text).replaceAll("");
        text = LEADING_ARTICLE.matcher(text).replaceAll("");
        text = text.replaceAll("\\.+$", "").replaceAll("[\\[\\]{}<>\"']", " ").trim();
        if (text.isEmpty() || !LATIN.matcher(text).matches()) {
            return null;
        }
        var words = text.toLowerCase(Locale.ROOT).split("\\s+");
        if (words.length > MAX_GLOSS_WORDS) {
            return null;
        }
        return String.join(" ", words);
    }
}
