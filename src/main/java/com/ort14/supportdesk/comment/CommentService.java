package com.ort14.supportdesk.comment;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ort14.supportdesk.comment.CommentDtos.CommentResponse;
import com.ort14.supportdesk.comment.CommentDtos.CreateCommentRequest;
import com.ort14.supportdesk.common.BusinessRuleException;
import com.ort14.supportdesk.ticket.Ticket;
import com.ort14.supportdesk.ticket.TicketService;
import com.ort14.supportdesk.user.User;
import com.ort14.supportdesk.user.UserRepository;

@Service
@Transactional
public class CommentService {

    private final CommentRepository comments;
    private final TicketService ticketService;
    private final UserRepository users;

    public CommentService(CommentRepository comments, TicketService ticketService, UserRepository users) {
        this.comments = comments;
        this.ticketService = ticketService;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> list(Long ticketId, User actor) {
        Ticket ticket = ticketService.requireVisible(ticketId, actor);
        List<Comment> result = actor.isStaff()
                ? comments.findByTicketIdOrderByCreatedAtAscIdAsc(ticket.getId())
                : comments.findByTicketIdAndInternalFalseOrderByCreatedAtAscIdAsc(ticket.getId());
        return result.stream().map(CommentResponse::from).toList();
    }

    public CommentResponse add(Long ticketId, CreateCommentRequest request, User actor) {
        Ticket ticket = ticketService.requireVisible(ticketId, actor);
        if (request.isInternal() && !actor.isStaff()) {
            throw new AccessDeniedException("Solo el equipo de soporte puede añadir notas internas");
        }
        if (ticket.getStatus().isFinal()) {
            throw new BusinessRuleException("No se pueden añadir comentarios a una incidencia " + ticket.getStatus());
        }
        Comment comment = new Comment(ticket, users.getReferenceById(actor.getId()),
                request.body().trim(), request.isInternal());
        return CommentResponse.from(comments.save(comment));
    }
}
