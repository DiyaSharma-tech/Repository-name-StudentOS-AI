package com.studentos.opportunity;

import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityRequirement;
import com.studentos.opportunity.provider.ExternalOpportunityRecord;
import com.studentos.opportunity.provider.OpportunityProvider;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.opportunity.repository.OpportunityRequirementRepository;
import com.studentos.placement.repository.CompanyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Opportunity import pipeline (US-OPP-18/46/47/48): fetch -> validate ->
 * normalize -> deduplicate -> save. Providers never touch the controller;
 * the pipeline is the only entry point for external data.
 *
 * Records without a sourceOpportunityId (internal catalog rows) are
 * skipped - their identity is the database id and they are already
 * persisted. EXTERNAL_API/PARTNER records are deduplicated on
 * (source, source_opportunity_id) and updated in place.
 */
@Service
public class OpportunityImportService {

    private static final Logger log = LoggerFactory.getLogger(OpportunityImportService.class);

    private final List<OpportunityProvider> providers;
    private final OpportunityRepository opportunityRepository;
    private final OpportunityRequirementRepository requirementRepository;
    private final CompanyRepository companyRepository;
    private final OpportunityUrlValidator urlValidator;

    private final boolean importEnabled;

    public OpportunityImportService(List<OpportunityProvider> providers,
                                    OpportunityRepository opportunityRepository,
                                    OpportunityRequirementRepository requirementRepository,
                                    CompanyRepository companyRepository,
                                    OpportunityUrlValidator urlValidator,
                                    @Value("${studentos.opportunity.import.enabled:false}") boolean importEnabled) {
        this.providers = providers;
        this.opportunityRepository = opportunityRepository;
        this.requirementRepository = requirementRepository;
        this.companyRepository = companyRepository;
        this.urlValidator = urlValidator;
        this.importEnabled = importEnabled;
    }

    @Transactional
    public int sync() {
        if (!importEnabled) {
            return 0;
        }
        int imported = 0;
        for (OpportunityProvider provider : providers) {
            List<ExternalOpportunityRecord> records = provider.fetchOpportunities();
            for (ExternalOpportunityRecord record : records) {
                if (record.sourceOpportunityId() == null || record.sourceOpportunityId().isBlank()) {
                    continue; // internal rows are already persisted
                }
                Opportunity normalized = validateAndNormalize(record);
                if (normalized == null) continue;
                upsert(record, normalized);
                imported++;
            }
        }
        log.info("Opportunity import finished: {} records processed", imported);
        return imported;
    }

    private void upsert(ExternalOpportunityRecord record, Opportunity normalized) {
        opportunityRepository
                .findBySourceAndSourceOpportunityId(record.source(), record.sourceOpportunityId())
                .ifPresentOrElse(existing -> {
                    copyFields(normalized, existing);
                    opportunityRepository.save(existing);
                    syncRequirements(existing, record);
                }, () -> {
                    Opportunity saved = opportunityRepository.save(normalized);
                    syncRequirements(saved, record);
                });
    }

    private void syncRequirements(Opportunity saved, ExternalOpportunityRecord record) {
        ExternalOpportunityRecord.Requirements req = record.requirements();
        if (req == null) return;
        OpportunityRequirement requirement = requirementRepository
                .findByOpportunityId(saved.getId()).orElseGet(OpportunityRequirement::new);
        requirement.setOpportunityId(saved.getId());
        requirement.setMinimumCgpa(req.minimumCgpa());
        requirement.setMaximumBacklogs(req.maximumBacklogs());
        requirement.setRequiredDegree(req.requiredDegree());
        requirement.setRequiredBranch(req.requiredBranch());
        requirement.setGraduationYear(req.graduationYear());
        requirement.setMinimumExperience(req.minimumExperience());
        requirement.setRequiredSkills(req.requiredSkills() == null ? List.of() : req.requiredSkills());
        requirement.setPreferredSkills(req.preferredSkills() == null ? List.of() : req.preferredSkills());
        requirementRepository.save(requirement);
    }

