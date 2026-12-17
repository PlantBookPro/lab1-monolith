package com.plantarena.tournaments.application.gateway;


public interface AbuseSignals {

    void signal(String action, String details);
}
