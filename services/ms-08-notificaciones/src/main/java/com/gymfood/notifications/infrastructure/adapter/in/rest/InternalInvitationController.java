package com.gymfood.notifications.infrastructure.adapter.in.rest;

import com.gymfood.notifications.domain.model.InvitationDispatchResult;
import com.gymfood.notifications.domain.port.in.DispatchInvitationCommand;
import com.gymfood.notifications.domain.port.in.DispatchInvitationUseCase;
import com.gymfood.notifications.infrastructure.adapter.in.rest.dto.InvitationDispatchRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Adaptador REST interno protegido por {@code InternalServiceKeyFilter}.
 */
@RestController
@RequestMapping("/api/internal/invitations")
public class InternalInvitationController {

    private final DispatchInvitationUseCase dispatchInvitation;

    public InternalInvitationController(DispatchInvitationUseCase dispatchInvitation) {
        this.dispatchInvitation = dispatchInvitation;
    }

    @PostMapping("/dispatch")
    public InvitationDispatchResult dispatch(@Valid @RequestBody InvitationDispatchRequest request) {
        return dispatchInvitation.dispatch(new DispatchInvitationCommand(
                request.recipientEmail(),
                request.role(),
                request.invitationLink(),
                request.expiresAt()
        ));
    }
}
