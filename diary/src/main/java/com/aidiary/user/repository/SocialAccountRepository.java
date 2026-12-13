package com.aidiary.user.repository;

import org.springframework.stereotype.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.aidiary.user.repository.*;
import com.aidiary.user.enumeration.LoginProvider;
import com.aidiary.user.jpa.SocialAccount;

@Repository
public interface SocialAccountRepository extends JpaRepository<SocialAccount, Long> {

    Optional<SocialAccount> findByProviderAndProviderId(LoginProvider loginProvider, String providerId);
}
