package com.campus.lostfound.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {

    public record LoginReq(@NotBlank String username, @NotBlank String password) {
    }

    public record RegisterReq(@NotBlank @Size(min = 3, max = 50) String username,
                              @NotBlank @Size(min = 6, max = 50) String password,
                              String nickname, String studentNo, String realName, String college) {
    }

    public record VerifyReq(@NotBlank String studentNo, @NotBlank String realName, String college) {
    }

    public record ItemReq(Long categoryId, Long locationId,
                          @NotBlank @Size(max = 120) String title,
                          String description, LocalDateTime time, String contact,
                          String storagePlace, List<String> images) {
    }

    public record ClaimReq(@NotNull Long foundItemId, Long lostItemId, Long matchId,
                           @Size(max = 500) String message,
                           @Size(max = 3, message = "最多上传 3 张凭证图片") List<String> evidenceImages) {
    }

    public record ReviewReq(@NotBlank String result, String comment) {
    }

    public record AppointmentReq(@NotNull Long claimId, Long locationId,
                                 @NotNull LocalDateTime appointTime, String remark) {
    }

    public record StatusReq(@NotBlank String status) {
    }

    public record HandoverReq(@NotBlank String code) {
    }

    public record MessageReq(@NotNull Long toUserId, @NotBlank @Size(max = 1000) String content) {
    }

    public record ReportReq(@NotBlank String itemType, @NotNull Long itemId,
                            @NotBlank String reason, String detail) {
    }

    public record DisputeReq(@NotBlank String reason) {
    }

    public record MatchRunReq(Long lostItemId, Long foundItemId) {
    }

    public record CategoryReq(@NotBlank String name, Long parentId, String icon, Integer sortOrder) {
    }

    public record LocationReq(@NotBlank String name, String building, Double latitude,
                              Double longitude, String campus) {
    }

    public record QuestionReq(@NotBlank String itemType, @NotNull Long itemId,
                              @NotBlank String question, @NotBlank String answer, Integer maxAttempts) {
    }

    public record AnswerReq(@NotBlank String answer) {
    }
}
