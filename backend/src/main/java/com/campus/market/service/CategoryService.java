package com.campus.market.service;

import com.campus.market.vo.CategoryVO;

import java.util.List;

/**
 * Read-only category service used by goods publishing and filtering.
 */
public interface CategoryService {
    List<CategoryVO> listEnabledCategories();
}

