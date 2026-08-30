package com.example.employeemanagement.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;

@Getter
@Setter

@MappedSuperclass
public class BaseEntity {

    // Character can't carry @Size/@Pattern (those only apply to CharSequence),
    // so "only 'A' or 'I' allowed" isn't enforceable here via Bean Validation
    // without a custom @Constraint. Column length still caps it at the DB/DDL level.
    @Column(name = "status", length = 1)
    private Character status;

    @Column(name = "crt_user")
    private Long createdByUserId;      // was @ManyToOne Employee — now just the id

    @Column(name = "crt_dt")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @CreationTimestamp
    private LocalDateTime createdDate;

    @Column(name = "last_upd_user")
    private Long lastUpdatedByUserId;

    @Column(name = "last_upd_dt")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @UpdateTimestamp
    private LocalDateTime lastUpdatedDate;

    @Column(name = "source_sys", length = 50)
    @Size(max = 50, message = "source system must be at most 50 characters")
    private String sourceSystem;

    @PrePersist
    public void prePersist(){
        status = 'A';
    }
}