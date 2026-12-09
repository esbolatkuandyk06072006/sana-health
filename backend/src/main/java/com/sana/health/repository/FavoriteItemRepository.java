package com.sana.health.repository;

import com.sana.health.entity.FavoriteItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteItemRepository extends JpaRepository<FavoriteItem, Long> {
    List<FavoriteItem> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<FavoriteItem> findByUserIdAndItemTypeAndItemId(Long userId, String itemType, Long itemId);
}
