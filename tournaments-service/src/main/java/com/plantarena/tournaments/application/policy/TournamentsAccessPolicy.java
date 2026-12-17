package com.plantarena.tournaments.application.policy;

import com.plantarena.tournaments.application.InvitationNotFoundException;
import com.plantarena.tournaments.application.TournamentNotFoundException;
import com.plantarena.shared.security.AccessDeniedException;
import com.plantarena.shared.security.AppRole;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.NotIdentifiedException;
import com.plantarena.tournaments.domain.Invitation;
import com.plantarena.tournaments.domain.Tournament;

public final class TournamentsAccessPolicy {

    private TournamentsAccessPolicy() {
    }

    public static void requireIdentified(CurrentActor actor) {
        if (actor == null || actor.isGuest()) {
            throw new NotIdentifiedException(
                "Требуется идентифицированный пользователь");
        }
    }

    public static void requireModeratorOrAdmin(CurrentActor actor) {
        requireIdentified(actor);
        if (!actor.hasRole(AppRole.MODERATOR) && !actor.hasRole(AppRole.ADMIN)) {
            throw new AccessDeniedException("Действие доступно модератору или администратору");
        }
    }

    public static void requireAdmin(CurrentActor actor) {
        requireIdentified(actor);
        if (!actor.hasRole(AppRole.ADMIN)) {
            throw new AccessDeniedException("Действие доступно администратору");
        }
    }

    public static void requireOrganizer(CurrentActor actor, Tournament tournament) {
        requireIdentified(actor);
        if (actor.userId().equals(tournament.creatorId()) || actor.hasRole(AppRole.ADMIN)) {
            return;
        }
        throw new AccessDeniedException("Действие доступно организатору турнира");
    }

    public static void requireAddressee(CurrentActor actor, Invitation invitation) {
        requireIdentified(actor);
        if (actor.userId().equals(invitation.userId())) {
            return;
        }
        throw new InvitationNotFoundException(
            "Приглашение не найдено: " + invitation.id());
    }

    public static void requireTournamentViewer(CurrentActor actor, Tournament tournament,
                                               boolean visibleBeyondOrganizer) {
        requireIdentified(actor);
        if (actor.userId().equals(tournament.creatorId()) || actor.hasRole(AppRole.ADMIN)
                || visibleBeyondOrganizer) {
            return;
        }
        throw new TournamentNotFoundException("Турнир не найден: " + tournament.id());
    }
}
