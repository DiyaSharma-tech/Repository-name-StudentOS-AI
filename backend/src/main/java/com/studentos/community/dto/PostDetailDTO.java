package com.studentos.community.dto;

import java.util.List;

public record PostDetailDTO(
        PostDTO post,
        List<AnswerDTO> answers,
        List<CommentDTO> comments
) {}
