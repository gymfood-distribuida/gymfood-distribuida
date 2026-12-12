package com.gymfood.notifications.domain.port.in;

import com.gymfood.notifications.domain.model.InvitationDispatchResult;

/** Caso de uso para despachar invitaciones internas hacia el canal webhook. */
public interface DispatchInvitationUseCase {
    InvitationDispatchResult dispatch(DispatchInvitationCommand command);
}
