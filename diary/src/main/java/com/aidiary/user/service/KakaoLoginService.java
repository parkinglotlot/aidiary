package com.aidiary.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import com.aidiary.user.dto.KakaoTokenDTO;
import com.aidiary.user.dto.KakaoUserDTO;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class KakaoLoginService {

    private final RestClient restClient = RestClient.create();
    
    @Value("${kakao.client-id}")
    private String clientId;

    @Value("${kakao.client-secret}")
    private String clientSecret;

    @Value("${kakao.redirect-uri}")
    private String redirectUri;

    @Value("${kakao.token-url}")
    private String tokenUrl;

    @Value("${kakao.user-info-url}")
    private String userInfoUrl;

    // 1. Access Token  발급
    public KakaoTokenDTO getAccessToken(String code){
        
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();

        params.add("grant_type", "authorization_code");
        params.add("client_id", clientId);
        params.add("client_secret", clientSecret);
        params.add("redirect_uri", redirectUri);
        params.add("code", code);

        KakaoTokenDTO  response = restClient
        .post()
        .uri(tokenUrl)
        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .body(params)
        .retrieve()
        .body(KakaoTokenDTO.class);

        if(response == null 
            || response.getAccessToken() == null
            || response.getAccessToken().isBlank()){
                throw new IllegalStateException("카카오 토큰 발급 실패");
            }

        return response;
    }

    // 2. 카카오 사용자 정보 조회
    public KakaoUserDTO getUserInfo(String accessToken){

        if(accessToken == null || accessToken.isBlank()){
            throw new IllegalArgumentException("AccessToken이 존재하지 않습니다.");
        }

        KakaoUserDTO response = restClient.get()
        .uri(userInfoUrl)
        .headers(headers -> headers.setBearerAuth(accessToken))
        .retrieve()
        .body(KakaoUserDTO.class);

        if(response == null || response.getId() == null){
            throw new IllegalStateException("카카오 사용자 정보 조회 실패");
        }

        return response;
    }
}
