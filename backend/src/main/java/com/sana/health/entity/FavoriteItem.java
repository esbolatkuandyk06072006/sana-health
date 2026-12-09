package com.sana.health.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "favorite_items", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"user_id", "item_type", "item_id"})
})
public class FavoriteItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "item_type", nullable = false, length = 24)
    private String itemType; // DOCTOR, CLINIC, LAB_TEST

    @Column(name = "item_id", nullable = false)
    private Long itemId;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(length = 240)
    private String subtitle;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public FavoriteItem() {}

    public FavoriteItem(User user, String itemType, Long itemId, String title, String subtitle) {
        this.user = user;
        this.itemType = itemType;
        this.itemId = itemId;
        this.title = title;
        this.subtitle = subtitle;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
