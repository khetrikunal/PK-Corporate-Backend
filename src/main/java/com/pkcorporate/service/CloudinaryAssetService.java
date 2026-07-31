package com.pkcorporate.service;

import com.cloudinary.Cloudinary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fetches every image uploaded to the Cloudinary account using the Admin API.
 *
 * <h3>Why the Admin API?</h3>
 * The Admin API's {@code resources()} endpoint returns the full asset list including the
 * {@code original_filename} field — the clean filename as it was uploaded (e.g. {@code tsh11}),
 * free of Cloudinary's random suffix ({@code _hpdmss}). This makes it the safest key to use
 * for mapping seeder image references to real Cloudinary URLs.
 *
 * <h3>Pagination</h3>
 * {@code resources()} returns up to 500 assets per page. When a {@code next_cursor} is present
 * in the response the method loops until all pages are consumed, so the map is always complete
 * regardless of how many images are in the account.
 *
 * <h3>Thread-safety</h3>
 * This service is stateless (Spring singleton). The returned {@link Map} is a freshly allocated
 * {@link HashMap} each time — callers may mutate it freely.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CloudinaryAssetService {

    private final Cloudinary cloudinary;

    /**
     * Fetches ALL uploaded images from the Cloudinary account and returns them keyed by their
     * original filename stem (the {@code original_filename} field from the Admin API response).
     *
     * <p>Example entry: {@code "tsh11" → CloudinaryAsset("https://res.cloudinary.com/...", "tsh11_hpdmss")}</p>
     *
     * @return an unordered map from original filename to {@link CloudinaryAsset}.
     *         Never {@code null}; may be empty if the account has no images.
     * @throws RuntimeException if the Cloudinary Admin API call fails.
     */
    @SuppressWarnings("unchecked")
    public Map<String, CloudinaryAsset> fetchAll() {
        log.info("Loading Cloudinary assets...");

        Map<String, CloudinaryAsset> assetMap = new HashMap<>();
        String nextCursor = null;

        do {
            try {
                // Build params map. next_cursor is only added when paginating (non-null)
                // because passing an explicit null key can confuse the underlying HTTP client.
                Map<String, Object> params = new HashMap<>();
                params.put("resource_type", "image");
                params.put("max_results", 500);
                if (nextCursor != null) {
                    params.put("next_cursor", nextCursor);
                }

                Map<?, ?> response = cloudinary.api().resources(params);

                List<Map<String, Object>> resources =
                        (List<Map<String, Object>>) response.get("resources");

                if (resources != null) {
                    for (Map<String, Object> resource : resources) {
                        String publicId         = (String) resource.get("public_id");
                        String secureUrl        = (String) resource.get("secure_url");
                        String originalFilename = (String) resource.get("original_filename");

                        if (publicId == null || secureUrl == null || originalFilename == null) {
                            log.warn("Skipping asset with missing fields: public_id={}, original_filename={}",
                                    publicId, originalFilename);
                            continue;
                        }

                        // original_filename is already the clean stem (e.g. "tsh11").
                        // If two uploads share the same original_filename, the last one wins;
                        // in practice each product image has a unique name.
                        assetMap.put(originalFilename, new CloudinaryAsset(secureUrl, publicId));
                    }
                }

                // Advance to the next page, or null → loop exits.
                nextCursor = (String) response.get("next_cursor");

            } catch (Exception e) {
                log.error("Failed to fetch Cloudinary assets page: {}", e.getMessage(), e);
                throw new RuntimeException("Cloudinary Admin API call failed during seeding. " +
                        "Verify CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY and CLOUDINARY_API_SECRET " +
                        "are set correctly in your environment.", e);
            }

        } while (nextCursor != null);

        log.info("Found {} images.", assetMap.size());
        log.info("Mapped {} images.", assetMap.size());

        return assetMap;
    }
}
