package com.personal.stream.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * A user's playback position within a single media file, so a film or episode
 * can be resumed where it was left off.
 */
@Entity
@Table(name = "watch_progress")
public class WatchProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "media_item_id", nullable = false)
    private Long mediaItemId;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "position_seconds", nullable = false)
    private double positionSeconds;

    @Column(name = "duration_seconds", nullable = false)
    private double durationSeconds;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WatchProgress() {
    }

    public WatchProgress(Long userId, Long mediaItemId, String fileName,
                         double positionSeconds, double durationSeconds, Instant updatedAt) {
        this.userId = userId;
        this.mediaItemId = mediaItemId;
        this.fileName = fileName;
        this.positionSeconds = positionSeconds;
        this.durationSeconds = durationSeconds;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getMediaItemId() {
        return mediaItemId;
    }

    public void setMediaItemId(Long mediaItemId) {
        this.mediaItemId = mediaItemId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public double getPositionSeconds() {
        return positionSeconds;
    }

    public void setPositionSeconds(double positionSeconds) {
        this.positionSeconds = positionSeconds;
    }

    public double getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(double durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
