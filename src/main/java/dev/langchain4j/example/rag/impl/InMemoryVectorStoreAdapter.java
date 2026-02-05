package dev.langchain4j.example.rag.impl;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.example.rag.VectorStoreAdapter;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
//import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 基于内存的向量存储适配器实现
 * 适用于开发和测试环境
 * 
 * @author LangChain4j Example
 */
@Slf4j
@Component
public class InMemoryVectorStoreAdapter implements VectorStoreAdapter {

    @Autowired
    @Qualifier("rankChatModel")
    private ChatModel rankChatModel;
    @Autowired
    @Qualifier("streamingChatModel")
    private StreamingChatModel streamingChatModel;

    @Value("${rag.search.keyword.boost}")
    private String KEYWORD_BOOST;

    @Value("${rag.search.max.results}")
    private int maxSearchResults;

    @Value("${rag.search.rerank.prompt}, encoding = UTF-8")
    private String rerankPrompt;

    private final EmbeddingStore<TextSegment> embeddingStore = new InMemoryEmbeddingStore<>();
    
    @Override
    public void addDocument(Document document, DocumentSplitter splitter, EmbeddingModel embeddingModel) {
        log.info("添加文档到内存向量存储: {}", document.metadata());
        List<TextSegment> segments = splitter.split(document);
        embeddingStore.addAll(embeddingModel.embedAll(segments).content(), segments);
        log.info("文档分割完成，共生成 {} 个文本段", segments.size());
    }
    
    @Override
    public List<EmbeddingMatch<TextSegment>> search(String query, int maxResults, 
                                                     double minScore, EmbeddingModel embeddingModel) {
        log.debug("搜索查询: {}, 最大结果数: {}, 最小分数: {}", query, maxResults, minScore);
        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(embeddingModel.embed(query).content())
                .maxResults(maxResults)
                .minScore(minScore)
                .build();


        String keyword = query.toLowerCase();

        List<EmbeddingMatch<TextSegment>> matches = embeddingStore.search(request).matches();

        //规则重排（keyword boost）   没啥必要啊
        matches =  matches.stream()
                .map(m -> {
                    double score = m.score();
                    String text = m.embedded().text().toLowerCase();

                    if (text.contains(keyword)) {
                        score += Double.valueOf(KEYWORD_BOOST);
                    }
                    EmbeddingMatch<TextSegment> newMatch = new EmbeddingMatch<TextSegment>(score,m.embeddingId(),m.embedding(),m.embedded());
                    return newMatch;
                })
                .sorted(Comparator.comparingDouble(EmbeddingMatch<TextSegment>::score).reversed())
                .toList();

        //调用LLM 按照语义排序  LLM排序是最有效的
        List<EmbeddingMatch<TextSegment>> reranked = llmRerank(matches, query, rankChatModel);
        //合并结果（前 N 用 LLM，其余保持）
        List<EmbeddingMatch<TextSegment>> result = new ArrayList<>();
        //结果添加llmrank的前5条
        reranked.stream().limit(maxSearchResults).forEach(m -> result.add(m));
        //后面还用第一步的排序结果
        //matches.stream().skip(5).forEach(m -> result.add(m));

        return result;

    }

    @Override
    public void clear() {
        log.info("清空内存向量存储");
        embeddingStore.removeAll();
    }

    private List<EmbeddingMatch<TextSegment>> llmRerank(
            List<EmbeddingMatch<TextSegment>> matches,
            String query,
            ChatModel chatModel
    ) {
        // 这里不要过滤，向量数据库的embeding不准，后续llm排序后再过滤
        //List<EmbeddingMatch<TextSegment>> topList = matches.stream().limit(15).toList();

        String docs = IntStream.range(0, matches.size())
                .mapToObj(i -> """
                [%d]
                %s
                """.formatted(i, matches.get(i).embedded().text()))
                .collect(Collectors.joining("\n"));

        String prompt = buildRerankPrompt(query, docs);

        String response = chatModel.chat(prompt);

        // 假设返回格式: "3,0,1,2,4"
        List<Integer> order = parseOrder(response);

        List<EmbeddingMatch<TextSegment>> reranked = new ArrayList<>();
        for (int idx : order) {
            reranked.add(matches.get(idx));
        }

        return reranked;
    }

    private String buildRerankPrompt(String query, String documents) {
        return rerankPrompt.formatted(query, documents);
    }

    private List<Integer> parseOrder(String llmOutput) {
        if (llmOutput == null || llmOutput.isBlank()) {
            return List.of();
        }

        // 只保留数字和逗号
        String cleaned = llmOutput
                .replaceAll("[^0-9,]", "")
                .trim();

        if (cleaned.isEmpty()) {
            return List.of();
        }

        String[] parts = cleaned.split(",");
        List<Integer> order = new ArrayList<>();

        for (String part : parts) {
            if (!part.isBlank()) {
                try {
                    order.add(Integer.parseInt(part.trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }

        return order;
    }
}
