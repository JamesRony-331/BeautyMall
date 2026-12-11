package com.wzbc.BeautyMall.entity.VO.Category;

import lombok.Data;

import java.util.List;

@Data
public class CategoryTreeVO {
    private Long id;

    private Long parentId;

    private String categoryName;

    private Integer sortOrder;

    private Integer status;

    private List<CategoryTreeVO> children;
}
