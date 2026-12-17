package com.plantarena.tournaments.application.gateway;

import java.util.UUID;


public interface ParticipantDirectoryGateway {

    boolean isKnownUser(UUID userId);
}
