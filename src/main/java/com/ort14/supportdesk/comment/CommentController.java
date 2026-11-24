package com.ort14.supportdesk.comment;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ort14.supportdesk.auth.CurrentUserProvider;
import com.ort14.supportdesk.comment.CommentDtos.CommentResponse;
import com.ort14.supportdesk.comment.CommentDtos.CreateCommentRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tickets/{ticketId}/comments")
@Tag(name = "Comentarios")
public class CommentController {

    private final CommentService commentService;
    private final CurrentUserProvider currentUser;

    public CommentController(CommentService commentService, CurrentUserProvider currentUser) {
        this.commentService = commentService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "Comentarios de una incidencia (los clientes no ven las notas internas)")
    public List<CommentResponse> list(@PathVariable Long ticketId) {
        return commentService.list(ticketId, currentUser.get());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Añade un comentario o una nota interna")
    public CommentResponse add(@PathVariable Long ticketId, @Valid @RequestBody CreateCommentRequest request) {
        return commentService.add(ticketId, request, currentUser.get());
    }
}
