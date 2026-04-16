package com.business.emailbusiness.utils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.business.emailbusiness.entity.Opportunity;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

@Component
public class AIOpportunityUtil {

    @Value("${deepseek.api.key}")
    private String apiKey;

    private static final String API_URL = "https://api.deepseek.com/chat/completions";

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build();

    public Opportunity parseFromEmail(String emailContent) {
        if (emailContent == null || emailContent.trim().isEmpty()) return null;

        try {
            // 优化 Prompt，明确要求字段类型
            String systemMessage = "你是一个专业的商务分析助手。请从邮件中提取商机信息并返回纯 JSON 格式。\n" +
                    "字段要求：\n" +
                    "1. name: 商机简述(15字内)\n" +
                    "2. company: 客户公司全称\n" +
                    "3. amount: 预计金额数字(单位万元，仅填数字)\n" +
                    "4. type: 分类(软件服务|硬件集采|技术咨询|其他)\n" +
                    "5. probability: 赢单率(数字 20|50|80)\n" +
                    "6. description: 需求总结(50字内)\n" +
                    "注意：严禁包含任何 Markdown 标签，只返回 JSON 内容。";

            JSONObject requestBody = new JSONObject();
            requestBody.put("model", "deepseek-chat");

            JSONObject userMsg = new JSONObject();
            userMsg.put("role", "user");
            userMsg.put("content", systemMessage + "\n邮件内容：\n" + emailContent);

            requestBody.put("messages", Collections.singletonList(userMsg));

            // 强制要求输出 JSON 格式
            JSONObject responseFormat = new JSONObject();
            responseFormat.put("type", "json_object");
            requestBody.put("response_format", responseFormat);

            RequestBody body = RequestBody.create(requestBody.toJSONString(), MediaType.get("application/json; charset=utf-8"));

            Request request = new Request.Builder()
                    .url(API_URL)
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .post(body).build();

            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) return null;

                String responseString = response.body().string();
                JSONObject jsonResponse = JSON.parseObject(responseString);
                String aiText = jsonResponse.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");

                JSONObject resultJson = JSON.parseObject(aiText);

                Opportunity opp = new Opportunity();
                opp.setName(resultJson.getString("name"));
                opp.setCompany(resultJson.getString("company"));
                opp.setType(resultJson.getString("type"));

                // 安全解析金额
                String amtStr = resultJson.getString("amount");
                try {
                    opp.setAmount(amtStr != null ? new BigDecimal(amtStr) : BigDecimal.ZERO);
                } catch (Exception e) {
                    opp.setAmount(BigDecimal.ZERO);
                }

                opp.setProbability(resultJson.getInteger("probability"));
                opp.setDescription(resultJson.getString("description"));
                opp.setStatus(Opportunity.STATUS_DISCOVERY);

                return opp;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}