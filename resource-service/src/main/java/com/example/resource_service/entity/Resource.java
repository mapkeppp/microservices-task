package com.example.resource_service.entity;

import com.example.resource_service.model.FileState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "resources")
@Getter
@Setter
public class Resource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** Full object key inside the bucket, e.g. "files/3f2c...mp3". */
    @Column(name = "s3_key")
    private String s3Key;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", length = 20)
    private FileState state;

    @Column(name = "bucket", length = 255)
    private String bucket;

    @Column(name = "path", length = 255)
    private String path;
}
