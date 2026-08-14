package com.studentos.opportunity.provider;

import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.repository.OpportunityRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The internal catalog itself expressed as a provider. Keeps the import
 * pipeline uniform: internal rows round-trip through validation and are
 * never duplicated (their identity is the database id).
 */
@Component
public class InternalOpportunityProvider implements OpportunityProvider {

    private final OpportunityRepository opportunityRepository;

    public InternalOpportunityProvider(OpportunityRepository opportunityRepository) {
        this.opportunityRepository = opportunityRepository;
    }

    @Override
    public List<ExternalOpportunityRecord> fetchOpportunities() {
        return opportunityRepository.findAll().stream()
                .map(o -> new ExternalOpportunityRecord(
                        o.getTitle(), o.getDescription(), o.getType().name(),
                        null, o.getRole(), o.getLocation(), o.isRemote(),
                        o.getEmploymentType() == null ? null : o.getEmploymentType().name(),
                        o.getExperienceLevel() == null ? null : o.getExperienceLevel().name(),
                        o.getSalaryMin(), o.getSalaryMax(), o.getCurrency(),
                        o.getApplicationUrl(), o.getSource(),
                        o.getSourceOpportunityId(), o.getPublishedAt(),
                        o.getApplicationDeadline(), o.getStatus().name(),
                        new ExternalOpportunityRecord.Requirements(null, null, null, null,
                                null, null, null, null)))
                .toList();
    }
}
