package com.tarot.controller;

import com.tarot.model.HexagramResult;
import com.tarot.model.LiuyaoRequest;
import com.tarot.service.LiuyaoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 六爻接口：起卦 + 装卦。
 *
 * <p>AI 解读统一走 {@code POST /api/ai/analyze}（type = liuyao）。</p>
 */
@RestController
@RequestMapping("/api/liuyao")
@CrossOrigin(origins = "*")
public class LiuyaoController {

    @Autowired
    private LiuyaoService liuyaoService;

    /**
     * 起卦。
     *
     * <p>请求示例：</p>
     * <pre>
     * { "method": "coin",   "question": "今年的工作运势如何" }
     * { "method": "number", "question": "...", "numberA": 17, "numberB": 29 }
     * { "method": "manual", "question": "...",
     *   "lines": [ {"yang":true,"moving":false}, ... 共 6 个，索引 0 为初爻 ] }
     * </pre>
     */
    @PostMapping("/divinate")
    public Map<String, Object> divinate(@RequestBody(required = false) LiuyaoRequest request) {
        HexagramResult result = liuyaoService.divinate(request);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("result", result);
        return response;
    }
}
