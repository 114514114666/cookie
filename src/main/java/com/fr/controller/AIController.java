package com.fr.controller;

import com.fr.service.AIService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.Map;

/**
 * AI 在线客服控制器
 * 提供聊天接口和商品数据接口
 */
@Controller
@RequestMapping("/admin/ai")
public class AIController {

    @Autowired
    private AIService aiService;

    /**
     * AI 聊天接口
     * @param message 用户发送的消息
     * @param session HTTP Session，用于保存聊天上下文
     * @return { success: true, reply: "AI回复内容" }
     */
    @RequestMapping("/chat")
    @ResponseBody
    public Map<String, Object> chat(@RequestParam("message") String message, HttpSession session) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 参数校验
            if (message == null || message.trim().isEmpty()) {
                result.put("success", false);
                result.put("reply", "请输入您要咨询的问题");
                return result;
            }

            // 限制消息长度
            if (message.length() > 500) {
                result.put("success", false);
                result.put("reply", "消息太长了，请简短描述您的问题（500字以内）");
                return result;
            }

            // 调用 AI 服务获取回复
            String reply = aiService.chat(message.trim());

            result.put("success", true);
            result.put("reply", reply);

            // 记录到 Session（用于后续可能的上下文管理）
            @SuppressWarnings("unchecked")
            Map<String, Object> chatLog = (Map<String, Object>) session.getAttribute("aiChatLog");
            if (chatLog == null) {
                chatLog = new HashMap<>();
            }
            chatLog.put("lastQuestion", message.trim());
            chatLog.put("lastReply", reply);
            session.setAttribute("aiChatLog", chatLog);

        } catch (Exception e) {
            System.err.println("[AIController] chat error: " + e.getMessage());
            e.printStackTrace();
            result.put("success", false);
            result.put("reply", "系统繁忙，请稍后再试");
        }

        return result;
    }
}