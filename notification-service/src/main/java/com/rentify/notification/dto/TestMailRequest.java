package com.rentify.notification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Corps de POST /api/notifications/test. */
public record TestMailRequest(@NotBlank @Email String destinataire) { }
