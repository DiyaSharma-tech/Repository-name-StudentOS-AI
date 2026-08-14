package com.studentos.community;

import com.studentos.community.dto.AnswerDTO;
import com.studentos.community.dto.CreateAnswerRequest;
import com.studentos.community.entity.PostAnswer;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionControllerTest {

    @Mock private CommunityService communityService;

    private QuestionController controller;
    private UserPrincipal principal;

    @BeforeEach
    void setup() {
        controller = new QuestionController(communityService);
        principal = new UserPrincipal(1L, "Student User", "student@test.com", "ROLE_STUDENT");
    }

    @Test
    void getAnswersReturnsList() {
        Long questionId = 50L;
        AnswerDTO a = new AnswerDTO(1L, questionId, 2L, "Bob", "Dev", "Solution here", false, false, PostAnswer.Status.ACTIVE, LocalDateTime.now(), LocalDateTime.now());

        when(communityService.getAnswers(1L, questionId)).thenReturn(List.of(a));

        var res = controller.getAnswers(principal, questionId);
        assertNotNull(res);
        assertTrue(res.success());
        assertEquals(1, res.data().size());
    }

    @Test
    void acceptAnswerMarksSolution() {
        Long answerId = 1L;
        AnswerDTO a = new AnswerDTO(answerId, 50L, 2L, "Bob", "Dev", "Solution here", true, false, PostAnswer.Status.ACTIVE, LocalDateTime.now(), LocalDateTime.now());

        when(communityService.acceptAnswer(1L, answerId)).thenReturn(a);

        var res = controller.acceptAnswer(principal, answerId);
        assertNotNull(res);
        assertTrue(res.success());
        assertTrue(res.data().isAccepted());
    }

    @Test
    void deleteAnswerCallsService() {
        Long answerId = 1L;

        var res = controller.deleteAnswer(principal, answerId);
        assertNotNull(res);
        assertTrue(res.success());
        verify(communityService).deleteAnswer(1L, answerId);
    }
}
