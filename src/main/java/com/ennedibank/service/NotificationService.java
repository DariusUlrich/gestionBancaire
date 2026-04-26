package com.ennedibank.service;

import com.ennedibank.dto.response.NotificationResponse;
import com.ennedibank.entity.core.Notification;
import com.ennedibank.entity.core.User;
import com.ennedibank.exception.ResourceNotFoundException;
import com.ennedibank.repository.core.NotificationRepository;
import com.ennedibank.repository.core.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service de gestion des notifications utilisateur
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    // ─── Toutes les notifications (admin) ────────────────────────────────────

    public List<NotificationResponse> getAllNotifications() {
        return notificationRepository.findAll().stream()
            .map(NotificationResponse::from)
            .collect(Collectors.toList());
    }

    // ─── Notifications de l'utilisateur connecté ─────────────────────────────

    public List<NotificationResponse> getUserNotifications(String email) {
        User user = getUser(email);
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
            .stream().map(NotificationResponse::from).collect(Collectors.toList());
    }

    // ─── Compteur non lus ────────────────────────────────────────────────────

    public Map<String, Long> getUnreadCount(String email) {
        User user = getUser(email);
        long count = notificationRepository.countUnreadByUserId(user.getId());
        return Map.of("count", count);
    }

    // ─── Marquer comme lu ────────────────────────────────────────────────────

    @Transactional
    public NotificationResponse markAsRead(Long id, String email) {
        Notification notification = notificationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable : " + id));

        // Vérifier que la notification appartient à l'utilisateur
        User user = getUser(email);
        if (!notification.getUser().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Notification introuvable : " + id);
        }

        notification.setRead(true);
        Notification saved = notificationRepository.save(notification);
        return NotificationResponse.from(saved);
    }

    // ─── Tout marquer comme lu ───────────────────────────────────────────────

    @Transactional
    public void markAllAsRead(String email) {
        User user = getUser(email);
        notificationRepository.markAllAsReadByUserId(user.getId());
    }

    // ─── Supprimer une notification ──────────────────────────────────────────

    @Transactional
    public void deleteNotification(Long id, String email) {
        Notification notification = notificationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable : " + id));

        User user = getUser(email);
        if (!notification.getUser().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Notification introuvable : " + id);
        }

        notificationRepository.delete(notification);
    }

    // ─── Supprimer toutes les notifications ──────────────────────────────────

    @Transactional
    public void deleteAllNotifications(String email) {
        User user = getUser(email);
        notificationRepository.deleteAllByUserId(user.getId());
    }

    // ─── Utilitaires ─────────────────────────────────────────────────────────

    private User getUser(String email) {
        return userRepository.findByEmailAndIsDeletedFalse(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + email));
    }
}
