package com.ennedibank.repository.core;

import com.ennedibank.entity.core.AccountRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AccountRequestRepository extends JpaRepository<AccountRequest, Long> {

    List<AccountRequest> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<AccountRequest> findByStatusOrderByCreatedAtAsc(AccountRequest.RequestStatus status);

    boolean existsByUserIdAndStatus(Long userId, AccountRequest.RequestStatus status);

    List<AccountRequest> findAllByOrderByCreatedAtDesc();
}
