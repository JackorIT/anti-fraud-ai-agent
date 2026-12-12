package com.zc.antifraud.chatmemory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileBasedChatMemoryRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void saveAndReloadAfterRestart() {
        FileBasedChatMemoryRepository repository = new FileBasedChatMemoryRepository(tempDir.toString());
        repository.saveAll("default", List.of(new UserMessage("你好"), new AssistantMessage("你好，我是反诈顾问")));

        // 模拟服务重启：用新的实例读取同一目录
        List<Message> messages = new FileBasedChatMemoryRepository(tempDir.toString()).findByConversationId("default");
        assertEquals(2, messages.size());
        assertEquals("你好", messages.get(0).getText());
        assertEquals("你好，我是反诈顾问", messages.get(1).getText());
    }

    @Test
    void unsafeConversationIdCannotEscapeBaseDir() {
        FileBasedChatMemoryRepository repository = new FileBasedChatMemoryRepository(tempDir.toString());
        String conversationId = "../../evil";
        repository.saveAll(conversationId, List.of(new UserMessage("测试")));

        assertEquals(List.of(FileBasedChatMemoryRepository.storageKey(conversationId)), repository.findConversationIds());
        assertEquals(1, repository.findByConversationId(conversationId).size());
        assertFalse(tempDir.resolve("evil.kryo").toFile().exists());
    }

    @Test
    void deleteConversation() {
        FileBasedChatMemoryRepository repository = new FileBasedChatMemoryRepository(tempDir.toString());
        repository.saveAll("default", List.of(new UserMessage("测试")));
        repository.deleteByConversationId("default");
        assertTrue(repository.findByConversationId("default").isEmpty());
    }

    @Test
    void windowMemoryKeepsOnlyRecentMessages() {
        String dir = tempDir.toString();
        MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new FileBasedChatMemoryRepository(dir))
                .maxMessages(4)
                .build();
        for (int i = 1; i <= 6; i++) {
            chatMemory.add("default", new UserMessage("消息" + i));
        }

        List<Message> messages = new FileBasedChatMemoryRepository(dir).findByConversationId("default");
        assertEquals(4, messages.size());
        assertEquals("消息6", messages.get(3).getText());
    }
}
