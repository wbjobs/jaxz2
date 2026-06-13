package com.hly.july.auth.config;

import com.google.common.collect.Maps;

import com.hly.july.common.auth.entity.LoginUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.common.DefaultOAuth2AccessToken;
import org.springframework.security.oauth2.common.OAuth2AccessToken;
import org.springframework.security.oauth2.provider.OAuth2Authentication;
import org.springframework.security.oauth2.provider.token.TokenEnhancer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Map;

/**
 * @author Linyuan Hou
 * @date 2021/3/16 14:58
 * JWT内容增强器，将用户角色集合和权限列表注入额外claims。
 * 与JwtAccessTokenConverter配合，由TokenEnhancerChain按顺序装配：
 * 先由本增强器填充业务claims，再由JwtAccessTokenConverter完成RSA签名。
 */
@Slf4j
public class JwtTokenEnhancer implements TokenEnhancer {
    private DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public OAuth2AccessToken enhance(OAuth2AccessToken accessToken, OAuth2Authentication authentication) {
        final Map<String, Object> additionalInfo = Maps.newHashMap();
        if(authentication.getPrincipal() instanceof String){
            // 如果不是密码模式登陆的没有用户信息 所以不用定制token
            return accessToken;
        }
        LoginUser user = (LoginUser) authentication.getPrincipal();
        log.info("JwtTokenEnhancer  loginUser:"+user.toString());
        additionalInfo.put("userId", user.getUserId());
        additionalInfo.put("account", user.getAccount());
        additionalInfo.put("status", user.getStatus());
        additionalInfo.put("createTime", df.format(LocalDateTime.now()));
        // 注入角色集合和权限列表到JWT额外claims
        additionalInfo.put("roles", new ArrayList<>(user.getRoles()));
        additionalInfo.put("permissions", new ArrayList<>(user.getPermissions()));
        ((DefaultOAuth2AccessToken) accessToken).setAdditionalInformation(additionalInfo);
        return accessToken;
    }
}
