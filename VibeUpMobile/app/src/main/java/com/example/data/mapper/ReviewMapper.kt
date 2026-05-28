package com.example.data.mapper

import com.example.data.api.ReviewResponseDto
import com.example.data.api.UserSummaryDto
import com.example.data.api.ApiConfig
import com.example.domain.model.Review
import com.example.domain.model.UserSummary

fun UserSummaryDto.toDomain() = UserSummary(
    id = id,
    fullName = fullName,
    avatarUrl = ApiConfig.resolveNullableMediaUrl(avatarUrl)
)

fun ReviewResponseDto.toDomain() = Review(
    id = id,
    reviewerUserId = reviewerUserId,
    reviewedUserId = reviewedUserId,
    venueId = venueId,
    eventId = eventId,
    rating = rating,
    comment = comment,
    reviewerUser = reviewerUser.toDomain(),
    createdAt = createdAt
)
