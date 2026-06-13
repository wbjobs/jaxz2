package com.hly.july.auth.controller;

import com.hly.july.common.core.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.provider.ClientDetails;
import org.springframework.security.oauth2.provider.client.BaseClientDetails;
import org.springframework.security.oauth2.provider.client.JdbcClientDetailsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * OAuth2 客户端注册信息(ClientDetails)管理接口，提供增删改查能力。
 * 仅 ADMIN 权限可访问。
 *
 * @author Linyuan Hou
 * @date 2026/6/13
 */
@Slf4j
@RestController
@RequestMapping("/clients")
@PreAuthorize("hasAuthority('ADMIN')")
public class ClientDetailsController {

    @Autowired
    private JdbcClientDetailsService clientDetailsService;

    /**
     * 新增客户端
     */
    @PostMapping
    public Result<Void> addClient(@RequestBody BaseClientDetails clientDetails) {
        log.info("add client:{}", clientDetails.getClientId());
        clientDetailsService.addClientDetails(clientDetails);
        return Result.success();
    }

    /**
     * 查询全部客户端
     */
    @GetMapping
    public Result<List<ClientDetails>> listClients() {
        return Result.success(clientDetailsService.listClientDetails());
    }

    /**
     * 根据 clientId 查询单个客户端
     */
    @GetMapping("/{clientId}")
    public Result<ClientDetails> getClient(@PathVariable String clientId) {
        return Result.success(clientDetailsService.loadClientByClientId(clientId));
    }

    /**
     * 更新客户端(不含密钥，密钥请使用 /{clientId}/secret 接口)
     */
    @PutMapping("/{clientId}")
    public Result<Void> updateClient(@PathVariable String clientId,
                                     @RequestBody BaseClientDetails clientDetails) {
        log.info("update client:{}", clientId);
        clientDetails.setClientId(clientId);
        clientDetailsService.updateClientDetails(clientDetails);
        return Result.success();
    }

    /**
     * 更新客户端密钥
     */
    @PutMapping("/{clientId}/secret")
    public Result<Void> updateClientSecret(@PathVariable String clientId,
                                           @RequestParam String secret) {
        log.info("update client secret:{}", clientId);
        clientDetailsService.updateClientSecret(clientId, secret);
        return Result.success();
    }

    /**
     * 删除客户端
     */
    @DeleteMapping("/{clientId}")
    public Result<Void> deleteClient(@PathVariable String clientId) {
        log.info("delete client:{}", clientId);
        clientDetailsService.removeClientDetails(clientId);
        return Result.success();
    }
}
