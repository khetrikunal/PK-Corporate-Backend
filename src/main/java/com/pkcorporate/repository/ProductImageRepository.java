package com.pkcorporate.repository;

import com.pkcorporate.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository for {@link ProductImage} entities.
 *
 * <p>Includes methods used by {@link com.pkcorporate.config.CloudinaryImageMigration}
 * to locate and repair legacy image rows that were seeded with local {@code /src/assets/}
 * paths before Cloudinary integration.</p>
 */
@Repository
public interface ProductImageRepository extends JpaRepository<ProductImage, UUID> {

    /**
     * Returns all {@link ProductImage} rows whose {@code imageUrl} starts with the given prefix.
     * Used by the migration to find every legacy {@code /src/assets/} image in one query.
     */
    List<ProductImage> findByImageUrlStartingWith(String prefix);

    /**
     * Returns a count of {@link ProductImage} rows whose {@code imageUrl} starts with the given
     * prefix. Used as a cheap pre-flight check before fetching full rows.
     */
    long countByImageUrlStartingWith(String prefix);
}
