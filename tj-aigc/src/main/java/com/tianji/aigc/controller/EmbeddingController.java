package com.tianji.aigc.controller;

import cn.hutool.core.collection.CollStreamUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/embedding")
@RequiredArgsConstructor
public class EmbeddingController {
    private final VectorStore vectorStore;

    @PostMapping
    public void saveDataToVectorStore(@RequestParam("messages") List<String> messages){
        log.info("保存数据到向量库：{}", messages);
        // 1、构建文档集合
        List<Document> documents = messages.stream().map(message -> Document.builder().text(message).build()).toList();
        //List<Document> documents = CollStreamUtil.toList(messages, message -> Document.builder().text(message).build());

        // 2、将文档写入向量数据库
        vectorStore.add(documents);
    }
}