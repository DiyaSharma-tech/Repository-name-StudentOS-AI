package com.studentos.opportunity.provider;

import java.util.List;

/**
 * Abstraction over opportunity sources (US-OPP-18). Providers return raw
 * records; OpportunityImportService validates, normalizes, deduplicates
 * and upserts them into MySQL. Controllers never depend on provider details.
 */
public interface OpportunityProvider {

    List<ExternalOpportunityRecord> fetchOpportunities();
}
