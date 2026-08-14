package com.studentos.aithics;

import com.studentos.roadmap.RoadmapMilestone;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Structural validation of an AI-generated roadmap spec. If this fails the
 * roadmap is rejected - a partially-valid roadmap is never saved.
 */
public final class RoadmapSpecValidator {

    public static final int MIN_MILESTONES = 8;
    public static final int MAX_MILESTONES = 25;

    private RoadmapSpecValidator() {
    }

    /**
     * @return null if valid, otherwise a human-readable reason.
     */
    public static String validate(RoadmapSpec spec) {
        if (spec == null) {
            return "AI returned an empty response";
        }
        if (spec.title() == null || spec.title().isBlank()) {
            return "Roadmap title is missing";
        }
        if (spec.title().length() > 200) {
            return "Roadmap title is too long";
        }
        List<RoadmapSpec.MilestoneSpec> milestones = spec.milestones();
        if (milestones == null || milestones.size() < MIN_MILESTONES || milestones.size() > MAX_MILESTONES) {
            return "Milestone count must be between " + MIN_MILESTONES + " and " + MAX_MILESTONES
                    + " (got " + (milestones == null ? 0 : milestones.size()) + ")";
        }
        Set<Integer> seenSequences = new HashSet<>();
        int expected = 1;
        for (RoadmapSpec.MilestoneSpec m : milestones) {
            if (m.title() == null || m.title().isBlank()) {
                return "A milestone has no title";
            }
            if (m.description() == null || m.description().isBlank()) {
                return "Milestone \"" + m.title() + "\" has no description";
            }
            if (m.category() == null) {
                return "Milestone \"" + m.title() + "\" has an invalid category";
            }
            if (m.difficulty() == null) {
                return "Milestone \"" + m.title() + "\" has an invalid difficulty";
            }
            if (m.estimatedHours() < 1 || m.estimatedHours() > 200) {
                return "Milestone \"" + m.title() + "\" has invalid estimated hours";
            }
            if (m.sequence() != expected || !seenSequences.add(m.sequence())) {
                return "Milestone sequences must be a unique, strictly increasing run starting at 1";
            }
            expected++;
        }
        return null;
    }
}
