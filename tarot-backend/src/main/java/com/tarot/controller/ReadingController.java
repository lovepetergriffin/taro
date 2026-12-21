package com.tarot.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.tarot.service.ReadingStore;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Map;

@RestController
@CrossOrigin(origins="*")
@RequestMapping("/api/readings")
public class ReadingController {
    private final ReadingStore store;

    public ReadingController(ReadingStore store) {
        this.store = store;
    }

    @ModelAttribute("owner")
    String owner(HttpServletRequest request, HttpServletResponse response) throws NoSuchAlgorithmException {
        response.setHeader("Cache-Control","no-store");
        String token = request.getHeader("X-Reading-Token");
        if (token == null || !token.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("缺少浏览器记录凭证");
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
        return Base64.getEncoder().encodeToString(digest);
    }

    @GetMapping
    Object history(@ModelAttribute("owner") String owner) {
        return Map.of("success",true,"items",store.history(owner));
    }

    @GetMapping("/{id}")
    Object get(@ModelAttribute("owner") String owner, @PathVariable String id, HttpServletRequest request) {
        return Map.of("success",true,"reading",store.detail(owner,id,request.getRemoteAddr()));
    }

    @PostMapping("/{id}")
    Object create(@ModelAttribute("owner") String owner, @PathVariable String id, @RequestBody ReadingStore.Input input,
                  HttpServletRequest request) {
        store.create(owner,id,input);
        return get(owner,id,request);
    }

    @PostMapping("/{id}/save")
    Object save(@ModelAttribute("owner") String owner, @PathVariable String id) {
        store.save(owner,id);
        return Map.of("success",true);
    }

    @DeleteMapping("/{id}")
    Object delete(@ModelAttribute("owner") String owner, @PathVariable String id) {
        store.delete(owner,id);
        return Map.of("success",true);
    }

    @PostMapping("/{id}/turns")
    Object submit(@ModelAttribute("owner") String owner, @PathVariable String id, @RequestBody JsonNode body,
                  HttpServletRequest request) {
        store.enqueue(owner,id,request.getRemoteAddr(),body.path("requestId").asText(""),
                body.path("question").asText("").trim(),body.path("userApiKey").asText("").trim(),
                body.path("local").asBoolean(false));
        return get(owner,id,request);
    }
}
