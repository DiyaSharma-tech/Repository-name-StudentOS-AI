package com.studentos.academic;

import jakarta.persistence.*;

@Entity
@Table(name = "academic_topics",
        indexes = @Index(name = "idx_academic_topics_subject", columnList = "subject_id"))
public class AcademicTopic {
    public enum Status { NOT_STARTED, LEARNING, PRACTICING, MASTERED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "subject_id", nullable = false)
    private Long subjectId;
    @Column(name = "unit_name", length = 120)
    private String unitName;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(name = "parent_topic_id")
    private Long parentTopicId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.NOT_STARTED;
    @Column(name = "evidence", columnDefinition = "text")
    private String evidence;
    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Long getParentTopicId() { return parentTopicId; }
    public void setParentTopicId(Long parentTopicId) { this.parentTopicId = parentTopicId; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }
    public Integer getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(Integer displayOrder) { this.displayOrder = displayOrder; }
}
