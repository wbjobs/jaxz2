package com.hly.july.auth.controller;

import com.hly.july.common.core.result.Result;
import com.hly.july.common.core.result.ResultCode;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.provider.ClientDetails;
import org.springframework.security.oauth2.provider.NoSuchClientException;
import org.springframework.security.oauth2.provider.client.BaseClientDetails;
import org.springframework.security.oauth2.provider.client.JdbcClientDetailsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * OAuth2客户端注册信息管理REST API
 * 支持ClientDetails的增删改查操作
 *
 * @author Linyuan Hou
 * @date 2026/6/13
 */
@Slf4j
@RestController
@RequestMapping("/clients")
@PreAuthorize("hasRole('ADMIN')")
public class ClientDetailsController {

    @Autowired
    private JdbcClientDetailsService clientDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * 创建新的OAuth2客户端
     */
    @PostMapping
    public Result<ClientDetails> createClient(@RequestBody BaseClientDetails clientDetails) {
        log.info("Create client request: clientId={}", clientDetails.getClientId());
        if (StringUtils.isBlank(clientDetails.getClientId())) {
            return Result.failure(ResultCode.API_VALIDATION_ERROR, "clientId不能为空");
        }
        try {
            // 检查客户端是否已存在
            try {
                clientDetailsService.loadClientByClientId(clientDetails.getClientId());
                return Result.failure(ResultCode.API_DUPLICATE_DATA, "clientId已存在");
            } catch (Exception ignored) {
                // 客户端不存在，可以继续创建
            }

            // 加密客户端密钥
            if (StringUtils.isNotBlank(clientDetails.getClientSecret())) {
                clientDetails.setClientSecret(passwordEncoder.encode(clientDetails.getClientSecret()));
            }

            clientDetailsService.addClientDetails(clientDetails);
            ClientDetails created = clientDetailsService.loadClientByClientId(clientDetails.getClientId());
            log.info("Client created successfully: clientId={}", clientDetails.getClientId());
            return Result.success("客户端创建成功", created);
        } catch (Exception e) {
            log.error("Create client failed: {}", e.getMessage(), e);
            return Result.failure(ResultCode.API_DB_FAIL, "创建客户端失败: " + e.getMessage());
        }
    }

    /**
     * 获取所有OAuth2客户端列表
     */
    @GetMapping
    public Result<List<ClientDetails>> listClients() {
        log.info("List all clients");
        try {
            List<ClientDetails> clientDetailsList = clientDetailsService.listClientDetails();
            return Result.success(clientDetailsList);
        } catch (Exception e) {
            log.error("List clients failed: {}", e.getMessage(), e);
            return Result.failure(ResultCode.API_DB_FAIL, "查询客户端列表失败");
        }
    }

    /**
     * 根据clientId获取客户端详情
     */
    @GetMapping("/{clientId}")
    public Result<ClientDetails> getClient(@PathVariable String clientId) {
        log.info("Get client detail: clientId={}", clientId);
        if (StringUtils.isBlank(clientId)) {
            return Result.failure(ResultCode.API_VALIDATION_ERROR, "clientId不能为空");
        }
        try {
            ClientDetails clientDetails = clientDetailsService.loadClientByClientId(clientId);
            return Result.success(clientDetails);
        } catch (Exception e) {
            log.error("Get client detail failed: clientId={}", clientId, e);
            return Result.failure(ResultCode.API_NOT_FOUND, "客户端不存在");
        }
    }

    /**
     * 更新OAuth2客户端信息
     */
    @PutMapping("/{clientId}")
    public Result<ClientDetails> updateClient(@PathVariable String clientId,
                                              @RequestBody BaseClientDetails clientDetails) {
        log.info("Update client request: clientId={}", clientId);
        if (StringUtils.isBlank(clientId)) {
            return Result.failure(ResultCode.API_VALIDATION_ERROR, "clientId不能为空");
        }
        try {
            // 检查客户端是否存在
            clientDetailsService.loadClientByClientId(clientId);

            clientDetails.setClientId(clientId);
            // 如果传入了新的密钥，则加密；否则保持原样
            if (StringUtils.isNotBlank(clientDetails.getClientSecret())
                    && !clientDetails.getClientSecret().startsWith("$2a$")) {
                clientDetails.setClientSecret(passwordEncoder.encode(clientDetails.getClientSecret()));
            }

            clientDetailsService.updateClientDetails(clientDetails);
            ClientDetails updated = clientDetailsService.loadClientByClientId(clientId);
            log.info("Client updated successfully: clientId={}", clientId);
            return Result.success("客户端更新成功", updated);
        } catch (NoSuchClientException e) {
            log.error("Client not found: clientId={}", clientId);
            return Result.failure(ResultCode.API_NOT_FOUND, "客户端不存在");
        } catch (Exception e) {
            log.error("Update client failed: clientId={}", clientId, e);
            return Result.failure(ResultCode.API_DB_FAIL, "更新客户端失败: " + e.getMessage());
        }
    }

    /**
     * 删除OAuth2客户端
     */
    @DeleteMapping("/{clientId}")
    public Result<String> deleteClient(@PathVariable String clientId) {
        log.info("Delete client request: clientId={}", clientId);
        if (StringUtils.isBlank(clientId)) {
            return Result.failure(ResultCode.API_VALIDATION_ERROR, "clientId不能为空");
        }
        try {
            // 检查客户端是否存在
            clientDetailsService.loadClientByClientId(clientId);

            clientDetailsService.removeClientDetails(clientId);
            log.info("Client deleted successfully: clientId={}", clientId);
            return Result.success("客户端删除成功", clientId);
        } catch (NoSuchClientException e) {
            log.error("Client not found: clientId={}", clientId);
            return Result.failure(ResultCode.API_NOT_FOUND, "客户端不存在");
        } catch (Exception e) {
            log.error("Delete client failed: clientId={}", clientId, e);
            return Result.failure(ResultCode.API_DB_FAIL, "删除客户端失败: " + e.getMessage());
        }
    }
}
