package com.studentos.placement.controller;

import com.studentos.common.ApiResponse;
import com.studentos.placement.CompanyService;
import com.studentos.placement.dto.CompanyDTO;
import com.studentos.placement.dto.CompanyDetailDTO;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Company catalog (US-PLACE-03/04). Read-only public company information.
 */
@RestController
@RequestMapping("/api/placement/companies")
public class PlacementCompanyController {

    private final CompanyService companyService;

    public PlacementCompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @GetMapping
    public ApiResponse<Page<CompanyDTO>> companies(@RequestParam(required = false) String q,
                                                   @RequestParam(required = false) String industry,
                                                   @RequestParam(required = false) String location,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(companyService.listCompanies(q, industry, location, page, size));
    }

    @GetMapping("/{companyId}")
    public ApiResponse<CompanyDetailDTO> companyDetail(@PathVariable Long companyId) {
        return ApiResponse.success(companyService.companyDetail(companyId));
    }
}
