package com.ennedibank.controller;

import com.ennedibank.dto.response.ApiResponse;
import com.ennedibank.dto.response.NotificationResponse;
import com.ennedibank.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Contrôleur des notifications - /api/notifications
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Gestion des notifications utilisateur")
public class NotificationController {

    private final NotificationService notificationService;

    // GET /api/notifications  (admin → toutes)
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Toutes les notifications (admin)")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getAllNotifications() {
        return ResponseEntity.ok(ApiResponse.success("Notifications récupérées",
            notificationService.getAllNotifications()));
    }

    // GET /api/notifications/my  (client → les siennes)
    @GetMapping("/my")
    @Operation(summary = "Notifications de l'utilisateur connecté")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getMyNotifications(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Mes notifications récupérées",
            notificationService.getUserNotifications(userDetails.getUsername())));
    }

    // GET /api/notifications/count/unread
    @GetMapping("/count/unread")
    @Operation(summary = "Nombre de notifications non lues")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Compteur non lus récupéré",
            notificationService.getUnreadCount(userDetails.getUsername())));
    }

    // PUT /api/notifications/{id}/read
    @PutMapping("/{id}/read")
    @Operation(summary = "Marquer une notification comme lue")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Notification marquée comme lue",
            notificationService.markAsRead(id, userDetails.getUsername())));
    }

    // PUT /api/notifications/read-all
    @PutMapping("/read-all")
    @Operation(summary = "Marquer toutes les notifications comme lues")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        notificationService.markAllAsRead(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Toutes les notifications marquées comme lues", null));
    }

    // DELETE /api/notifications/{id}
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une notification")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        notificationService.deleteNotification(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Notification supprimée", null));
    }

    // DELETE /api/notifications/all
    @DeleteMapping("/all")
    @Operation(summary = "Supprimer toutes les notifications")
    public ResponseEntity<ApiResponse<Void>> deleteAllNotifications(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        notificationService.deleteAllNotifications(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Toutes les notifications supprimées", null));
    }
}
