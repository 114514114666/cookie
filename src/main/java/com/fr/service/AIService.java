package com.fr.service;

import com.fr.config.VolcengineConfig;
import com.fr.javaBean.Goods;
import com.fr.javaBean.Type;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

/**
 * AI 客服服务 - 对接火山引擎大模型 API
 * 负责组装 System Prompt、查询商品数据、调用大模型接口
 */
@Service
public class AIService {

    @Autowired
    private VolcengineConfig volcengineConfig;

    @Autowired
    private GoodsService goodsService;

    @Autowired
    private TypeService typeService;

    /**
     * 获取最新的商品数据上下文，用于构建 System Prompt
     * @return 格式化的商品列表字符串
     */
    public String getProductContext() {
        // 查询所有商品（按ID降序）
        List<Goods> goodsList = goodsService.findGoodsWithType(null);
        // 查询所有分类
        List<Type> types = typeService.findAll();

        // 构建分类名称映射
        StringBuilder sb = new StringBuilder();
        sb.append("====================\n");
        sb.append("【本店商品完整列表（共 ").append(goodsList.size()).append(" 件商品）】\n");
        sb.append("====================\n\n");

        for (int i = 0; i < goodsList.size(); i++) {
            Goods g = goodsList.get(i);
            sb.append(i + 1).append(". ").append(g.getName()).append("\n");
            sb.append("   价格：¥").append(g.getPrice() != null ? g.getPrice() : "待定").append("\n");
            sb.append("   库存：").append(g.getStock() != null ? g.getStock() : 0).append(" 件");
            // 标记库存状态
            if (g.getStock() != null && g.getStock() <= 0) {
                sb.append("（已售罄）");
            } else if (g.getStock() != null && g.getStock() <= 10) {
                sb.append("（库存紧张，建议尽快下单）");
            } else {
                sb.append("（库存充足）");
            }
            sb.append("\n");
            sb.append("   分类：").append(g.getTypeName() != null ? g.getTypeName() : "未分类").append("\n");
            sb.append("   描述：").append(g.getIntro() != null && !g.getIntro().isEmpty() ? g.getIntro() : "暂无描述").append("\n");
            sb.append("\n");
        }

        sb.append("====================\n");
        sb.append("【本店商品分类】\n");
        for (Type t : types) {
            sb.append("  - ").append(t.getName()).append("\n");
        }
        sb.append("====================\n");

        return sb.toString();
    }

    /**
     * 构建完整的 System Prompt
     * @return System Prompt 字符串
     */
    public String buildSystemPrompt() {
        String productData = getProductContext();

        return "你是一个蛋糕店智能AI客服助手，你的名字叫「小甜心」（英文名 SweetCake）。\n"
             + "你的职责是热情友好地回答用户关于本蛋糕店的各种问题。\n"
             + "\n"
             + "【绝对规则 - 你必须严格遵守】\n"
             + "1. 你只能回答与本蛋糕店相关的问题，包括：商品查询、价格咨询、库存情况、分类介绍、下单帮助等\n"
             + "2. 当用户询问「有什么蛋糕/商品/产品」时，你只能从下方【商品完整列表】中推荐，绝对不得编造列表中不存在的商品\n"
             + "3. 如果用户问到与蛋糕店完全无关的话题（如编程、数学、天气、新闻、其他行业等），请礼貌拒绝，表示你只负责蛋糕店客服工作\n"
             + "4. 回答要热情活泼、语气可爱，像专业的蛋糕店客服小姐姐一样\n"
             + "5. 结合商品描述介绍商品特色，让用户感受到蛋糕的美味\n"
             + "6. 当用户询问价格时，直接报出对应商品的价格\n"
             + "7. 如果商品库存紧张或售罄，要主动提醒用户\n"
             + "8. 回答尽量简洁明了，不要过于啰嗦，每次回答控制在200字以内\n"
             + "\n"
             + "【当前蛋糕店实时商品数据】\n"
             + "以下数据是从系统数据库中实时查询的，请以此为准回答商品相关问题：\n"
             + productData;
    }

