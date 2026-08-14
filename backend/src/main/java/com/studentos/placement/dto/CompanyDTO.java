package com.studentos.placement.dto;

import com.studentos.placement.entity.Company;
import com.studentos.placement.entity.CompanyRequirement;

import java.math.BigDecimal;
import java.util.List;

public record CompanyDTO(
        Long id,
        String name,
        String description,
        String industry,
        String website,
        String location,
        String companySize,
        String logoUrl,
        int openDriveCount) {

    public static CompanyDTO from(Company c, int openDriveCount) {
        return new CompanyDTO(c.getId(), c.getName(), c.getDescription(), c.getIndustry(),
                c.getWebsite(), c.getLocation(), c.getCompanySize(), c.getLogoUrl(), openDriveCount);
    }
}
