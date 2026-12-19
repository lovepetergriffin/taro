package com.tarot.controller;

import com.tarot.model.Card;
import com.tarot.service.AIService;
import com.tarot.service.RateLimitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;
import java.util.*;

/**
 * AI 解读接口：塔罗与六爻共用此入口，用 {@code type} 区分。
 *
 * <p>免费额度按 IP 每日 5 次，两种占卜共用同一份额度；填写自己的 Key 则不限次数。</p>
 */
@RestController
@RequestMapping("/api/ai")
@CrossOrigin(origins = "*")
public class AIController {

    private static final String TYPE_TAROT = "tarot";
    private static final String TYPE_LIUYAO = "liuyao";

    @Autowired
    private AIService aiService;

    @Autowired
    private RateLimitService rateLimitService;

    /**
     * 平台 API Key 的读取优先级：
     *   1) 环境变量 PLATFORM_API_KEY —— 部署到服务器时用这个，Key 不落盘到代码里
     *   2) 配置项 platform.api-key   —— 本地开发/实训演示时用的默认值
     * 两边都空则免费通道关闭，只能由访客填自己的 Key。
     */
    private static final String PLATFORM_API_KEY_ENV = System.getenv("PLATFORM_API_KEY");

    @Value("${platform.api-key:}")
    private String platformApiKeyFromConfig;

    private String platformApiKey() {
        if (PLATFORM_API_KEY_ENV != null && !PLATFORM_API_KEY_ENV.trim().isEmpty()) {
            return PLATFORM_API_KEY_ENV.trim();
        }
        return platformApiKeyFromConfig == null ? "" : platformApiKeyFromConfig.trim();
    }

    @PostMapping("/analyze")
    public Map<String, Object> analyze(@RequestBody(required = false) Map<String, Object> request,
                                       HttpServletRequest httpRequest) {
        Map<String, Object> body = request == null ? new HashMap<>() : request;

        String type = normalizeType(body.get("type"));
        String question = body.get("question") == null ? "" : String.valueOf(body.get("question"));
        String userApiKey = body.get("userApiKey") == null ? null : String.valueOf(body.get("userApiKey"));

        // 1) 解析本次需要解读的内容
        List<Card> cards = null;
        String spreadType = "single";
        Map<String, Object> hexagram = null;
        if (TYPE_LIUYAO.equals(type)) {
            hexagram = asMap(body.get("hexagram"));
            if (hexagram.isEmpty()) {
                return error("缺少卦象数据，请先起卦");
            }
        } else {
            cards = parseCards(body.get("cards"));
            spreadType = body.get("spreadType") == null ? "single" : String.valueOf(body.get("spreadType"));
            if (cards.isEmpty()) {
                return error("缺少牌面数据，请先抽牌");
            }
        }

        // 2) 决定使用哪个 Key：用户自带 Key 不限次数，否则走平台 Key 并占用每日免费额度
        boolean freeMode = userApiKey == null || userApiKey.trim().isEmpty();
        String clientId = getClientId(httpRequest);
        String apiKey = userApiKey;

        if (freeMode) {
            String platformKey = platformApiKey();
            if (platformKey.isEmpty()) {
                return error("服务器未配置平台 Key，免费通道暂未开启；请填写你自己的 DeepSeek API Key（不限次数）");
            }
            if (!rateLimitService.tryUse(clientId)) {
                Map<String, Object> response = error("今日免费次数已用完（5次/天），请填写自己的 DeepSeek API Key 继续使用");
                response.put("remaining", 0);
                return response;
            }
            apiKey = platformKey;
        }

        // 3) 调用 DeepSeek 解读
        String analysis = TYPE_LIUYAO.equals(type)
                ? aiService.analyzeLiuyao(question, hexagram, apiKey)
                : aiService.analyzeTarot(question, cards, spreadType, apiKey);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("type", type);
        response.put("analysis", analysis);
        if (freeMode) {
            response.put("remaining", rateLimitService.getRemaining(clientId));
        }
        return response;
    }

    @SuppressWarnings("unchecked")
    private List<Card> parseCards(Object rawCards) {
        List<Card> cards = new ArrayList<>();
        if (!(rawCards instanceof List)) {
            return cards;
        }
        for (Object item : (List<Object>) rawCards) {
            if (!(item instanceof Map)) {
                continue;
            }
            Map<String, Object> cardData = (Map<String, Object>) item;
            Card card = new Card();
            card.setName(String.valueOf(cardData.get("name")));
            card.setType(String.valueOf(cardData.get("type")));
            card.setUpright("正位".equals(cardData.get("orientation")));
            card.setMeaning(String.valueOf(cardData.get("meaning")));
            cards.add(card);
        }
        return cards;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return Collections.emptyMap();
    }

    private String normalizeType(Object rawType) {
        if (rawType == null) {
            return TYPE_TAROT;
        }
        String value = String.valueOf(rawType).trim().toLowerCase();
        if (TYPE_LIUYAO.equals(value) || "六爻".equals(value)) {
            return TYPE_LIUYAO;
        }
        return TYPE_TAROT;
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }

    private String getClientId(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }
}
