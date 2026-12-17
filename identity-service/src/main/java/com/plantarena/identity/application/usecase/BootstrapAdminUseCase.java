package com.plantarena.identity.application.usecase;


public interface BootstrapAdminUseCase {

    void ensureAdmin(String email, String password, String displayName);
}
