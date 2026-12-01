package com.tecnocampus.LS2.protube_back.infrastructure.web.dto;

/** Body of {@code PUT /api/users/me}. The length rule lives in the domain ({@code User.withDescription}). */
public record ProfileUpdateRequest(String description) {
}
