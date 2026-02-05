package dev.langchain4j.example.utils;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.memory.ChatMemory;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
public class Utils {

    public static void printMemory(String sessionId, ChatMemory memory){

        log.info("sessionid:{},以下为存储的全部消息：【",sessionId);
        List<ChatMessage> list = memory.messages();
        String newline = System.lineSeparator();
        list.stream().forEach(m -> {
            log.info(m.toString());
        });
        log.info("】");
    }
}
