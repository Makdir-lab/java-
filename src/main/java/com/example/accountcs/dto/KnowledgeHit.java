package com.example.accountcs.dto;

/**
 * 知识库检索命中的片段。
 *
 * @param source 知识库文件的 classpath 路径，用于溯源
 * @param score  相似度分数，越高越相关
 * @param text   片段原文
 */
public record KnowledgeHit(

        String source,
        Double score,
        String text) {
}
