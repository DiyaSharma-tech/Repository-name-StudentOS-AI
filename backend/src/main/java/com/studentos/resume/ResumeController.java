package com.studentos.resume;

import com.studentos.common.ApiResponse;
import com.studentos.resume.dto.JobMatchRequest;
import com.studentos.resume.dto.JobMatchResponse;
import com.studentos.resume.dto.ResumeAnalysisDTO;
import com.studentos.resume.dto.ResumeRequest;
import com.studentos.resume.dto.ResumeResponse;
import com.studentos.resume.dto.VersionDTO;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.core.io.PathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resume")
public class ResumeController {

    private final ResumeService resumeService;
    private final ResumeAnalysisService analysisService;
    private final ResumeMatchingService matchingService;

    public ResumeController(ResumeService resumeService,
                            ResumeAnalysisService analysisService,
                            ResumeMatchingService matchingService) {
        this.resumeService = resumeService;
        this.analysisService = analysisService;
        this.matchingService = matchingService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ResumeResponse>> create(@Valid @RequestBody ResumeRequest request,
                                                              @AuthenticationPrincipal UserPrincipal principal) {
        ResumeResponse resume = resumeService.create(principal.id(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(resume));
    }

    @GetMapping
    public ApiResponse<List<ResumeResponse>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(resumeService.list(principal.id()));
    }

    @GetMapping("/prefill")
    public ApiResponse<ResumeRequest> prefill(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(resumeService.prefill(principal.id()));
    }

    @GetMapping("/{id}")
    public ApiResponse<ResumeResponse> get(@PathVariable Long id,
                                           @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(resumeService.get(principal.id(), id));
    }

    @PutMapping("/{id}")
    public ApiResponse<ResumeResponse> update(@PathVariable Long id,
                                              @Valid @RequestBody ResumeRequest request,
                                              @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(resumeService.update(principal.id(), id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                    @AuthenticationPrincipal UserPrincipal principal) {
        resumeService.delete(principal.id(), id);
        return ApiResponse.success(null);
    }

    @PostMapping("/upload")
    public ApiResponse<ResumeResponse> upload(@RequestPart("file") MultipartFile file,
                                              @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(resumeService.upload(principal.id(), file));
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<org.springframework.core.io.Resource> download(
            @PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        ResumeService.DownloadResult result = resumeService.download(principal.id(), id);
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(result.contentType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + result.filename().replace("\"", "") + "\"")
                .body(new PathResource(result.path()));
    }

    @PostMapping("/{id}/analyze")
    public ApiResponse<ResumeAnalysisDTO> analyze(@PathVariable Long id,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(analysisService.analyze(principal.id(), id));
    }

    @GetMapping("/{id}/analysis")
    public ApiResponse<ResumeAnalysisDTO> getAnalysis(@PathVariable Long id,
                                                      @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(analysisService.getLatestAnalysis(principal.id(), id));
    }

    @GetMapping("/analysis/history")
    public ApiResponse<List<ResumeAnalysisDTO>> analysisHistory(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(analysisService.getAnalysisHistory(principal.id()));
    }

    @PostMapping("/{id}/match-job")
    public ApiResponse<JobMatchResponse> matchJob(@PathVariable Long id,
                                                  @Valid @RequestBody JobMatchRequest request,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(matchingService.matchJob(principal.id(), id, request.getJobDescription()));
    }

    @GetMapping("/versions")
    public ApiResponse<List<VersionDTO>> versions(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(resumeService.versions(principal.id()));
    }

    @PostMapping("/versions/{versionId}/restore")
    public ApiResponse<ResumeResponse> restore(@PathVariable Long versionId,
                                               @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(resumeService.restoreVersion(principal.id(), versionId));
    }
}
