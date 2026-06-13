package com.hly.july.common.db.dto;

import com.hly.july.common.db.entity.Category;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * <p>
 * 分类树形结构节点，基于 category 表的 level 与 type 字段递归组装。
 * </p>
 *
 * @author Linyuan Hou
 * @since 2026-06-13
 */
@Data
public class TreeNode {

    private String categoryId;

    private String categoryName;

    private Integer level;

    private Integer type;

    private List<TreeNode> children;

    /**
     * 将扁平的 category 列表按 type 分组、按 level 逐层递归组装为多级树。
     * category 表无 parentId，子层按 type+level 归组挂载到上一层节点。
     *
     * @param categories 扁平分类数据
     * @return 多棵分类树的根节点列表（按 type 升序）
     */
    public static List<TreeNode> buildTree(List<Category> categories) {
        List<TreeNode> roots = new ArrayList<>();
        if (categories == null || categories.isEmpty()) {
            return roots;
        }
        // 按 type 分组，TreeMap 保证 type 升序输出；跳过缺失 level/type 的脏数据
        Map<Integer, List<Category>> categoriesByType = new TreeMap<>();
        for (Category category : categories) {
            if (category == null || category.getType() == null || category.getLevel() == null) {
                continue;
            }
            categoriesByType.computeIfAbsent(category.getType(), key -> new ArrayList<>()).add(category);
        }
        for (List<Category> sameTypeCategories : categoriesByType.values()) {
            roots.addAll(buildSingleTypeTree(sameTypeCategories));
        }
        return roots;
    }

    /**
     * 组装同一 type 下的子树：按 level 升序分层，深层节点作为上一层节点的 children。
     */
    private static List<TreeNode> buildSingleTypeTree(List<Category> sameTypeCategories) {
        // 按 level 分组，TreeMap 保证 level 升序
        Map<Integer, List<Category>> categoriesByLevel = new TreeMap<>();
        for (Category category : sameTypeCategories) {
            categoriesByLevel.computeIfAbsent(category.getLevel(), key -> new ArrayList<>()).add(category);
        }
        List<Integer> levels = new ArrayList<>(categoriesByLevel.keySet());
        // 自底向上构建：先建最深层，再将其作为上一层节点的 children
        List<TreeNode> childLayer = null;
        List<TreeNode> currentLayer = null;
        for (int i = levels.size() - 1; i >= 0; i--) {
            currentLayer = new ArrayList<>();
            for (Category category : categoriesByLevel.get(levels.get(i))) {
                TreeNode node = toNode(category);
                node.setChildren(childLayer != null ? childLayer : new ArrayList<>());
                currentLayer.add(node);
            }
            childLayer = currentLayer;
        }
        // 最顶层（最小 level）即为该 type 的根节点列表
        return currentLayer != null ? currentLayer : new ArrayList<>();
    }

    private static TreeNode toNode(Category category) {
        TreeNode node = new TreeNode();
        node.setCategoryId(category.getCategoryId());
        node.setCategoryName(category.getCategoryName());
        node.setLevel(category.getLevel());
        node.setType(category.getType());
        return node;
    }
}
