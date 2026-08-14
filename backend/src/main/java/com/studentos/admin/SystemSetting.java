package com.studentos.admin;

import jakarta.persistence.*;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "system_settings")
public class SystemSetting {
    @Id @Column(name = "setting_key", length = 120) private String key;
    @Column(name = "setting_value", nullable = false, length = 2000) private String value;
    @Column(length = 500) private String description;
    @Column(name = "updated_by", nullable = false) private Long updatedBy;
    @UpdateTimestamp @Column(name = "updated_at") private LocalDateTime updatedAt;
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
