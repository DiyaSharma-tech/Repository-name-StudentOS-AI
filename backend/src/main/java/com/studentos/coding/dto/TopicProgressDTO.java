package com.studentos.coding.dto;

public record TopicProgressDTO(
        String topic,
        int total,
        int solved,
        int percentage) {
}
