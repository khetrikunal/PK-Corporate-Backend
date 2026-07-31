package com.pkcorporate.config;

import com.pkcorporate.entity.ProductImage;
import com.pkcorporate.repository.ProductImageRepository;
import com.pkcorporate.service.CloudinaryAsset;
import com.pkcorporate.service.CloudinaryAssetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * One-time migration that repairs {@link ProductImage} rows seeded with legacy
 * {@code /src/assets/} paths by replacing them with real Cloudinary URLs.
 *
 * <h3>Why this is needed</h3>
 * {@link ProductSeeder} guards each product with:
 * <pre>
 *   if (productRepository.countImagesByProductCode(code) &gt; 0) return;
 * </pre>
 * So if images were already seeded with local paths, the seeder sees count &gt; 0 and
 * skips — the new Cloudinary logic never fires. This migration runs AFTER the seeder
 * ({@code @Order(2)}) and patches only the rows that still have a legacy URL, leaving
 * every other column (id, product_id, sort_order, is_primary, …) completely untouched.
 *
 * <h3>Idempotency</h3>
 * The migration counts legacy rows first. If the count is zero (already fixed, or fresh
 * DB that was seeded correctly), it exits immediately — no Cloudinary API call is made.
 *
 * <h3>Safety guarantees</h3>
 * <ul>
 *   <li>No rows are deleted — only {@code image_url} and {@code cloudinary_public_id} are updated.</li>
 *   <li>All product UUIDs remain unchanged — existing orders stay valid.</li>
 *   <li>All foreign keys remain intact.</li>
 *   <li>If a Cloudinary asset cannot be matched, a WARN is logged and that row is skipped.</li>
 * </ul>
 */
@Component
@Order(2)                   // Runs AFTER ProductSeeder (@Order(1))
@RequiredArgsConstructor
@Slf4j
public class CloudinaryImageMigration implements CommandLineRunner {

    private final ProductImageRepository productImageRepository;
    private final CloudinaryAssetService cloudinaryAssetService;

    /** Prefix that identifies all legacy image rows that need to be migrated. */
    private static final String LEGACY_PREFIX = "/src/assets/";

    @Override
    @Transactional
    public void run(String... args) {

        // ── Pre-flight check — skip entirely if no legacy rows exist ─────────────────────────
        long legacyCount = productImageRepository.countByImageUrlStartingWith(LEGACY_PREFIX);

        if (legacyCount == 0) {
            log.info("CloudinaryImageMigration: No legacy {} images found. Migration skipped.",
                    LEGACY_PREFIX);
            return;
        }

        log.info("Found {} legacy images.", legacyCount);

        // ── Fetch all Cloudinary assets once — one API call for all rows ─────────────────────
        Map<String, CloudinaryAsset> cloudinaryAssets = cloudinaryAssetService.fetchAll();

        // ── Load all legacy rows and patch them in-place ─────────────────────────────────────
        List<ProductImage> legacyImages =
                productImageRepository.findByImageUrlStartingWith(LEGACY_PREFIX);

        int updatedCount = 0;
        int skippedCount = 0;

        for (ProductImage image : legacyImages) {
            String filenameKey = extractFilenameKey(image.getImageUrl());

            log.info("Updating image {}...", filenameKey);

            CloudinaryAsset asset = cloudinaryAssets.get(filenameKey);

            if (asset == null) {
                log.warn("Cloudinary asset not found for key '{}' (original imageUrl='{}')." +
                         " Skipping — verify the file was uploaded to Cloudinary with this filename.",
                         filenameKey, image.getImageUrl());
                skippedCount++;
                continue;
            }

            // Patch only the two URL-related fields — everything else stays identical
            image.setImageUrl(asset.secureUrl());
            image.setCloudinaryPublicId(asset.publicId());
            productImageRepository.save(image);

            log.info("Updated successfully. {} → {}", filenameKey, asset.secureUrl());
            updatedCount++;
        }

        log.info("Migration completed. Updated: {}, Skipped: {}.", updatedCount, skippedCount);
    }

    // ─────────────────────────────────────────────────────────────────────────────────────────
    // Extracts the bare filename stem from a /src/assets/ path.
    //
    // Examples:
    //   "/src/assets/tsh11.png"        → "tsh11"
    //   "/src/assets/tsh21.jpeg"       → "tsh21"
    //   "/src/assets/tsh14 - Copy.png" → "tsh14 - Copy"  (warned + skipped if no Cloudinary match)
    // ─────────────────────────────────────────────────────────────────────────────────────────
    private String extractFilenameKey(String imageUrl) {
        // Take the last path segment after the final '/'
        String filename = imageUrl.substring(imageUrl.lastIndexOf('/') + 1);
        // Strip the file extension (everything after the last '.')
        int dotIndex = filename.lastIndexOf('.');
        return dotIndex > 0 ? filename.substring(0, dotIndex) : filename;
    }
}
