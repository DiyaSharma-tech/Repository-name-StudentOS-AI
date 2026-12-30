package com.studentos.resume;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.auth.UserRepository;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.profile.ProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ResumeServiceSecurityTest {

    @TempDir
    Path tempDir;

    private ResumeRepository resumeRepository;
    private ResumeVersionRepository versionRepository;
    private ResumeParserService parserService;
    private ResumeService service;

    @BeforeEach
    void setUp() {
        resumeRepository = mock(ResumeRepository.class);
        ResumeEducationRepository education = mock(ResumeEducationRepository.class);
        ResumeExperienceRepository experience = mock(ResumeExperienceRepository.class);
        ResumeProjectRepository projects = mock(ResumeProjectRepository.class);
        ResumeSkillRepository skills = mock(ResumeSkillRepository.class);
        ResumeCertificationRepository certifications = mock(ResumeCertificationRepository.class);
        ResumeAchievementRepository achievements = mock(ResumeAchievementRepository.class);
        ResumeAnalysisRepository analyses = mock(ResumeAnalysisRepository.class);
        versionRepository = mock(ResumeVersionRepository.class);
        ResumeFileRepository files = mock(ResumeFileRepository.class);
        parserService = mock(ResumeParserService.class);

        service = new ResumeService(
                resumeRepository, education, experience, projects, skills,
                certifications, achievements, analyses, versionRepository, files,
                parserService, mock(UserRepository.class), mock(ProfileRepository.class),
                new ObjectMapper(), tempDir.toString(), 1024);
    }

    @Test
    void restoreVersionRejectsVersionOwnedByAnotherUser() {
        ResumeVersion version = new ResumeVersion();
        version.setId(41L);
        version.setResumeId(12L);
        version.setSnapshotJson("{\"title\":\"private resume\"}");
        when(versionRepository.findById(41L)).thenReturn(Optional.of(version));
        when(resumeRepository.findByIdAndUserIdAndIsActiveTrue(12L, 99L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.restoreVersion(99L, 41L));

        verify(resumeRepository).findByIdAndUserIdAndIsActiveTrue(12L, 99L);
        verify(resumeRepository, never()).save(any());
        verifyNoInteractions(parserService);
    }

    @Test
    void restoreVersionRejectsVersionForSoftDeletedResume() {
        ResumeVersion version = new ResumeVersion();
        version.setId(42L);
        version.setResumeId(13L);
        when(versionRepository.findById(42L)).thenReturn(Optional.of(version));
        when(resumeRepository.findByIdAndUserIdAndIsActiveTrue(13L, 7L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.restoreVersion(7L, 42L));

        verify(resumeRepository).findByIdAndUserIdAndIsActiveTrue(13L, 7L);
        verify(resumeRepository, never()).save(any());
    }

    @Test
    void uploadRejectsUnsupportedMimeTypeBeforeParsingOrWriting() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "text/plain", "%PDF-valid".getBytes());

        assertThrows(RuntimeException.class, () -> service.upload(7L, file));

        verifyNoInteractions(parserService);
        verify(resumeRepository, never()).save(any());
    }

    @Test
    void uploadRejectsPdfWithInvalidMagicBytes() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", "not-a-pdf".getBytes());

        assertThrows(RuntimeException.class, () -> service.upload(7L, file));

        verifyNoInteractions(parserService);
        verify(resumeRepository, never()).save(any());
    }
}
