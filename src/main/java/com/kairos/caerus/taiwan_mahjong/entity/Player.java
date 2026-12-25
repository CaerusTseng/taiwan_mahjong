package com.kairos.caerus.taiwan_mahjong.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * 玩家主檔，對應資料表 {@code player}。
 */
@Entity
@Table(name = "player")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Player {

    /**
     * 玩家唯一識別碼（主鍵，自動遞增）。
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 玩家名稱／綽號（唯一不可重複）。
     */
    @Column(nullable = false, unique = true, length = 50)
    private String name;

    /**
     * 建立時間。
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}