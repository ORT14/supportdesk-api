package com.ort14.supportdesk.comment;

import java.time.Instant;

import com.ort14.supportdesk.user.UserDtos.UserSummary;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CommentDtos {

    private CommentDtos() {
    }

    /**
     * @param internal opcional; si no se envía se considera un comentario público
     */
    public record CreateCommentRequest(
            @NotBlank @Size(max = 5000) String body,
            Boolean internal) {

        public boolean isInternal() {
            return Boolean.TRUE.equals(internal);
        }
    }

    public record CommentResponse(
            Long id,
            String body,
            boolean internal,
            UserSummary author,
            Instant createdAt) {

        public static CommentResponse from(Comment comment) {
            return new CommentResponse(comment.getId(), comment.getBody(), comment.isInternal(),
                    UserSummary.from(comment.getAuthor()), comment.getCreatedAt());
        }
    }
}
