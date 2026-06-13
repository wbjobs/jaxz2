package com.hly.july.common.db.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 分类树节点DTO
 * <p>
 * 用于将扁平化的分类数据递归组装为多级树形结构
 * </p>
 *
 * @author Linyuan Hou
 * @since 2026-06-13
 */
@Data
public class TreeNode implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 节点ID (对应 category_id)
     */
    private String id;

    /**
     * 节点名称 (对应 category_name)
     */
    private String name;

    /**
     * 父节点ID, 根节点为null
     */
    private String parentId;

    /**
     * 层级: 1=主分类, 2=子分类
     */
    private Integer level;

    /**
     * 分类类型: 1=VIDEO 等
     */
    private Integer type;

    /**
     * 子节点列表
     */
    private List<TreeNode> children;
}