    private Opportunity validateAndNormalize(ExternalOpportunityRecord record) {
        if (record.title() == null || record.title().isBlank()) {
            log.warn("Skipping external opportunity without title");
            return null;
        }
        Opportunity.Type type = parseType(record.type());
        if (type == null) {
            log.warn("Skipping external opportunity '{}' with invalid type '{}'",
                    record.title(), record.type());
            return null;
        }
        Opportunity.Status status = record.status() == null ? Opportunity.Status.ACTIVE
                : parseStatus(record.status());
        if (status == null) {
            log.warn("Skipping external opportunity '{}' with invalid status '{}'",
                    record.title(), record.status());
            return null;
        }
        String url;
        try {
            url = urlValidator.validateOrNull(record.applicationUrl());
        } catch (com.studentos.common.ApiException ex) {
            log.warn("Skipping external opportunity '{}': unsafe application URL",
                    record.title());
            return null;
        }
        if (status == Opportunity.Status.ACTIVE && record.applicationDeadline() == null) {
            // External ACTIVE rows must carry a deadline to stay visible;
            // otherwise they surface as DRAFT until the source provides one.
            status = Opportunity.Status.DRAFT;
        }

        Opportunity opportunity = new Opportunity();
        opportunity.setTitle(record.title().trim());
        opportunity.setDescription(record.description());
        opportunity.setType(type);
        Long companyId = resolveCompany(record.companyName());
        opportunity.setCompanyId(companyId);
        opportunity.setRole(record.role());
        opportunity.setLocation(record.location());
        opportunity.setRemote(record.remote() != null && record.remote());
        opportunity.setEmploymentType(record.employmentType() == null ? null
                : parseEmployment(record.employmentType()));
        opportunity.setExperienceLevel(record.experienceLevel() == null ? null
                : parseExperience(record.experienceLevel()));
        opportunity.setSalaryMin(record.salaryMin());
        opportunity.setSalaryMax(record.salaryMax());
        opportunity.setCurrency(record.currency() == null ? "INR" : record.currency());
        opportunity.setApplicationUrl(url);
        opportunity.setSource(record.source());
        opportunity.setSourceOpportunityId(record.sourceOpportunityId());
        opportunity.setPublishedAt(record.publishedAt());
        opportunity.setApplicationDeadline(record.applicationDeadline());
        opportunity.setStatus(status);
        return opportunity;
    }

    private void copyFields(Opportunity from, Opportunity to) {
        to.setTitle(from.getTitle());
        to.setDescription(from.getDescription());
        to.setType(from.getType());
        to.setCompanyId(from.getCompanyId());
        to.setRole(from.getRole());
        to.setLocation(from.getLocation());
        to.setRemote(from.isRemote());
        to.setEmploymentType(from.getEmploymentType());
        to.setExperienceLevel(from.getExperienceLevel());
        to.setSalaryMin(from.getSalaryMin());
        to.setSalaryMax(from.getSalaryMax());
        to.setCurrency(from.getCurrency());
        to.setApplicationUrl(from.getApplicationUrl());
        to.setPublishedAt(from.getPublishedAt());
        to.setApplicationDeadline(from.getApplicationDeadline());
        // An administrator's archive decision must survive external feed refreshes.
        if (to.getStatus() != Opportunity.Status.ARCHIVED) {
            to.setStatus(from.getStatus());
        }
    }

    private Long resolveCompany(String companyName) {
        if (companyName == null || companyName.isBlank()) return null;
        return companyRepository.findByNameLike("%" + companyName.trim() + "%").stream()
                .findFirst().map(c -> c.getId()).orElse(null);
    }

    private static Opportunity.Type parseType(String value) {
        try {
            return Opportunity.Type.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return null;
        }
    }

    private static Opportunity.Status parseStatus(String value) {
        try {
            return Opportunity.Status.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return null;
        }
    }

    private static Opportunity.EmploymentType parseEmployment(String value) {
        try {
            return Opportunity.EmploymentType.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return null;
        }
    }

    private static Opportunity.ExperienceLevel parseExperience(String value) {
        try {
            return Opportunity.ExperienceLevel.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return null;
        }
    }
}
