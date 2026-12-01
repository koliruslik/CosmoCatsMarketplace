package com.team.cosmocats.model;

import jakarta.persistence.*;
import lombok.*;

@AllArgsConstructor
@RequiredArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Entity
@Table(name = "category")
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "category_ids")
    @SequenceGenerator(name = "category_ids", sequenceName = "category_seq", allocationSize = 1)
    private Long id;
    @NonNull
    @Setter
    @Column(name = "category_name", nullable = false)
    private String name;
}
