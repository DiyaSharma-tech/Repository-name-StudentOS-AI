package com.studentos.resume;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.dto.ResumeAnalysisDTO;
import com.studentos.resume.dto.ResumeRequest;
import com.studentos.resume.dto.ResumeResponse;
import com.studentos.resume.dto.VersionDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.LinkOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Resume CRUD, profile prefill, versioning, upload and file download.
 * Every access path resolves the resume through (id, userId) so a resume can
 * never be read, edited, deleted or downloaded by another user.
 */
@Service
public class ResumeService {

    private static final Logger log = LoggerFactory.getLogger(ResumeService.class);

    private static final List<String> ALLOWED_EXTENSIONS = List.of("pdf", "docx");
    private static final List<String> ALLOWED_CONTENT_TYPES = List.of(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final ResumeRepository resumeRepository;
    private final ResumeEducationRepository educationRepository;
    private final ResumeExperienceRepository experienceRepository;
    private final ResumeProjectRepository projectRepository;
    private final ResumeSkillRepository skillRepository;
    private final ResumeCertificationRepository certificationRepository;
    private final ResumeAchievementRepository achievementRepository;
    private final ResumeAnalysisRepository analysisRepository;
    private final ResumeVersionRepository versionRepository;
    private final ResumeFileRepository fileRepository;
    private final ResumeParserService parserService;
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final ObjectMapper objectMapper;
    private final String uploadDir;
    private final long maxFileSizeBytes;

    public ResumeService(ResumeRepository resumeRepository,
                         ResumeEducationRepository educationRepository,
                         ResumeExperienceRepository experienceRepository,
                         ResumeProjectRepository projectRepository,
                         ResumeSkillRepository skillRepository,
                         ResumeCertificationRepository certificationRepository,
                         ResumeAchievementRepository achievementRepository,
                         ResumeAnalysisRepository analysisRepository,
                         ResumeVersionRepository versionRepository,
                         ResumeFileRepository fileRepository,
                         ResumeParserService parserService,
                         UserRepository userRepository,
                         ProfileRepository profileRepository,
                         ObjectMapper objectMapper,
                         @Value("${studentos.ai.resume.upload-dir:./uploads/resumes}") String uploadDir,
                         @Value("${studentos.ai.resume.max-file-size-bytes:10485760}") long maxFileSizeBytes) {
        this.resumeRepository = resumeRepository;
        this.educationRepository = educationRepository;
        this.experienceRepository = experienceRepository;
        this.projectRepository = projectRepository;
        this.skillRepository = skillRepository;
        this.certificationRepository = certificationRepository;
        this.achievementRepository = achievementRepository;
        this.analysisRepository = analysisRepository;
        this.versionRepository = versionRepository;
        this.fileRepository = fileRepository;
        this.parserService = parserService;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.objectMapper = objectMapper;
        this.uploadDir = uploadDir;
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    // ------------------------------------------------------------------
    // CRUD
    // ------------------------------------------------------------------

    @Transactional
    public ResumeResponse create(Long userId, ResumeRequest request) {
        Resume resume = new Resume();
        resume.setUserId(userId);
        apply(resume, request);
        resume = resumeRepository.save(resume);
        replaceChildren(resume.getId(), request);
        snapshot(resume.getId(), 1);
        return toResponse(resume);
    }

    @Transactional
    public List<ResumeResponse> list(Long userId) {
        return resumeRepository.findByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumeResponse get(Long userId, Long resumeId) {
        Resume resume = requireOwned(userId, resumeId);
        return toResponse(resume);
    }

    @Transactional
    public ResumeResponse update(Long userId, Long resumeId, ResumeRequest request) {
        Resume resume = requireOwned(userId, resumeId);
        apply(resume, request);
        resumeRepository.save(resume);
        replaceChildren(resume.getId(), request);
        int nextVersion = nextVersionNumber(resume.getId());
        snapshot(resume.getId(), nextVersion);
        return toResponse(resume);
    }

    @Transactional
    public void delete(Long userId, Long resumeId) {
        Resume resume = requireOwned(userId, resumeId);
        resume.setActive(false);
        resumeRepository.save(resume);
    }

    @Transactional(readOnly = true)
    public ResumeRequest prefill(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        ResumeRequest request = new ResumeRequest();
        request.setFullName(user.getName());
        request.setEmail(user.getEmail());
        request.setPhone(user.getPhone());
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile != null) {
            request.setCareerObjective(profile.getCareerGoal());
            request.setGithubUrl(profile.getGithubUrl());
            request.setLinkedinUrl(profile.getLinkedinUrl());
            if (hasText(profile.getCollege())) {
                ResumeRequest.EducationRequest education = new ResumeRequest.EducationRequest();
                education.setInstitution(profile.getCollege());
                education.setDegree(profile.getBranch());
                education.setFieldOfStudy(profile.getDepartment());
                education.setDescription("Pursuing " + profile.getBranch() + " at " + profile.getCollege());
                request.getEducation().add(education);
            }
            if (profile.getSkills() != null) {
                for (String skill : profile.getSkills()) {
                    ResumeRequest.SkillRequest skillRequest = new ResumeRequest.SkillRequest();
                    skillRequest.setSkillName(skill);
                    skillRequest.setCategory("PROGRAMMING");
                    skillRequest.setProficiency(70);
                    request.getSkills().add(skillRequest);
                }
            }
        }
        return request;
    }

    // ------------------------------------------------------------------
    // Upload + download
    // ------------------------------------------------------------------

    @Transactional
    public ResumeResponse upload(Long userId, MultipartFile file) {
        String original = sanitizeFilename(file.getOriginalFilename());
        String extension = extensionOf(original);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "The uploaded file is not supported. Upload a PDF or DOCX resume.");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "The uploaded file is not supported. Upload a PDF or DOCX resume.");
        }
        if (file.isEmpty() || file.getSize() == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The uploaded file is empty.");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "The resume is too large. Maximum allowed size is " + (maxFileSizeBytes / 1024 / 1024) + " MB.");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The uploaded file could not be read.");
        }
        verifyMagicBytes(content, extension);

        String extracted = parserService.extractText(content, original);
        String storedName = UUID.randomUUID() + "." + extension;
        Path uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target;
        try {
            Files.createDirectories(uploadRoot);
            Path realRoot = uploadRoot.toRealPath();
            Path userDirectory = realRoot.resolve(String.valueOf(userId)).normalize();
            if (!userDirectory.startsWith(realRoot)) {
                throw new IOException("Upload directory escaped configured root");
            }
            Files.createDirectories(userDirectory);
            Path realUserDirectory = userDirectory.toRealPath();
            if (!realUserDirectory.startsWith(realRoot)) {
                throw new IOException("Upload directory resolves outside configured root");
            }
            target = realUserDirectory.resolve(storedName).normalize();
            if (!target.startsWith(realUserDirectory)) {
                throw new IOException("Upload target escaped user directory");
            }
            Files.write(target, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException e) {
            log.error("Failed to store uploaded resume", e);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "The uploaded file could not be stored.");
        }

        // If any database write or transaction commit fails, remove the already-written file.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            Path uploadedPath = target;
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        try {
                            Files.deleteIfExists(uploadedPath);
                        } catch (IOException cleanupError) {
                            log.warn("Failed to clean up rolled-back resume upload", cleanupError);
                        }
                    }
                }
            });
        }

        Resume resume = new Resume();
        resume.setUserId(userId);
        resume.setTitle(original.substring(0, Math.min(original.length(), 150)));
        resume.setFileName(original);
        resume.setEmail(parserService.detectEmail(extracted));
        resume.setPhone(parserService.detectPhone(extracted));
        resume.setGithubUrl(parserService.detectGithub(extracted));
        resume.setLinkedinUrl(parserService.detectLinkedin(extracted));
        resume.setSummary(truncate(extracted.replaceAll("\\s+", " ").trim(), 1500));
        resume.setStatus(Resume.Status.DRAFT);
        resume = resumeRepository.save(resume);

        ResumeFile resumeFile = new ResumeFile();
        resumeFile.setResumeId(resume.getId());
        resumeFile.setOriginalFilename(original);
        resumeFile.setStoredFilename(storedName);
        resumeFile.setContentType(contentType);
        resumeFile.setFileSize(content.length);
        resumeFile.setStoragePath(target.toString());
        resumeFile.setExtractedText(extracted);
        fileRepository.save(resumeFile);

        snapshot(resume.getId(), 1);
        return toResponse(resume);
    }

    @Transactional(readOnly = true)
    public DownloadResult download(Long userId, Long resumeId) {
        Resume resume = requireOwned(userId, resumeId);
        ResumeFile file = fileRepository.findFirstByResumeIdOrderByCreatedAtDesc(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume file not found"));
        Path uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Path realRoot = uploadRoot.toRealPath();
            Path userDirectory = realRoot.resolve(String.valueOf(userId)).normalize();
            Path realUserDirectory = userDirectory.toRealPath();
            if (!realUserDirectory.startsWith(realRoot)) {
                throw new ResourceNotFoundException("Resume file not found");
            }
            Path storedPath = Paths.get(file.getStoragePath()).toAbsolutePath().normalize();
            Path realPath = storedPath.toRealPath();
            if (!realPath.startsWith(realUserDirectory)
                    || !Files.isRegularFile(realPath, LinkOption.NOFOLLOW_LINKS)) {
                throw new ResourceNotFoundException("Resume file not found");
            }
            return new DownloadResult(file.getOriginalFilename(), file.getContentType(), realPath);
        } catch (IOException e) {
            throw new ResourceNotFoundException("Resume file not found");
        }
    }

    public record DownloadResult(String filename, String contentType, Path path) {
    }

    // ------------------------------------------------------------------
    // Versioning
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<VersionDTO> versions(Long userId) {
        Resume resume = resumeRepository.findFirstByUserIdAndIsActiveTrueOrderByCreatedAtDesc(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No resume found"));
        return versionRepository.findByResumeIdOrderByVersionNumberAsc(resume.getId()).stream()
                .map(v -> new VersionDTO(v.getId(), v.getVersionNumber(), v.getCreatedAt().toString()))
                .toList();
    }

    @Transactional
    public ResumeResponse restoreVersion(Long userId, Long versionId) {
        ResumeVersion version = versionRepository.findById(versionId)
                .orElseThrow(() -> new ResourceNotFoundException("Version not found"));
        Resume resume = resumeRepository.findByIdAndUserIdAndIsActiveTrue(version.getResumeId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Version not found"));
        ResumeRequest request;
        try {
            request = objectMapper.readValue(version.getSnapshotJson(), ResumeRequest.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize resume version snapshot", e);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "The version snapshot could not be restored.");
        }
        apply(resume, request);
        resumeRepository.save(resume);
        replaceChildren(resume.getId(), request);
        int nextVersion = nextVersionNumber(resume.getId());
        snapshot(resume.getId(), nextVersion);
        return toResponse(resume);
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    private Resume requireOwned(Long userId, Long resumeId) {
        return resumeRepository.findByIdAndUserIdAndIsActiveTrue(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
    }

    private void apply(Resume resume, ResumeRequest request) {
        resume.setTitle(request.getTitle());
        resume.setFullName(trimToNull(request.getFullName()));
        resume.setEmail(trimToNull(request.getEmail()));
        resume.setPhone(trimToNull(request.getPhone()));
        resume.setLocation(trimToNull(request.getLocation()));
        resume.setSummary(trimToNull(request.getSummary()));
        resume.setCareerObjective(trimToNull(request.getCareerObjective()));
        resume.setGithubUrl(trimToNull(request.getGithubUrl()));
        resume.setLinkedinUrl(trimToNull(request.getLinkedinUrl()));
        resume.setPortfolioUrl(trimToNull(request.getPortfolioUrl()));
    }

    private void replaceChildren(Long resumeId, ResumeRequest request) {
        educationRepository.deleteByResumeId(resumeId);
        experienceRepository.deleteByResumeId(resumeId);
        projectRepository.deleteByResumeId(resumeId);
        skillRepository.deleteByResumeId(resumeId);
        certificationRepository.deleteByResumeId(resumeId);
        achievementRepository.deleteByResumeId(resumeId);

        List<ResumeEducation> education = new ArrayList<>();
        for (ResumeRequest.EducationRequest e : request.getEducation()) {
            ResumeEducation entity = new ResumeEducation();
            entity.setResumeId(resumeId);
            entity.setInstitution(e.getInstitution());
            entity.setDegree(trimToNull(e.getDegree()));
            entity.setFieldOfStudy(trimToNull(e.getFieldOfStudy()));
            entity.setStartDate(e.getStartDate());
            entity.setEndDate(e.getEndDate());
            entity.setGrade(trimToNull(e.getGrade()));
            entity.setDescription(trimToNull(e.getDescription()));
            entity.setDisplayOrder(e.getDisplayOrder());
            education.add(entity);
        }
        educationRepository.saveAll(education);

        List<ResumeExperience> experience = new ArrayList<>();
        for (ResumeRequest.ExperienceRequest e : request.getExperience()) {
            ResumeExperience entity = new ResumeExperience();
            entity.setResumeId(resumeId);
            entity.setCompany(e.getCompany());
            entity.setRole(e.getRole());
            entity.setLocation(trimToNull(e.getLocation()));
            entity.setStartDate(e.getStartDate());
            entity.setEndDate(e.getEndDate());
            entity.setCurrentlyWorking(e.isCurrentlyWorking());
            entity.setDescription(trimToNull(e.getDescription()));
            entity.setDisplayOrder(e.getDisplayOrder());
            experience.add(entity);
        }
        experienceRepository.saveAll(experience);

        List<ResumeProject> projects = new ArrayList<>();
        for (ResumeRequest.ProjectRequest p : request.getProjects()) {
            ResumeProject entity = new ResumeProject();
            entity.setResumeId(resumeId);
            entity.setName(p.getName());
            entity.setDescription(trimToNull(p.getDescription()));
            entity.setTechnologies(p.getTechnologies() == null ? new ArrayList<>() : p.getTechnologies());
            entity.setGithubUrl(trimToNull(p.getGithubUrl()));
            entity.setLiveUrl(trimToNull(p.getLiveUrl()));
            entity.setStartDate(p.getStartDate());
            entity.setEndDate(p.getEndDate());
            entity.setDisplayOrder(p.getDisplayOrder());
            projects.add(entity);
        }
        projectRepository.saveAll(projects);

        List<ResumeSkill> skills = new ArrayList<>();
        for (ResumeRequest.SkillRequest s : request.getSkills()) {
            ResumeSkill entity = new ResumeSkill();
            entity.setResumeId(resumeId);
            entity.setSkillName(s.getSkillName());
            entity.setCategory(parseCategory(s.getCategory()));
            entity.setProficiency(s.getProficiency() == null ? 50 : s.getProficiency());
            entity.setDisplayOrder(s.getDisplayOrder());
            skills.add(entity);
        }
        skillRepository.saveAll(skills);

        List<ResumeCertification> certifications = new ArrayList<>();
        for (ResumeRequest.CertificationRequest c : request.getCertifications()) {
            ResumeCertification entity = new ResumeCertification();
            entity.setResumeId(resumeId);
            entity.setName(c.getName());
            entity.setIssuer(trimToNull(c.getIssuer()));
            entity.setIssueDate(c.getIssueDate());
            entity.setCredentialUrl(trimToNull(c.getCredentialUrl()));
            entity.setDescription(trimToNull(c.getDescription()));
            entity.setDisplayOrder(c.getDisplayOrder());
            certifications.add(entity);
        }
        certificationRepository.saveAll(certifications);

        List<ResumeAchievement> achievements = new ArrayList<>();
        for (ResumeRequest.AchievementRequest a : request.getAchievements()) {
            ResumeAchievement entity = new ResumeAchievement();
            entity.setResumeId(resumeId);
            entity.setTitle(a.getTitle());
            entity.setDescription(trimToNull(a.getDescription()));
            entity.setDate(a.getDate());
            entity.setDisplayOrder(a.getDisplayOrder());
            achievements.add(entity);
        }
        achievementRepository.saveAll(achievements);
    }

    private ResumeSkill.Category parseCategory(String category) {
        if (category == null || category.isBlank()) {
            return ResumeSkill.Category.OTHER;
        }
        for (ResumeSkill.Category value : ResumeSkill.Category.values()) {
            if (value.name().equalsIgnoreCase(category)) {
                return value;
            }
        }
        return ResumeSkill.Category.OTHER;
    }

    private void snapshot(Long resumeId, int versionNumber) {
        Resume resume = resumeRepository.findById(resumeId).orElseThrow();
        ResumeRequest request = toRequest(resume);
        try {
            ResumeVersion version = new ResumeVersion();
            version.setResumeId(resumeId);
            version.setVersionNumber(versionNumber);
            version.setSnapshotJson(objectMapper.writeValueAsString(request));
            versionRepository.save(version);
        } catch (JsonProcessingException e) {
            log.error("Failed to snapshot resume version", e);
        }
    }

    private ResumeRequest toRequest(Resume resume) {
        ResumeRequest request = new ResumeRequest();
        request.setTitle(resume.getTitle());
        request.setFullName(resume.getFullName());
        request.setEmail(resume.getEmail());
        request.setPhone(resume.getPhone());
        request.setLocation(resume.getLocation());
        request.setSummary(resume.getSummary());
        request.setCareerObjective(resume.getCareerObjective());
        request.setGithubUrl(resume.getGithubUrl());
        request.setLinkedinUrl(resume.getLinkedinUrl());
        request.setPortfolioUrl(resume.getPortfolioUrl());
        request.setEducation(educationRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()).stream()
                .map(e -> {
                    ResumeRequest.EducationRequest dto = new ResumeRequest.EducationRequest();
                    dto.setInstitution(e.getInstitution());
                    dto.setDegree(e.getDegree());
                    dto.setFieldOfStudy(e.getFieldOfStudy());
                    dto.setStartDate(e.getStartDate());
                    dto.setEndDate(e.getEndDate());
                    dto.setGrade(e.getGrade());
                    dto.setDescription(e.getDescription());
                    dto.setDisplayOrder(e.getDisplayOrder());
                    return dto;
                }).toList());
        request.setExperience(experienceRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()).stream()
                .map(e -> {
                    ResumeRequest.ExperienceRequest dto = new ResumeRequest.ExperienceRequest();
                    dto.setCompany(e.getCompany());
                    dto.setRole(e.getRole());
                    dto.setLocation(e.getLocation());
                    dto.setStartDate(e.getStartDate());
                    dto.setEndDate(e.getEndDate());
                    dto.setCurrentlyWorking(e.isCurrentlyWorking());
                    dto.setDescription(e.getDescription());
                    dto.setDisplayOrder(e.getDisplayOrder());
                    return dto;
                }).toList());
        request.setProjects(projectRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()).stream()
                .map(p -> {
                    ResumeRequest.ProjectRequest dto = new ResumeRequest.ProjectRequest();
                    dto.setName(p.getName());
                    dto.setDescription(p.getDescription());
                    dto.setTechnologies(p.getTechnologies());
                    dto.setGithubUrl(p.getGithubUrl());
                    dto.setLiveUrl(p.getLiveUrl());
                    dto.setStartDate(p.getStartDate());
                    dto.setEndDate(p.getEndDate());
                    dto.setDisplayOrder(p.getDisplayOrder());
                    return dto;
                }).toList());
        request.setSkills(skillRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()).stream()
                .map(s -> {
                    ResumeRequest.SkillRequest dto = new ResumeRequest.SkillRequest();
                    dto.setSkillName(s.getSkillName());
                    dto.setCategory(s.getCategory() == null ? null : s.getCategory().name());
                    dto.setProficiency(s.getProficiency());
                    dto.setDisplayOrder(s.getDisplayOrder());
                    return dto;
                }).toList());
        request.setCertifications(certificationRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()).stream()
                .map(c -> {
                    ResumeRequest.CertificationRequest dto = new ResumeRequest.CertificationRequest();
                    dto.setName(c.getName());
                    dto.setIssuer(c.getIssuer());
                    dto.setIssueDate(c.getIssueDate());
                    dto.setCredentialUrl(c.getCredentialUrl());
                    dto.setDescription(c.getDescription());
                    dto.setDisplayOrder(c.getDisplayOrder());
                    return dto;
                }).toList());
        request.setAchievements(achievementRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()).stream()
                .map(a -> {
                    ResumeRequest.AchievementRequest dto = new ResumeRequest.AchievementRequest();
                    dto.setTitle(a.getTitle());
                    dto.setDescription(a.getDescription());
                    dto.setDate(a.getDate());
                    dto.setDisplayOrder(a.getDisplayOrder());
                    return dto;
                }).toList());
        return request;
    }

    private int nextVersionNumber(Long resumeId) {
        return versionRepository.findFirstByResumeIdOrderByVersionNumberDesc(resumeId)
                .map(v -> v.getVersionNumber() + 1)
                .orElse(1);
    }

    private ResumeResponse toResponse(Resume resume) {
        int versionCount = versionRepository.findByResumeIdOrderByVersionNumberAsc(resume.getId()).size();
        ResumeAnalysisDTO analysis = analysisRepository.findFirstByResumeIdOrderByAnalyzedAtDesc(resume.getId())
                .map(ResumeAnalysisDTO::from)
                .orElse(null);
        return ResumeResponse.from(resume, versionCount, analysis,
                educationRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()),
                experienceRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()),
                projectRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()),
                skillRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()),
                certificationRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()),
                achievementRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()));
    }

    // ------------------------------------------------------------------
    // File helpers
    // ------------------------------------------------------------------

    private static void verifyMagicBytes(byte[] content, String extension) {
        if ("pdf".equals(extension)) {
            if (content.length < 4 || content[0] != '%' || content[1] != 'P' || content[2] != 'D' || content[3] != 'F') {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "The uploaded file is not a valid PDF (file signature mismatch).");
            }
        } else if ("docx".equals(extension)) {
            if (content.length < 4 || content[0] != 'P' || content[1] != 'K') {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "The uploaded file is not a valid DOCX (file signature mismatch).");
            }
        }
    }

    private static String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "resume.pdf";
        }
        String name = Paths.get(filename).getFileName().toString()
                .replaceAll("[^\\p{L}\\p{N}._\\-() ]", "_")
                .trim();
        return name.isBlank() ? "resume.pdf" : name;
    }

    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }

    private static String trimToNull(String value) {
        return value == null ? null : value.trim();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
