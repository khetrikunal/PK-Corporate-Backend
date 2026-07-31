package com.pkcorporate.config;

import com.pkcorporate.entity.ProductImage;
import com.pkcorporate.entity.TShirtProduct;
import com.pkcorporate.repository.TShirtProductRepository;
import com.pkcorporate.service.CloudinaryAsset;
import com.pkcorporate.service.CloudinaryAssetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Seeds the default T-shirt product catalog on first boot using Cloudinary-hosted images.
 *
 * <h3>How image resolution works</h3>
 * <ol>
 *   <li>On startup, {@link CloudinaryAssetService#fetchAll()} calls the Cloudinary Admin API
 *       and returns every uploaded image keyed by its {@code original_filename} (e.g. {@code tsh11}).</li>
 *   <li>Each product is registered with a list of <em>bare filename keys</em> (no extension,
 *       no path) that must match the {@code original_filename} of the corresponding Cloudinary asset.</li>
 *   <li>For each key, the seeder looks up {@code secureUrl} and {@code publicId} from the map
 *       and stores them in {@link ProductImage}.</li>
 *   <li>If a key is not found in the Cloudinary map, a {@code WARN} is logged and that image
 *       is skipped — the product is still saved with the images that were found.</li>
 * </ol>
 *
 * <h3>Why @Transactional is on run() and NOT on a private helper</h3>
 * Spring AOP creates a proxy around the bean. Proxy interception only works on public methods.
 * {@code @Transactional} on a private method is silently IGNORED — Spring never wraps it in a
 * transaction, so any lazy collection access after {@code findByProductCode()} would trigger a
 * {@code LazyInitializationException} because the JPA session would be closed.
 *
 * <p>The solution used here:</p>
 * <ul>
 *   <li>Replace {@code p.getImages().isEmpty()} with
 *       {@code productRepository.countImagesByProductCode(code)} which fires a COUNT SQL
 *       directly — zero lazy-loading in Java.</li>
 *   <li>Keep {@code @Transactional} on the public {@code run()} method so every
 *       {@code findByProductCode()} + {@code save()} pair shares the same session.</li>
 * </ul>
 */
@Component
@Order(1)                   // Must run BEFORE CloudinaryImageMigration (@Order(2))
@RequiredArgsConstructor
@Slf4j
public class ProductSeeder implements CommandLineRunner {

    private final TShirtProductRepository productRepository;
    private final CloudinaryAssetService  cloudinaryAssetService;
    private final Environment             environment;

    @Override
    @Transactional          // PUBLIC method: Spring AOP CAN proxy this
    public void run(String... args) {

        boolean seedEnabled = Boolean.parseBoolean(environment.getProperty("SEED_ENABLED", "true"));
        if (!seedEnabled) {
            log.info("ProductSeeder skipped (SEED_ENABLED=false)");
            return;
        }

        log.info("Checking and seeding default T-shirt products and images...");

        // ── Fetch all Cloudinary assets once, upfront ────────────────────────────────────────
        // CloudinaryAssetService.fetchAll() handles pagination internally.
        // The map is keyed by original_filename (e.g. "tsh11") → CloudinaryAsset(secureUrl, publicId).
        Map<String, CloudinaryAsset> cloudinaryAssets = cloudinaryAssetService.fetchAll();

        log.info("Seeding products...");

        // ── TSH-001: Classic Round Neck Tee ──────────────────────────────────────────────────
        seedProductWithImages(
            "TSH-001", "Classic Round Neck Tee",
            "Premium 180 GSM combed cotton, pre-shrunk, double-needle stitching for everyday corporate use.",
            "Round Neck", "Cotton", "180 GSM", "Round Neck", "Half Sleeve",
            10, new BigDecimal("150.00"), "Generic",
            Arrays.asList("#FFFFFF", "#000000", "#1a1a2e", "#E10600", "#2563eb", "#16a34a", "#d97706"),
            Arrays.asList("XS", "S", "M", "L", "XL", "2XL", "3XL"),
            Arrays.asList("Screen Print", "DTF", "Embroidery", "Sublimation"),
            List.of("tsh11", "tsh12", "tsh13", "tsh14", "tsh15"),
            cloudinaryAssets
        );

        // ── TSH-002: Classic Polo Tee ─────────────────────────────────────────────────────────
        seedProductWithImages(
            "TSH-002", "Classic Polo Tee",
            "Corporate-grade pique fabric with 3-button placket and ribbed collar. Perfect for uniforms.",
            "Polo", "Pique", "220 GSM", "Collar", "Half Sleeve",
            10, new BigDecimal("200.00"), "Generic",
            Arrays.asList("#FFFFFF", "#000000", "#1e3a5f", "#E10600", "#065f46"),
            Arrays.asList("S", "M", "L", "XL", "2XL", "3XL"),
            Arrays.asList("Embroidery", "Screen Print", "Heat Transfer"),
            List.of("tsh21", "tsh22", "tsh23", "tsh24", "tsh25"),
            cloudinaryAssets
        );

        // ── TSH-003: Classic Hoodie ───────────────────────────────────────────────────────────
        seedProductWithImages(
            "TSH-003", "Classic Hoodie",
            "320 GSM fleece inner, kangaroo pocket, adjustable drawstring hood. Ideal for winter merch.",
            "Hoodie", "Fleece", "320 GSM", "Hood", "Full Sleeve",
            10, new BigDecimal("250.00"), "Generic",
            Arrays.asList("#1a1a2e", "#000000", "#374151", "#E10600", "#7c3aed"),
            Arrays.asList("S", "M", "L", "XL", "2XL", "3XL"),
            Arrays.asList("Screen Print", "DTF", "Embroidery"),
            List.of("tsh31", "tsh32", "tsh33", "tsh34", "tsh35"),
            cloudinaryAssets
        );

        // ── TSH-004: V-Neck Premium Tee ──────────────────────────────────────────────────────
        seedProductWithImages(
            "TSH-004", "V-Neck Premium Tee",
            "Lightweight 160 GSM combed cotton, perfect for summer corporate events and college wear.",
            "V-Neck", "Cotton", "160 GSM", "V-Neck", "Half Sleeve",
            10, new BigDecimal("350.00"), "Generic",
            Arrays.asList("#FFFFFF", "#000000", "#E10600", "#6366f1", "#ec4899"),
            Arrays.asList("XS", "S", "M", "L", "XL", "2XL"),
            Arrays.asList("DTF", "Sublimation", "Screen Print"),
            List.of("tsh41", "tsh42", "tsh43", "tsh44", "tsh45"),
            cloudinaryAssets
        );

        // ── TSH-005: Heavyweight Cotton Tee ──────────────────────────────────────────────────
        seedProductWithImages(
            "TSH-005", "Heavyweight Cotton Tee",
            "60/40 cotton-poly blend for durability and comfort. Ideal for uniforms and year-round use.",
            "Round Neck", "Cotton-Poly Blend", "200 GSM", "Round Neck", "Half Sleeve",
            10, new BigDecimal("450.00"), "Generic",
            Arrays.asList("#FFFFFF", "#000000", "#1e3a5f", "#374151", "#E10600"),
            Arrays.asList("S", "M", "L", "XL", "2XL", "3XL"),
            Arrays.asList("Screen Print", "Embroidery", "DTF"),
            List.of("tsh51", "tsh52", "tsh53", "tsh54", "tsh55"),
            cloudinaryAssets
        );

        // ── TSH-061: Dri-Fit Polo ─────────────────────────────────────────────────────────────
        seedProductWithImages(
            "TSH-061", "Dri-Fit Polo",
            "Moisture-wicking polyester for sports teams, marathons, and active corporate events.",
            "Polo", "Polyester", "140 GSM", "Round Neck", "Half Sleeve",
            10, new BigDecimal("499.00"), "Generic",
            Arrays.asList("#FFFFFF", "#000000", "#E10600", "#0ea5e9", "#16a34a", "#f59e0b"),
            Arrays.asList("XS", "S", "M", "L", "XL", "2XL"),
            Arrays.asList("Sublimation", "DTF", "Screen Print"),
            List.of("tsh611", "tsh612", "tsh613", "tsh614", "tsh615"),
            cloudinaryAssets
        );

        log.info("Seeder completed successfully.");
    }

    // ─────────────────────────────────────────────────────────────────────────────────────────
    // PRIVATE helper — intentionally NOT @Transactional (Spring AOP ignores it on private
    // methods). The enclosing run() is @Transactional, so its session spans all calls here.
    // We NEVER call p.getImages() in Java — we ask the DB directly via
    // productRepository.countImagesByProductCode(code) which fires a COUNT SQL.
    // ─────────────────────────────────────────────────────────────────────────────────────────
    private void seedProductWithImages(
            String code, String name, String desc,
            String category, String fabricType, String gsm,
            String neckType, String sleeveType,
            int moq, BigDecimal basePrice, String brand,
            List<String> colors, List<String> sizes, List<String> prints,
            List<String> imageKeys,
            Map<String, CloudinaryAsset> cloudinaryAssets) {

        // ── Step 1: Check image existence via a pure SQL COUNT — no lazy collection touched ──
        if (productRepository.countImagesByProductCode(code) > 0) {
            log.debug("Product {} already has images. Skipping.", code);
            return;
        }

        // ── Step 2: Load or create the product ───────────────────────────────────────────────
        TShirtProduct p = productRepository.findByProductCode(code).orElseGet(() -> {
            log.info("Product {} does not exist. Creating product record...", code);
            return TShirtProduct.builder()
                    .productCode(code)
                    .name(name)
                    .description(desc)
                    .category(category)
                    .fabricType(fabricType)
                    .gsm(gsm)
                    .neckType(neckType)
                    .sleeveType(sleeveType)
                    .minimumOrderQuantity(moq)
                    .basePrice(basePrice)
                    .discountPrice(null)
                    .stockQuantity(0)
                    .brand(brand)
                    .availableColors(colors)
                    .availableSizes(sizes)
                    .printTypes(prints)
                    .active(true)
                    .build();
        });

        log.info("Product {} — attaching {} image(s) from Cloudinary...", code, imageKeys.size());

        // ── Step 3: Build and attach images using Cloudinary URLs ────────────────────────────
        int sortIndex = 0;
        for (String imageKey : imageKeys) {
            CloudinaryAsset asset = cloudinaryAssets.get(imageKey);

            if (asset == null) {
                // Image was not found in Cloudinary — log and skip. Never fall back to local paths.
                log.warn("Product {} — Cloudinary asset not found for key '{}'. Skipping this image. " +
                         "Ensure the file was uploaded with original_filename matching this key.",
                         code, imageKey);
                continue;
            }

            ProductImage image = ProductImage.builder()
                    .imageUrl(asset.secureUrl())          // e.g. https://res.cloudinary.com/...
                    .cloudinaryPublicId(asset.publicId()) // e.g. tsh11_hpdmss
                    .isPrimary(sortIndex == 0)            // first resolved image is primary
                    .sortOrder(sortIndex)
                    .build();

            p.addImage(image);
            sortIndex++;
        }

        productRepository.save(p);
        log.info("Product {} saved with {} image(s).", code, sortIndex);
    }
}
