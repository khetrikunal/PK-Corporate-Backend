package com.pkcorporate.service;

/**
 * Immutable value type representing a single Cloudinary image asset.
 *
 * <p>Instances are produced by {@link CloudinaryAssetService#fetchAll()} and consumed
 * by {@link com.pkcorporate.config.ProductSeeder} to populate {@code ProductImage} rows
 * with production-ready URLs instead of local {@code /src/assets/} paths.</p>
 *
 * @param secureUrl  The HTTPS URL returned by Cloudinary (secure_url field).
 *                   Always starts with {@code https://res.cloudinary.com/}.
 * @param publicId   The Cloudinary public identifier (public_id field).
 *                   Used for future delete / transform operations.
 */
public record CloudinaryAsset(String secureUrl, String publicId) {}