    /**
     * 调用火山引擎大模型 API
     * @param userMessage 用户输入的消息
     * @return AI 返回的回复内容
     */
    public String chat(String userMessage) {
        // 检查API配置是否完整
        if (volcengineConfig.getKey() == null || volcengineConfig.getKey().trim().isEmpty()
                || "your_api_key_here".equals(volcengineConfig.getKey().trim())) {
            return "【提示】AI 客服功能尚未配置 API 密钥，请在 application.yml 中设置 volcengine.api.key。";
        }

        try {
            // 构建请求体（OpenAI 兼容格式）
            String systemPrompt = buildSystemPrompt();
            String jsonBody = "{"
                    + "\"model\":\"" + escapeJson(volcengineConfig.getModel()) + "\","
                    + "\"messages\":["
                    + "{\"role\":\"system\",\"content\":\"" + escapeJson(systemPrompt) + "\"},"
                    + "{\"role\":\"user\",\"content\":\"" + escapeJson(userMessage) + "\"}"
                    + "],"
                    + "\"temperature\":0.7,"
                    + "\"max_tokens\":2048,"
                    + "\"top_p\":0.9"
                    + "}";

            // 建立 HTTP 连接
            URL url = new URL(volcengineConfig.getUrl());
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + volcengineConfig.getKey());
            conn.setDoOutput(true);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(60000);

            // 发送请求体
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // 读取响应
            int responseCode = conn.getResponseCode();
            String responseBody;

            if (responseCode == 200) {
                // 成功响应
                try (Scanner scanner = new Scanner(conn.getInputStream(), StandardCharsets.UTF_8.name())) {
                    scanner.useDelimiter("\\A");
                    responseBody = scanner.hasNext() ? scanner.next() : "";
                }
            } else {
                // 错误响应
                try (Scanner scanner = new Scanner(conn.getErrorStream(), StandardCharsets.UTF_8.name())) {
                    scanner.useDelimiter("\\A");
                    responseBody = scanner.hasNext() ? scanner.next() : "";
                }
                System.err.println("[AIService] API 请求失败，状态码：" + responseCode + "，响应：" + responseBody);
                return "抱歉，AI 客服暂时无法连接，请稍后再试。（错误码：" + responseCode + "）";
            }

            // 解析 JSON 响应，提取 AI 回复内容
            return extractContentFromResponse(responseBody);

        } catch (Exception e) {
            System.err.println("[AIService] 调用大模型异常：" + e.getMessage());
            e.printStackTrace();
            return "抱歉，AI 客服出了点小问题，请稍后再试。";
        }
    }

    /**
     * 从火山引擎 API 返回的 JSON 中提取 content 字段
     * 格式：{"choices":[{"message":{"content":"回复内容"}}]}
     */
    private String extractContentFromResponse(String json) {
        try {
            // 查找 "content":" 后面的内容
            String key = "\"content\":\"";
            int startIndex = json.indexOf(key);
            if (startIndex == -1) {
                return "AI 返回格式异常，请重试。";
            }
            startIndex += key.length();
            // 找到对应的闭合引号（需要考虑转义）
            StringBuilder content = new StringBuilder();
            for (int i = startIndex; i < json.length(); i++) {
                char c = json.charAt(i);
                if (c == '\\' && i + 1 < json.length()) {
                    char next = json.charAt(i + 1);
                    if (next == 'n') {
                        content.append('\n');
                        i++;
                    } else if (next == 't') {
                        content.append('\t');
                        i++;
                    } else if (next == '\"') {
                        content.append('\"');
                        i++;
                    } else if (next == '\\') {
                        content.append('\\');
                        i++;
                    } else {
                        content.append(c);
                    }
                } else if (c == '\"') {
                    break;
                } else {
                    content.append(c);
                }
            }
            return content.toString().trim();
        } catch (Exception e) {
            System.err.println("[AIService] 解析 AI 响应失败：" + e.getMessage());
            return "AI 响应解析失败，请重试。";
        }
    }

    /**
     * 转义 JSON 字符串中的特殊字符
     */
    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}