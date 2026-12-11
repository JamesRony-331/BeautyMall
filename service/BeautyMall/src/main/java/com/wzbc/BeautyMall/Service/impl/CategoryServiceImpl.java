package com.wzbc.BeautyMall.Service.impl;

import com.wzbc.BeautyMall.Exception.BusinessException;
import com.wzbc.BeautyMall.Mapper.CategoryMapper;
import com.wzbc.BeautyMall.Service.CategoryService;
import com.wzbc.BeautyMall.entity.DTO.CategoryDTO.CategorySaveDTO;
import com.wzbc.BeautyMall.entity.PO.CategoryPO;
import com.wzbc.BeautyMall.entity.VO.Category.CategoryTreeVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CategoryServiceImpl implements CategoryService {
    @Autowired
    private CategoryMapper categoryMapper;

    @Override
    @Transactional
    public Long createCategory(CategorySaveDTO dto) {
        validate(dto);
        Map<Long, CategoryPO> categories = lockCategories();
        checkParent(null, dto.getParentId(), categories);
        CategoryPO category = toPO(dto);
        category.setCreatedAt(category.getUpdatedAt());
        categoryMapper.insert(category);
        return category.getId();
    }

    @Override
    @Transactional
    public void updateCategory(Long id, CategorySaveDTO dto) {
        checkId(id);
        validate(dto);
        Map<Long, CategoryPO> categories = lockCategories();
        if (!categories.containsKey(id)) throw new BusinessException("分类不存在");
        checkParent(id, dto.getParentId(), categories);
        CategoryPO category = toPO(dto);
        category.setId(id);
        categoryMapper.updateById(category);
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {
        checkId(id);
        Map<Long, CategoryPO> categories = lockCategories();
        if (!categories.containsKey(id)) throw new BusinessException("分类不存在");
        if (categories.values().stream().anyMatch(c -> id.equals(c.getParentId()))) {
            throw new BusinessException("分类下存在子分类，不能删除");
        }
        try {
            categoryMapper.deleteById(id);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("分类已被其他数据引用，不能删除");
        }
    }

    @Override
    public CategoryPO getCategory(Long id) {
        checkId(id);
        CategoryPO category = categoryMapper.selectById(id);
        if (category == null) throw new BusinessException("分类不存在");
        return category;
    }

    @Override
    public List<CategoryPO> listCategories(Long parentId, Integer status) {
        if (parentId != null && parentId < 0) throw new BusinessException("父分类ID不能小于0");
        if (status != null && status != 0 && status != 1) throw new BusinessException("状态只能为0或1");
        return categoryMapper.selectList(parentId, status);
    }

    @Override
    public List<CategoryTreeVO> getCategoryTree() {
        //1查询所有id=0
        List<CategoryTreeVO> roots = categoryMapper.selectEnabledCategories(0L);
        for (CategoryTreeVO root : roots) {
            root.setChildren(getChildren(root));
        }
        return roots;
    }

    public List<CategoryTreeVO> getChildren(CategoryTreeVO node) {
        Long id =node.getId();
        List<CategoryTreeVO> children = categoryMapper.selectEnabledCategories(id);
        if (children ==null || children.isEmpty()) {
            return null;
        }
        else {
            for (CategoryTreeVO child : children) {
                child.setChildren(getChildren(child));
            }
            return children;
        }
    }

    // 分类树较小，写操作按ID统一锁定节点，防止并发移动形成环或删除父节点后插入子节点。
    private Map<Long, CategoryPO> lockCategories() {
        Map<Long, CategoryPO> categories = new HashMap<>();
        for (CategoryPO category : categoryMapper.selectAllForUpdate()) categories.put(category.getId(), category);
        return categories;
    }

    private void checkParent(Long id, Long parentId, Map<Long, CategoryPO> categories) {
        Set<Long> visited = new HashSet<>();
        Long current = parentId;
        while (current != 0) {
            if (current.equals(id) || !visited.add(current)) {
                throw new BusinessException("父分类不能是自身或自己的子分类");
            }
            CategoryPO parent = categories.get(current);
            if (parent == null) throw new BusinessException("父分类不存在");
            current = parent.getParentId();
        }
    }

    private void checkId(Long id) {
        if (id == null || id <= 0) throw new BusinessException("分类ID必须大于0");
    }

    private void validate(CategorySaveDTO dto) {
        if (dto == null || dto.getParentId() == null || dto.getParentId() < 0
                || dto.getCategoryName() == null || dto.getCategoryName().isBlank()
                || dto.getCategoryName().length() > 100 || dto.getSortOrder() == null
                || dto.getStatus() == null || (dto.getStatus() != 0 && dto.getStatus() != 1)) {
            throw new BusinessException("分类参数无效，请检查名称、父分类、排序和状态");
        }
    }

    private CategoryPO toPO(CategorySaveDTO dto) {
        CategoryPO category = new CategoryPO();
        category.setParentId(dto.getParentId());
        category.setCategoryName(dto.getCategoryName().trim());
        category.setSortOrder(dto.getSortOrder());
        category.setStatus(dto.getStatus());
        category.setUpdatedAt(LocalDateTime.now());
        return category;
    }
}
