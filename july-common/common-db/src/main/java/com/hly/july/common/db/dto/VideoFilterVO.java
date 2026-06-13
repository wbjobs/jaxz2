package com.hly.july.common.db.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;
import java.util.List;

/**
 * 视频多条件筛选查询DTO
 * 支持按分类、标签、作者、时长范围、发布日期范围组合过滤
 *
 * @author Linyuan Hou
 * @since 2021-07-18
 */
@Data
public class VideoFilterVO {

    /**
     * 作者ID，精确匹配 author_id
     */
    private String authorId;

    /**
     * 主分类ID，精确匹配 category_main
     */
    private String categoryMain;

    /**
     * 子分类ID，精确匹配 category_sub
     */
    private String categorySub;

    /**
     * 标签ID列表，用于CSV格式的tags字段过滤
     */
    private List<String> tagIdList;

    /**
     * 标签匹配模式: true=AND(所有标签都必须匹配), false=OR(匹配任意一个标签即可)
     * 默认为true(AND模式)
     */
    private Boolean tagMatchAll;

    /**
     * 视频时长下限(秒)，video_time_duration >= durationMin
     */
    private Long durationMin;

    /**
     * 视频时长上限(秒)，video_time_duration <= durationMax
     */
    private Long durationMax;

    /**
     * 发布日期起始，gmt_push >= gmtPushStart
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date gmtPushStart;

    /**
     * 发布日期截止，gmt_push <= gmtPushEnd
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date gmtPushEnd;

    /**
     * 视频状态列表，IN过滤 status
     */
    private List<Integer> statusList;

    /**
     * 视频类型列表，IN过滤 type
     */
    private List<Integer> typeList;

    /**
     * 排序字段(数据库列名)，如 "gmt_push", "video_time_duration", "view"
     */
    private String orderByColumn;

    /**
     * 是否降序: true=DESC, false=ASC，默认DESC
     */
    private Boolean isDesc;

    /**
     * 当前页码，默认1
     */
    private Long pageNum;

    /**
     * 每页大小，默认10
     */
    private Long pageSize;
}
