package com.e_com_backend.inventory.entity;

import com.e_com_backend.common.entity.AuditableEntity;
import com.e_com_backend.product.entity.Product;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "inventories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Inventory extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, unique = true)
    private Product product;

    @Builder.Default
    @Column(nullable = false)
    private Integer totalQuantity = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer reservedQuantity = 0;

    @Version
    private Long version;

    @Transient
    public Integer getAvailableQuantity() {
        return totalQuantity - reservedQuantity;
    }
}
