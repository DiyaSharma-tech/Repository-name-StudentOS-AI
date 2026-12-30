package com.studentos.xp;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.classroom.Topic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class XpServiceTest {

    @Mock private XpTransactionRepository transactionRepository;
    @Mock private UserRepository userRepository;

    private XpService xpService;

    @BeforeEach
    void setUp() {
        xpService = new XpService(transactionRepository, userRepository);
    }

    @Test
    void topicAwardLocksStudentBeforeCheckingExistingReward() {
        when(userRepository.findByIdForXpAward(7L)).thenReturn(Optional.of(new User()));
        when(transactionRepository.existsByUserIdAndSourceAndReferenceId(
                7L, XpService.SOURCE_TOPIC_COMPLETED, 42L)).thenReturn(false);

        assertEquals(10, xpService.awardTopicCompletion(7L, 42L, Topic.Difficulty.EASY));

        InOrder order = inOrder(userRepository, transactionRepository);
        order.verify(userRepository).findByIdForXpAward(7L);
        order.verify(transactionRepository).existsByUserIdAndSourceAndReferenceId(
                7L, XpService.SOURCE_TOPIC_COMPLETED, 42L);
        verify(transactionRepository).save(any(XpTransaction.class));
    }

    @Test
    void duplicateTopicAwardDoesNotInsertAnotherTransaction() {
        when(userRepository.findByIdForXpAward(7L)).thenReturn(Optional.of(new User()));
        when(transactionRepository.existsByUserIdAndSourceAndReferenceId(
                7L, XpService.SOURCE_TOPIC_COMPLETED, 42L)).thenReturn(true);

        assertEquals(0, xpService.awardTopicCompletion(7L, 42L, Topic.Difficulty.EASY));
        verify(transactionRepository, never()).save(any(XpTransaction.class));
    }

    @Test
    void everyAwardTypeLocksStudentBeforeIdempotencyCheck() {
        when(userRepository.findByIdForXpAward(7L)).thenReturn(Optional.of(new User()));
        when(transactionRepository.existsByUserIdAndSourceAndReferenceId(anyLong(), anyString(), any()))
                .thenReturn(true);

        assertEquals(0, xpService.awardStudyTaskCompletion(7L, 5L, 30));
        assertEquals(0, xpService.awardProjectCompleted(7L, 6L));
        assertEquals(0, xpService.awardProjectTaskCompleted(7L, 7L));
        assertEquals(0, xpService.awardProjectMilestoneCompleted(7L, 8L));

        verify(userRepository, times(4)).findByIdForXpAward(7L);
        verify(transactionRepository, times(4)).existsByUserIdAndSourceAndReferenceId(anyLong(), anyString(), any());
        verify(transactionRepository, never()).save(any(XpTransaction.class));
    }
}
