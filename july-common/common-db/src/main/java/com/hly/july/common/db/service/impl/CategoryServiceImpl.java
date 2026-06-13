package com.hly.july.common.db.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hly.july.common.core.constant.ContainerEnum;
import com.hly.july.common.core.constant.ContainerStatusEnum;
import com.hly.july.common.core.exception.ServiceInternalException;
import com.hly.july.common.core.result.Result;
import com.hly.july.common.db.dto.TreeNode;
import com.hly.july.common.db.entity.Category;
import com.hly.july.common.db.entity.Container;
import com.hly.july.common.db.mapper.CategoryMapper;
import com.hly.july.common.db.service.ICategoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @ClassName CategoryServiceImpl
 * @Description 分类服务实现类, 提供树形结构构建能力
 * @Author Linyuan Hou
 * @since 2026-06-13
 */
@Slf4j
@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements ICategoryService {

    @Autowired
    private ContainerServiceImpl containerService;

    @Override
    public Result<List<TreeNode>> buildCategoryTree(Integer type) throws ServiceInternalException {
        // 1. 查询分类列表, 按type筛选
        QueryWrapper<Category> categoryQuery = new QueryWrapper<>();
        categoryQuery.in(type != null, "type", type);
        List<Category> categoryList = list(categoryQuery);

        if (CollectionUtils.isEmpty(categoryList)) {
            return Result.success(new ArrayList<>());
        }

        // 2. 按level分组: level=1 主分类, level=2 子分类
        Map<Integer, List<Category>> levelMap = categoryList.stream()
                .collect(Collectors.groupingBy(Category::getLevel));
        List<Category> rootCategories = levelMap.getOrDefault(1, new ArrayList<>());
        List<Category> subCategories = levelMap.getOrDefault(2, new ArrayList<>());

        // 3. 查询所有有效的父子关系 (MAIN_CATEGORY -> SUB_CATEGORY)
        QueryWrapper<Container> containerQuery = new QueryWrapper<>();
        containerQuery.eq("container_type", ContainerEnum.MAIN_CATEGORY.getCode())
                .eq("content_type", ContainerEnum.SUB_CATEGORY.getCode())
                .in("status", ContainerStatusEnum.getVisibleStatusCodeList());
        List<Container> containers = containerService.list(containerQuery);

        // 4. 构建 parentId -> childId 映射
        Map<String, List<String>> parentChildMap = containers.stream()
                .collect(Collectors.groupingBy(
                        Container::getContainerId,
                        Collectors.mapping(Container::getContentId, Collectors.toList())
                ));

        // 5. 将子分类按categoryId索引, 便于O(1)查找
        Map<String, Category> subCategoryMap = subCategories.stream()
                .collect(Collectors.toMap(Category::getCategoryId, c -> c, (a, b) -> a));

        // 6. 递归构建树形结构
        List<TreeNode> tree = new ArrayList<>();
        for (Category root : rootCategories) {
            TreeNode rootNode = toTreeNode(root, null);
            List<String> childIds = parentChildMap.get(root.getCategoryId());
            if (CollectionUtils.isNotEmpty(childIds)) {
                buildChildren(rootNode, childIds, subCategoryMap);
            }
            tree.add(rootNode);
        }

        return Result.success(tree);
    }

    @Override
    public Result<List<TreeNode>> buildCategoryTree() throws ServiceInternalException {
        return buildCategoryTree(null);
    }

    /**
     * Category实体转换为TreeNode
     *
     * @param category 分类实体
     * @param parentId 父节点ID, 根节点传null
     * @return 树节点
     */
    private TreeNode toTreeNode(Category category, String parentId) {
        TreeNode node = new TreeNode();
        node.setId(category.getCategoryId());
        node.setName(category.getCategoryName());
        node.setParentId(parentId);
        node.setLevel(category.getLevel());
        node.setType(category.getType());
        node.setChildren(new ArrayList<>());
        return node;
    }

    /**
     * 递归构建子节点
     * <p>
     * 根据父节点的子ID列表, 从子分类映射中查找并组装为TreeNode,
     * 支持多级递归扩展
     * </p>
     *
     * @param parentNode     父节点
     * @param childIds       子节点ID列表
     * @param subCategoryMap 子分类索引 (categoryId -> Category)
     */
    private void buildChildren(TreeNode parentNode, List<String> childIds, Map<String, Category> subCategoryMap) {
        for (String childId : childIds) {
            Category child = subCategoryMap.get(childId);
            if (child != null) {
                TreeNode childNode = toTreeNode(child, parentNode.getId());
                // 递归: 查询子节点的下一级子节点 (支持多级扩展)
                List<String> grandChildIds = getVisibleChildIds(childId);
                if (CollectionUtils.isNotEmpty(grandChildIds)) {
                    buildChildren(childNode, grandChildIds, subCategoryMap);
                }
                parentNode.getChildren().add(childNode);
            }
        }
    }

    /**
     * 查询指定父节点的所有可见子节点ID
     *
     * @param parentId 父节点ID
     * @return 子节点ID列表
     */
    private List<String> getVisibleChildIds(String parentId) {
        QueryWrapper<Container> query = new QueryWrapper<>();
        query.eq("container_id", parentId)
                .in("status", ContainerStatusEnum.getVisibleStatusCodeList());
        List<Container> containers = containerService.list(query);
        if (CollectionUtils.isEmpty(containers)) {
            return new ArrayList<>();
        }
        return containers.stream()
                .map(Container::getContentId)
                .collect(Collectors.toList());
    }
}
