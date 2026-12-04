package com.zc.antifraud.rag;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AntiFraudDocumentLoaderTest {

    @Resource
    private AntiFraudDocumentLoader antiFraudDocumentLoader;

    @Test
    void loadMarkdowns() {
        antiFraudDocumentLoader.loadMarkdowns();
    }
}
