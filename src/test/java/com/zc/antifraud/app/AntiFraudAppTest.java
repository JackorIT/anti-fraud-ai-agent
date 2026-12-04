package com.zc.antifraud.app;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

@SpringBootTest
class AntiFraudAppTest {

    @Resource
    private AntiFraudApp antiFraudApp;

    @Test
    void testChat() {
        String chatId = UUID.randomUUID().toString();
        // 第一轮
        String message = "你好，我想咨询一个反诈问题";
        String answer = antiFraudApp.doChat(message, chatId);
        // 第二轮
        message = "我刚接到一个自称公检法的电话，让我把钱转到安全账户";
        answer = antiFraudApp.doChat(message, chatId);
        Assertions.assertNotNull(answer);
        // 第三轮
        message = "我刚才说的是哪种诈骗？帮我回忆一下";
        answer = antiFraudApp.doChat(message, chatId);
        Assertions.assertNotNull(answer);
    }

    @Test
    void doChatWithReport() {
        String chatId = UUID.randomUUID().toString();
        String message = "网上认识的人拉我进投资群，说有导师带单稳赚不赔，我该怎么做";
        AntiFraudApp.AntiFraudReport antiFraudReport = antiFraudApp.doChatWithReport(message, chatId);
        Assertions.assertNotNull(antiFraudReport);
    }

    @Test
    void doChatWithRag() {
        String chatId = UUID.randomUUID().toString();
        String message = "兼职刷单先垫付后返佣，这种是不是诈骗？";
        String answer = antiFraudApp.doChatWithRag(message, chatId);
        Assertions.assertNotNull(answer);
    }

    @Test
    void doChatWithTools() {
        // 测试联网搜索问题的答案
        testMessage("最近有哪些新型的电信网络诈骗手法？帮我联网搜一下");

        // 测试网页抓取：案例学习
        testMessage("抓取国家反诈中心网站上的防骗指南，总结出最需要警惕的几点");

        // 测试资源下载：图片下载
        testMessage("直接下载一张反诈宣传海报图片为文件");

        // 测试终端操作：执行代码
        testMessage("执行 Python3 脚本来统计近一年各类诈骗类型的报案数量");

        // 测试文件操作：保存用户档案
        testMessage("把刚才的分析结果保存为反诈档案文件");

        // 测试 PDF 生成
        testMessage("生成一份‘反诈风险评估报告’PDF，包含风险等级、诈骗类型、止损步骤和证据保全清单");
    }

    private void testMessage(String message) {
        String chatId = UUID.randomUUID().toString();
        String answer = antiFraudApp.doChatWithTools(message, chatId);
        Assertions.assertNotNull(answer);
    }

    @Test
    void doChatWithMcp() {
        String chatId = UUID.randomUUID().toString();
        // 测试图片搜索 MCP
        String message = "帮我搜索一些反诈宣传图片";
        String answer =  antiFraudApp.doChatWithMcp(message, chatId);
        Assertions.assertNotNull(answer);
    }
}
