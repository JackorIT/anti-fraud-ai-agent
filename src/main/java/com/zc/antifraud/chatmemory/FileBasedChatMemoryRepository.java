package com.zc.antifraud.chatmemory;

import cn.hutool.crypto.digest.DigestUtil;
import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.KryoException;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import com.esotericsoftware.kryo.util.DefaultInstantiatorStrategy;
import lombok.extern.slf4j.Slf4j;
import org.objenesis.strategy.StdInstantiatorStrategy;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.Message;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 基于 Kryo 序列化的文件持久化对话记忆
 * 每个会话的消息列表序列化后保存为一个 .kryo 文件，服务重启后可按会话 ID 恢复上下文
 */
@Slf4j
public class FileBasedChatMemoryRepository implements ChatMemoryRepository {

    private static final String FILE_SUFFIX = ".kryo";

    /**
     * 可直接作为文件名的会话 ID：字母、数字、下划线、连字符，长度 1~64
     * 其余会话 ID（含路径分隔符、中文或过长）改用其 SHA-256 值作为文件名，防止路径穿越
     */
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private final Path baseDir;

    // Kryo 对象不是线程安全的，按线程隔离
    private final ThreadLocal<Kryo> kryo = ThreadLocal.withInitial(() -> {
        Kryo instance = new Kryo();
        instance.setRegistrationRequired(false);
        instance.setInstantiatorStrategy(new DefaultInstantiatorStrategy(new StdInstantiatorStrategy()));
        return instance;
    });

    public FileBasedChatMemoryRepository(String dir) {
        try {
            this.baseDir = Paths.get(dir);
            Files.createDirectories(baseDir);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建对话记忆目录: " + dir, e);
        }
    }

    @Override
    public List<String> findConversationIds() {
        if (!Files.isDirectory(baseDir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(baseDir)) {
            return files.map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(FILE_SUFFIX))
                    // 使用哈希文件名的会话，这里返回的是哈希值而不是原始会话 ID
                    .map(name -> name.substring(0, name.length() - FILE_SUFFIX.length()))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<Message> findByConversationId(String conversationId) {
        Path file = conversationFile(conversationId);
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        try (Input input = new Input(Files.newInputStream(file))) {
            return kryo.get().readObject(input, ArrayList.class);
        } catch (IOException | KryoException e) {
            // 文件损坏或消息类结构变化时，丢弃该会话的记忆，而不是让对话报错
            log.warn("读取会话记忆失败，按空会话处理: {}", file, e);
            return new ArrayList<>();
        }
    }

    @Override
    public void saveAll(String conversationId, List<Message> messages) {
        Path file = conversationFile(conversationId);
        Path temp = null;
        try {
            // 先写临时文件再替换，避免写入中途退出导致文件损坏
            temp = Files.createTempFile(baseDir, "conversation", ".tmp");
            try (Output output = new Output(Files.newOutputStream(temp))) {
                kryo.get().writeObject(output, new ArrayList<>(messages));
            }
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("保存会话记忆失败: " + file, e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                    // 临时文件已替换或清理失败，不影响主流程
                }
            }
        }
    }

    @Override
    public void deleteByConversationId(String conversationId) {
        try {
            Files.deleteIfExists(conversationFile(conversationId));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path conversationFile(String conversationId) {
        return baseDir.resolve(storageKey(Objects.requireNonNull(conversationId, "conversationId 不能为空")) + FILE_SUFFIX);
    }

    static String storageKey(String conversationId) {
        if (SAFE_ID.matcher(conversationId).matches()) {
            return conversationId;
        }
        return DigestUtil.sha256Hex(conversationId);
    }
}
