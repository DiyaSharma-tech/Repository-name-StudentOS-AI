package com.studentos.academic;

import jakarta.persistence.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "academic_attendance",
        uniqueConstraints = @UniqueConstraint(name = "uk_academic_attendance_subject", columnNames = "subject_id"))
public class AcademicAttendance {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "subject_id", nullable = false)
    private Long subjectId;
    @Column(name = "classes_held", nullable = false)
    private Integer classesHeld = 0;
    @Column(name = "classes_attended", nullable = false)
    private Integer classesAttended = 0;
    @Column(name = "classes_missed", nullable = false)
    private Integer classesMissed = 0;
    @Column(name = "upcoming_classes")
    private Integer upcomingClasses;
    @Column(name = "threshold_override")
    private Integer thresholdOverride;
    @UpdateTimestamp @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public Integer getClassesHeld() { return classesHeld; }
    public void setClassesHeld(Integer classesHeld) { this.classesHeld = classesHeld; }
    public Integer getClassesAttended() { return classesAttended; }
    public void setClassesAttended(Integer classesAttended) { this.classesAttended = classesAttended; }
    public Integer getClassesMissed() { return classesMissed; }
    public void setClassesMissed(Integer classesMissed) { this.classesMissed = classesMissed; }
    public Integer getUpcomingClasses() { return upcomingClasses; }
    public void setUpcomingClasses(Integer upcomingClasses) { this.upcomingClasses = upcomingClasses; }
    public Integer getThresholdOverride() { return thresholdOverride; }
    public void setThresholdOverride(Integer thresholdOverride) { this.thresholdOverride = thresholdOverride; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
